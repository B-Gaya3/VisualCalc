package com.visualcalc.controller;

import com.visualcalc.model.Calculator;
import com.visualcalc.utils.EquationSolver;
import com.visualcalc.utils.ExpressionEvaluator;
import com.visualcalc.utils.GraphGenerator;
import com.visualcalc.utils.InequalityEvaluator;
import com.visualcalc.utils.VariableHelper;
import com.visualcalc.view.CalculatorView;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.List;

/**
 * CalculatorController is the C in MVC. It is the ONLY class that:
 *   - listens to button clicks and key presses
 *   - talks to the Calculator model and the utils classes
 *   - pushes results back onto the View
 *
 * The View never calls the Model directly, and the Model never touches
 * the View. The Controller is the single point of coordination, which is
 * what makes this architecture testable: we could unit-test this class
 * with a fake View if we wanted to.
 */
public class CalculatorController {

    private static final double COMPACT_WIDTH = 400;
    private static final double EXPANDED_WIDTH = 800;

    private final CalculatorView view;
    private final Stage stage;
    private final Calculator calculator = new Calculator();
    private final ExpressionEvaluator evaluator = new ExpressionEvaluator();
    private final GraphGenerator graphGenerator = new GraphGenerator();
    private final EquationSolver equationSolver = new EquationSolver();
    private final InequalityEvaluator inequalityEvaluator = new InequalityEvaluator();

    // Graph zoom state: smaller range = more "zoomed in".
    private double graphRange = 10.0;
    private String lastPlottedExpression = "x^2";

    public CalculatorController(CalculatorView view, Stage stage) {
        this.view = view;
        this.stage = stage;
        attachKeypadHandlers();
        attachKeyboardShortcuts();
        attachGraphHandlers();
        attachThemeToggle();
        attachViewGraphToggle();
    }

    /**
     * Every keypad button funnels through this one dispatcher. Digits and
     * decimal points get appended to the expression field; operators are
     * appended too (the parser handles precedence); a few labels ("C",
     * "⌫", "=") trigger special actions.
     */
    private void attachKeypadHandlers() {
        view.getKeypadButtons().forEach((label, button) ->
            button.setOnAction(e -> handleKeypadPress(label))
        );
    }

    private void handleKeypadPress(String label) {
        switch (label) {
            case "C" -> clearAll();
            case "⌫" -> backspace();
            case "=" -> evaluateExpression();
            case "MC" -> calculator.memoryClear();
            case "MR" -> appendToExpression(String.valueOf(calculator.memoryRecall()));
            case "M+" -> updateMemory(true);
            case "M-" -> updateMemory(false);
            case "√" -> appendToExpression("sqrt(");
            default -> appendToExpression(label);
        }
    }

    /**
     * M+ and M- add or subtract the CURRENT result (not the raw expression
     * text) from the memory register, so we evaluate first.
     */
    private void updateMemory(boolean isAdd) {
        try {
            double currentValue = evaluator.evaluate(view.getExpressionField().getText());
            if (isAdd) {
                calculator.memoryAdd(currentValue);
            } else {
                calculator.memorySubtract(currentValue);
            }
        } catch (RuntimeException ex) {
            showError("Cannot update memory: invalid expression");
        }
    }

    private void appendToExpression(String text) {
        view.getExpressionField().appendText(text);
    }

    private void clearAll() {
        view.getExpressionField().clear();
        view.getResultLabel().setText("0");
    }

    private void backspace() {
        String current = view.getExpressionField().getText();
        if (!current.isEmpty()) {
            view.getExpressionField().setText(current.substring(0, current.length() - 1));
        }
    }

