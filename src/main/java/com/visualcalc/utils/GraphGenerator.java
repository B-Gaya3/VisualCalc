package com.visualcalc.utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * GraphGenerator turns expressions such as "x^2", "2*y+5", or "sin(t)"
 * into (horizontal, vertical) sample points for the canvas.
 *
 * The horizontal axis is whichever single variable appears; if an equation
 * has two variables, {@link #generateImplicitCurve} traces the solution curve.
 */
public class GraphGenerator {

    public record Point(double x, double y) {}

    private final ExpressionEvaluator evaluator = new ExpressionEvaluator();

    /**
     * Samples a single-variable (or constant) expression across [min, max].
     * Point.x is the independent variable value; Point.y is the result.
     */
    public List<Point> generatePoints(String expression, double min, double max, double step) {
        if (step <= 0) {
            throw new IllegalArgumentException("Step must be positive");
        }

        VariableHelper.GraphContext ctx = VariableHelper.analyze(expression);
        if (ctx.kind() == VariableHelper.GraphKind.TOO_MANY_VARIABLES) {
            throw new IllegalArgumentException(
                "Too many variables (" + VariableHelper.describeVariables(ctx.variables())
                    + "). Use an equation (e.g. x+y=10) or one variable only.");
        }
        if (ctx.kind() == VariableHelper.GraphKind.TWO_VARIABLE) {
            throw new IllegalArgumentException(
                "Expression uses " + VariableHelper.describeVariables(ctx.variables())
                    + ". Use equation form, e.g. " + ctx.horizontalVar() + "+" + ctx.verticalVar() + "=10");
        }

        String variable = ctx.horizontalVar();
        List<Point> points = new ArrayList<>();
        for (double t = min; t <= max + step / 2; t += step) {
            try {
                double y = variable == null
                    ? evaluator.evaluate(expression)
                    : evaluator.evaluateWithVariable(expression, variable, t);
                points.add(new Point(t, y));
            } catch (RuntimeException ignored) {
                // Skip undefined samples.
            }
        }
        return points;
    }

    /**
     * Traces a two-variable equation by fixing the horizontal variable and
     * bisecting on the vertical one so that LHS − RHS ≈ 0.
     */
    public List<Point> generateImplicitCurve(String lhs, String rhs,
                                             String horizontalVar, String verticalVar,
                                             double hMin, double hMax, double vMin, double vMax,
                                             double step) {
        List<Point> points = new ArrayList<>();
        for (double h = hMin; h <= hMax + step / 2; h += step) {
            try {
                double v = solveVertical(lhs, rhs, horizontalVar, verticalVar, h, vMin, vMax);
                points.add(new Point(h, v));
            } catch (RuntimeException ignored) {
                // No crossing in this column — e.g. circle gaps.
            }
        }
        return points;
    }

    public double evaluateWithBindings(String expression, Map<String, Double> bindings) {
        return evaluator.evaluateWithVariables(expression, bindings);
    }

    private double solveVertical(String lhs, String rhs,
                                 String horizontalVar, String verticalVar,
                                 double horizontalValue, double vMin, double vMax) {
        Map<String, Double> base = new HashMap<>();
        base.put(horizontalVar, horizontalValue);

        double fLow = differenceAt(lhs, rhs, base, verticalVar, vMin);
        double fHigh = differenceAt(lhs, rhs, base, verticalVar, vMax);
        if (!Double.isFinite(fLow) || !Double.isFinite(fHigh)) {
            throw new IllegalArgumentException("Undefined in range");
        }
        if (Math.abs(fLow) < 1e-10) {
            return vMin;
        }
        if (Math.abs(fHigh) < 1e-10) {
            return vMax;
        }
        if (fLow * fHigh > 0) {
            throw new IllegalArgumentException("No sign change");
        }

        double a = vMin;
        double b = vMax;
        double fa = fLow;
        for (int i = 0; i < 60; i++) {
            double mid = (a + b) / 2;
            double fmid = differenceAt(lhs, rhs, base, verticalVar, mid);
            if (Math.abs(fmid) < 1e-10 || (b - a) < 1e-10) {
                return mid;
            }
            if (fa * fmid <= 0) {
                b = mid;
            } else {
                a = mid;
                fa = fmid;
            }
        }
        return (a + b) / 2;
    }

    private double differenceAt(String lhs, String rhs, Map<String, Double> base,
                                String verticalVar, double verticalValue) {
        Map<String, Double> bindings = new HashMap<>(base);
        bindings.put(verticalVar, verticalValue);
        return evaluator.evaluateWithVariables(lhs, bindings)
            - evaluator.evaluateWithVariables(rhs, bindings);
    }
}
