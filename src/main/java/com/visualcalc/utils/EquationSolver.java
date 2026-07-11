package com.visualcalc.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * EquationSolver finds x-values where LHS(x) = RHS(x) using a numerical
 * approach rather than symbolic algebra.
 *
 * The key insight for interviews: evaluating f(3) is "compute output from
 * known input", while solving f(x) = 0 is "search for unknown input" —
 * a fundamentally different computation that needs its own method.
 *
 * Algorithm:
 *   1. Rewrite LHS = RHS as f(x) = LHS(x) - RHS(x)  (root finding)
 *   2. Scan [xMin, xMax] in small steps
 *   3. Wherever f(x) changes sign between two samples, the Intermediate
 *      Value Theorem guarantees a root in that gap
 *   4. Bisection repeatedly halves that interval to zero in on the root
 */
public class EquationSolver {

    private final ExpressionEvaluator evaluator = new ExpressionEvaluator();

    /**
     * Finds all roots of the equation within [xMin, xMax].
     * Returns distinct x-values where LHS(x) ≈ RHS(x).
     */
    public List<Double> solve(String equation, double xMin, double xMax, double step) {
        String[] parts = equation.split("=", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Equation must contain exactly one '=' sign");
        }
        String lhs = parts[0].trim();
        String rhs = parts[1].trim();
        if (lhs.isEmpty() || rhs.isEmpty()) {
            throw new IllegalArgumentException("Both sides of the equation must be non-empty");
        }

        List<Double> roots = new ArrayList<>();
        double prevX = xMin;
        double prevF = evaluateDifference(lhs, rhs, prevX);

        for (double x = xMin + step; x <= xMax + step / 2; x += step) {
            double currF = evaluateDifference(lhs, rhs, x);

            if (!Double.isFinite(prevF) || !Double.isFinite(currF)) {
                prevX = x;
                prevF = currF;
                continue;
            }

            if (Math.abs(prevF) < 1e-10) {
                addRootIfNew(roots, prevX);
            }

            if (prevF * currF < 0) {
                double root = bisect(lhs, rhs, prevX, x);
                addRootIfNew(roots, root);
            } else if (Math.abs(currF) < 1e-10) {
                addRootIfNew(roots, x);
            }

            prevX = x;
            prevF = currF;
        }
        return roots;
    }

    /** Evaluates LHS(x) - RHS(x). A root is where this equals zero. */
    public double evaluateDifference(String lhs, String rhs, double x) {
        return evaluator.evaluateWithX(lhs, x) - evaluator.evaluateWithX(rhs, x);
    }

    /** Evaluates one side of an equation at a given x. */
    public double evaluateSide(String expression, double x) {
        return evaluator.evaluateWithX(expression, x);
    }

    /** Splits "LHS=RHS" into [LHS, RHS]. */
    public String[] splitEquation(String equation) {
        String[] parts = equation.split("=", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Equation must contain exactly one '=' sign");
        }
        return new String[]{parts[0].trim(), parts[1].trim()};
    }

    private double bisect(String lhs, String rhs, double a, double b) {
        double fa = evaluateDifference(lhs, rhs, a);
        for (int i = 0; i < 60; i++) {
            double mid = (a + b) / 2;
            double fmid = evaluateDifference(lhs, rhs, mid);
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

    private void addRootIfNew(List<Double> roots, double root) {
        for (double existing : roots) {
            if (Math.abs(existing - root) < 1e-6) {
                return;
            }
        }
        roots.add(root);
    }
}