    /**
     * Runs the expression through ExpressionEvaluator, displays the result,
     * and logs a "expression = result" line into the history list.
     * Any parsing or math error is caught here so the whole app never
     * crashes from a bad expression — the user just sees a friendly message.
     */
    private void evaluateExpression() {
        String expression = view.getExpressionField().getText();
        if (expression.isBlank()) {
            return;
        }
        try {
            double result = evaluator.evaluate(expression);
            String formatted = formatNumber(result);
            view.getResultLabel().setText(formatted);
            view.getHistoryList().getItems().add(0, expression + " = " + formatted);
        } catch (ArithmeticException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String message) {
        view.getResultLabel().setText("Error: " + message);
    }

    private void showGraphError(String message) {
        view.getGraphSolutionLabel().setStyle("-fx-text-fill: #E53935; -fx-wrap-text: true;");
        view.getGraphSolutionLabel().setText(message);
    }

    private void showGraphInfo(String message) {
        view.getGraphSolutionLabel().setStyle("-fx-text-fill: #4CAF50; -fx-wrap-text: true;");
        view.getGraphSolutionLabel().setText(message);
    }

    /**
     * Trims trailing ".0" from whole-number results so "2+2" shows "4"
     * instead of "4.0" — a small touch that makes the UI feel professional.
     */
    private String formatNumber(double value) {
        if (value == Math.floor(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    /**
     * Lets the user type directly into the expression field: digits,
     * operators, and Enter (=) all work without touching the mouse.
     * Backspace is left to the TextField's own default behavior.
     */
    private void attachKeyboardShortcuts() {
        view.getExpressionField().setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                evaluateExpression();
            }
        });
    }

    private void attachGraphHandlers() {
        view.getPlotButton().setOnAction(e -> {
            lastPlottedExpression = view.getGraphInputField().getText();
            drawGraph(lastPlottedExpression);
        });
        view.getZoomInButton().setOnAction(e -> {
            graphRange = Math.max(2, graphRange - 2);
            drawGraph(lastPlottedExpression);
        });
        view.getZoomOutButton().setOnAction(e -> {
            graphRange += 2;
            drawGraph(lastPlottedExpression);
        });
    }

    /**
     * Routes graph input to the appropriate drawer: inequality shading,
     * equation solving (two curves + intersection dots), or a single
     * polynomial curve.
     */
    private void drawGraph(String input) {
        if (input == null || input.isBlank()) {
            return;
        }

        view.getGraphSolutionLabel().setText("");
        view.getGraphSolutionLabel().setStyle("-fx-text-fill: #4CAF50; -fx-wrap-text: true;");

        if (isInequality(input)) {
            drawInequality(input);
        } else if (isEquation(input)) {
            drawEquation(input);
        } else {
            drawPolynomial(input);
        }
    }

    private boolean isInequality(String input) {
        return input.contains("<=") || input.contains(">=")
            || input.contains("<") || input.contains(">");
    }

    private boolean isEquation(String input) {
        return input.contains("=") && !isInequality(input);
    }

    private void drawPolynomial(String polynomial) {
        GraphicsContext gc = view.getGraphCanvas().getGraphicsContext2D();
        double width = view.getGraphCanvas().getWidth();
        double height = view.getGraphCanvas().getHeight();
        double step = graphRange / 100.0;

        gc.clearRect(0, 0, width, height);
        drawAxes(gc, width, height);

        VariableHelper.GraphContext ctx;
        List<GraphGenerator.Point> points;
        try {
            ctx = VariableHelper.analyze(polynomial);
            rejectTooManyVariables(ctx);
            points = graphGenerator.generatePoints(polynomial, -graphRange, graphRange, step);
        } catch (RuntimeException ex) {
            showGraphError(ex.getMessage());
            return;
        }

        if (points.isEmpty()) {
            showGraphError("Nothing to plot — try x^2, 2*y+5, or sin(t)");
            return;
        }

        double scaleX = width / (2 * graphRange);
        double maxY = points.stream().mapToDouble(p -> Math.abs(p.y())).max().orElse(1);
        double scaleY = (height / 2 - 10) / Math.max(maxY, 1);

        strokeCurve(gc, points, scaleX, scaleY, width, height, Color.web("#4285F4"));

        if (ctx.kind() == VariableHelper.GraphKind.SINGLE_VARIABLE) {
            showGraphInfo("Plotted vs " + ctx.horizontalVar());
        }
    }

    private void drawEquation(String equation) {
        GraphicsContext gc = view.getGraphCanvas().getGraphicsContext2D();
        double width = view.getGraphCanvas().getWidth();
        double height = view.getGraphCanvas().getHeight();
        double step = graphRange / 100.0;

        gc.clearRect(0, 0, width, height);
        drawAxes(gc, width, height);

        try {
            VariableHelper.GraphContext ctx = equationSolver.analyzeEquation(equation);
            rejectTooManyVariables(ctx);
            String[] sides = equationSolver.splitEquation(equation);

            if (ctx.kind() == VariableHelper.GraphKind.TWO_VARIABLE) {
                drawTwoVariableEquation(gc, width, height, sides[0], sides[1], ctx, step);
                return;
            }
            if (ctx.kind() == VariableHelper.GraphKind.CONSTANT) {
                boolean holds = Math.abs(evaluator.evaluate(sides[0]) - evaluator.evaluate(sides[1])) < 1e-10;
                showGraphInfo(holds ? "True for all values (constant equation)" : "No solutions (contradiction)");
                return;
            }

            drawOneVariableEquation(gc, width, height, equation, sides, ctx.horizontalVar(), step);
        } catch (RuntimeException ex) {
            showGraphError("Invalid equation: " + ex.getMessage());
        }
    }

    private void drawOneVariableEquation(GraphicsContext gc, double width, double height,
                                         String equation, String[] sides, String variable, double step) {
        List<Double> roots = equationSolver.solveOneVariable(
            sides[0], sides[1], variable, -graphRange, graphRange, step);
        List<GraphGenerator.Point> lhsPoints =
            graphGenerator.generatePoints(sides[0], -graphRange, graphRange, step);
        List<GraphGenerator.Point> rhsPoints =
            graphGenerator.generatePoints(sides[1], -graphRange, graphRange, step);

        if (lhsPoints.isEmpty() && rhsPoints.isEmpty()) {
            showGraphError("Nothing to plot — check your equation, e.g. y^2=9");
            return;
        }

        double maxY = 1;
        for (GraphGenerator.Point p : lhsPoints) {
            maxY = Math.max(maxY, Math.abs(p.y()));
        }
        for (GraphGenerator.Point p : rhsPoints) {
            maxY = Math.max(maxY, Math.abs(p.y()));
        }

        double scaleX = width / (2 * graphRange);
        double scaleY = (height / 2 - 10) / maxY;

        strokeCurve(gc, lhsPoints, scaleX, scaleY, width, height, Color.web("#4285F4"));
        strokeCurve(gc, rhsPoints, scaleX, scaleY, width, height, Color.web("#FF7043"));

        gc.setFill(Color.web("#4CAF50"));
        for (double root : roots) {
            double y = equationSolver.evaluateSide(sides[0], variable, root);
            double pixelX = width / 2 + root * scaleX;
            double pixelY = height / 2 - y * scaleY;
            gc.fillOval(pixelX - 5, pixelY - 5, 10, 10);
        }

        if (roots.isEmpty()) {
            showGraphInfo("No " + variable + " solutions in [−"
                + formatNumber(graphRange) + ", " + formatNumber(graphRange) + "]");
        } else {
            StringBuilder sb = new StringBuilder(variable + " = ");
            for (int i = 0; i < roots.size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(formatNumber(roots.get(i)));
            }
            showGraphInfo(sb.toString());
        }
    }

    private void drawTwoVariableEquation(GraphicsContext gc, double width, double height,
                                           String lhs, String rhs,
                                           VariableHelper.GraphContext ctx, double step) {
        String hVar = ctx.horizontalVar();
        String vVar = ctx.verticalVar();

        List<GraphGenerator.Point> curve = graphGenerator.generateImplicitCurve(
            lhs, rhs, hVar, vVar, -graphRange, graphRange, -graphRange, graphRange, step);

        if (curve.isEmpty()) {
            showGraphError("Could not trace curve — try zooming or adjusting the range");
            return;
        }

        double maxH = graphRange;
        double maxV = curve.stream().mapToDouble(p -> Math.abs(p.y())).max().orElse(1);
        maxV = Math.max(maxV, graphRange);

        double scaleX = width / (2 * maxH);
        double scaleY = (height / 2 - 10) / maxV;

        strokeCurve(gc, curve, scaleX, scaleY, width, height, Color.web("#4285F4"));

        showGraphInfo("All (" + hVar + ", " + vVar + ") pairs on this curve satisfy the equation");
    }

    private void drawInequality(String inequality) {
        GraphicsContext gc = view.getGraphCanvas().getGraphicsContext2D();
        double width = view.getGraphCanvas().getWidth();
        double height = view.getGraphCanvas().getHeight();
        double step = graphRange / 100.0;

        gc.clearRect(0, 0, width, height);
        drawAxes(gc, width, height);

        try {
            InequalityEvaluator.ParsedInequality parsed = inequalityEvaluator.parse(inequality);
            VariableHelper.GraphContext ctx = VariableHelper.analyze(parsed.left(), parsed.right());
            rejectTooManyVariables(ctx);

            if (ctx.kind() == VariableHelper.GraphKind.TWO_VARIABLE) {
                drawTwoVariableInequality(gc, width, height, inequality, ctx);
                return;
            }
            if (ctx.kind() == VariableHelper.GraphKind.CONSTANT) {
                showGraphInfo("Constant inequality — always "
                    + (evaluator.evaluate(parsed.left()) > evaluator.evaluate(parsed.right()) ? "true" : "false"));
                return;
            }

            drawOneVariableInequality(gc, width, height, inequality, parsed, ctx.horizontalVar(), step);
        } catch (RuntimeException ex) {
            showGraphError("Invalid inequality: " + ex.getMessage());
        }
    }

    private void drawOneVariableInequality(GraphicsContext gc, double width, double height,
                                           String inequality, InequalityEvaluator.ParsedInequality parsed,
                                           String variable, double step) {
        List<InequalityEvaluator.Interval> intervals =
            inequalityEvaluator.evaluate(inequality, variable, -graphRange, graphRange, step);

        double scaleX = width / (2 * graphRange);

        gc.setFill(Color.web("#4285F4", 0.25));
        for (InequalityEvaluator.Interval interval : intervals) {
            double pixelStart = width / 2 + interval.start() * scaleX;
            double pixelEnd = width / 2 + interval.end() * scaleX;
            gc.fillRect(Math.min(pixelStart, pixelEnd), 0,
                Math.abs(pixelEnd - pixelStart), height);
        }

        List<GraphGenerator.Point> leftPoints =
            graphGenerator.generatePoints(parsed.left(), -graphRange, graphRange, step);
        List<GraphGenerator.Point> rightPoints =
            graphGenerator.generatePoints(parsed.right(), -graphRange, graphRange, step);

        double maxY = 1;
        for (GraphGenerator.Point p : leftPoints) {
            maxY = Math.max(maxY, Math.abs(p.y()));
        }
        for (GraphGenerator.Point p : rightPoints) {
            maxY = Math.max(maxY, Math.abs(p.y()));
        }
        double scaleY = (height / 2 - 10) / maxY;

        strokeCurve(gc, leftPoints, scaleX, scaleY, width, height, Color.web("#4285F4"));
        strokeCurve(gc, rightPoints, scaleX, scaleY, width, height, Color.web("#FF7043", 0.6));

        if (intervals.isEmpty()) {
            showGraphInfo("No " + variable + "-values satisfy this in [−"
                + formatNumber(graphRange) + ", " + formatNumber(graphRange) + "]");
        } else {
            StringBuilder sb = new StringBuilder(variable + " ∈ ");
            for (int i = 0; i < intervals.size(); i++) {
                if (i > 0) {
                    sb.append(" ∪ ");
                }
                InequalityEvaluator.Interval iv = intervals.get(i);
                sb.append("[").append(formatNumber(iv.start()))
                  .append(", ").append(formatNumber(iv.end())).append("]");
            }
            showGraphInfo(sb.toString());
        }
    }

    private void drawTwoVariableInequality(GraphicsContext gc, double width, double height,
                                             String inequality, VariableHelper.GraphContext ctx) {
        String hVar = ctx.horizontalVar();
        String vVar = ctx.verticalVar();

        List<InequalityEvaluator.PlanePoint> region = inequalityEvaluator.evaluateRegion(
            inequality, hVar, vVar,
            -graphRange, graphRange, -graphRange, graphRange, 40);

        double scaleX = width / (2 * graphRange);
        double scaleY = (height / 2 - 10) / graphRange;
        double cellW = (2 * graphRange / 40.0) * scaleX;
        double cellH = (2 * graphRange / 40.0) * scaleY;

        gc.setFill(Color.web("#4285F4", 0.3));
        for (InequalityEvaluator.PlanePoint p : region) {
            double px = width / 2 + p.horizontal() * scaleX - cellW / 2;
            double py = height / 2 - p.vertical() * scaleY - cellH / 2;
            gc.fillRect(px, py, cellW, cellH);
        }

        showGraphInfo("Shaded region: (" + hVar + ", " + vVar + ") pairs where the inequality holds");
    }

    private void rejectTooManyVariables(VariableHelper.GraphContext ctx) {
        if (ctx.kind() == VariableHelper.GraphKind.TOO_MANY_VARIABLES) {
            throw new IllegalArgumentException(
                "Too many variables (" + VariableHelper.describeVariables(ctx.variables())
                    + "). This 2D graph supports at most two.");
        }
    }

    private void strokeCurve(GraphicsContext gc, List<GraphGenerator.Point> points,
                             double scaleX, double scaleY, double width, double height, Color color) {
        if (points.isEmpty()) {
            return;
        }
        gc.setStroke(color);
        gc.setLineWidth(2);
        gc.beginPath();
        boolean first = true;
        for (GraphGenerator.Point p : points) {
            double pixelX = width / 2 + p.x() * scaleX;
            double pixelY = height / 2 - p.y() * scaleY;
            if (first) {
                gc.moveTo(pixelX, pixelY);
                first = false;
            } else {
                gc.lineTo(pixelX, pixelY);
            }
        }
        gc.stroke();
    }

    private void drawAxes(GraphicsContext gc, double width, double height) {
        gc.setStroke(Color.LIGHTGRAY);
        gc.setLineWidth(1);
        gc.strokeLine(0, height / 2, width, height / 2); // x-axis
        gc.strokeLine(width / 2, 0, width / 2, height);  // y-axis
    }

    /**
     * This is what makes the app open calculator-only and grow into the
     * two-pane layout on demand. Toggling attaches/detaches the graph panel
     * in the View (pure layout), then this Controller resizes the Stage to
     * match — resizing the window is a "how the app presents itself"
     * concern, which is why it lives here rather than in CalculatorView.
     */
    private void attachViewGraphToggle() {
        view.getViewGraphToggle().setOnAction(e -> {
            boolean expanding = view.getViewGraphToggle().isSelected();
            view.showGraphPanel(expanding);
            stage.setWidth(expanding ? EXPANDED_WIDTH : COMPACT_WIDTH);
            view.getViewGraphToggle().setText(expanding ? "🔽 Hide Graph" : "📈 View Graph");

            // First time the panel opens with nothing plotted yet, draw a
            // default curve so the user isn't staring at a blank canvas.
            if (expanding && view.getGraphInputField().getText().isBlank()) {
                view.getGraphInputField().setText(lastPlottedExpression);
                drawGraph(lastPlottedExpression);
            }
        });
    }

    private void attachThemeToggle() {
        view.getThemeToggle().setOnAction(e -> {
            if (view.getThemeToggle().isSelected()) {
                view.applyDarkTheme();
                view.getThemeToggle().setText("Light Mode");
            } else {
                view.applyLightTheme();
                view.getThemeToggle().setText("Dark Mode");
            }
        });
    }
}
