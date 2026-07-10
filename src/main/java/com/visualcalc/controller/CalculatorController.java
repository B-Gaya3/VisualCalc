package com.visualcalc.controller;

import com.visualcalc.model.Calculator;
import com.visualcalc.utils.ExpressionEvaluator;
import com.visualcalc.utils.GraphGenerator;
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
     * Generates points for the given polynomial with GraphGenerator, then
     * draws them onto the Canvas by mapping math coordinates (x, y) to
     * pixel coordinates. This is the only place in the app that does
     * pixel math, which is exactly where it belongs: the Controller,
     * translating between the Model's world and the View's world.
     */
    private void drawGraph(String polynomial) {
        if (polynomial == null || polynomial.isBlank()) {
            return;
        }
        if (polynomial.contains("=")) {
            showError("Enter an expression only, e.g. x^2 (no '=' sign)");
            return;
        }

        GraphicsContext gc = view.getGraphCanvas().getGraphicsContext2D();
        double width = view.getGraphCanvas().getWidth();
        double height = view.getGraphCanvas().getHeight();

        gc.clearRect(0, 0, width, height);
        drawAxes(gc, width, height);

        List<GraphGenerator.Point> points;
        try {
            points = graphGenerator.generatePoints(polynomial, -graphRange, graphRange, graphRange / 100.0);
        } catch (RuntimeException ex) {
            showError("Invalid graph expression");
            return;
        }

        if (points.isEmpty()) {
            showError("Nothing to plot — check your expression, e.g. x^2, 2*x+5, x^3-4*x");
            return;
        }

        double scaleX = width / (2 * graphRange);
        // Auto-scale Y based on the largest magnitude value so tall curves still fit.
        double maxY = points.stream().mapToDouble(p -> Math.abs(p.y())).max().orElse(1);
        double scaleY = (height / 2 - 10) / Math.max(maxY, 1);

        gc.setStroke(Color.web("#4285F4"));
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
