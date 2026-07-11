package com.visualcalc.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * GraphGenerator turns a polynomial expression such as "x^2" or "2*x+5"
 * into a list of (x, y) points that CalculatorView can later draw on a
 * Canvas.
 *
 * Design decision worth noticing: this class does NOT write its own math
 * parser. It reuses ExpressionEvaluator.evaluateWithX() so parsing logic
 * lives in exactly one place (Single Responsibility + no duplicated code),
 * and GraphGenerator's only job is sampling.
 */
public class GraphGenerator {

    /** A single plotted point. Kept as a tiny immutable record — no need for a full class. */
    public record Point(double x, double y) {}

    private final ExpressionEvaluator evaluator = new ExpressionEvaluator();

    /**
     * Samples the polynomial across [xMin, xMax] in steps of 'step' and
     * returns every (x, y) pair. Points where evaluation fails (e.g. would
     * require a negative sqrt) are simply skipped rather than crashing the
     * whole graph.
     */
    public List<Point> generatePoints(String polynomial, double xMin, double xMax, double step) {
        if (step <= 0) {
            throw new IllegalArgumentException("Step must be positive");
        }

        List<Point> points = new ArrayList<>();
        for (double x = xMin; x <= xMax; x += step) {
            try {
                double y = evaluateAt(polynomial, x);
                points.add(new Point(x, y));
            } catch (RuntimeException ignored) {
                // Skip undefined points (e.g. division by zero at this x) so
                // one bad sample doesn't break the entire curve.
            }
        }
        return points;
    }

    private double evaluateAt(String polynomial, double x) {
        return evaluator.evaluateWithX(polynomial, x);
    }
}
