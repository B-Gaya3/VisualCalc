package com.visualcalc.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * EquationSolver finds where LHS = RHS using numerical root-finding.
 *
 * One variable  → scan + bisection on that variable (e.g. x^2=9).
 * Two variables → the solution is a curve in the plane (e.g. 9x+8y=90);
 *                 use {@link GraphGenerator#generateImplicitCurve} to draw it.
 */
public class EquationSolver {

    private final ExpressionEvaluator evaluator = new ExpressionEvaluator();

    /**
     * Finds roots along the independent variable when exactly one variable appears.
     */
    public List<Double> solve(String equation, double min, double max, double step) {
        String[] sides = splitEquation(equation);
        VariableHelper.GraphContext ctx = VariableHelper.analyze(sides[0], sides[1]);

        if (ctx.kind() == VariableHelper.GraphKind.TOO_MANY_VARIABLES) {
            throw new IllegalArgumentException(
                "Too many variables (" + VariableHelper.describeVariables(ctx.variables())
                    + "). Only 1- or 2-variable equations can be graphed.");
        }
        if (ctx.kind() == VariableHelper.GraphKind.TWO_VARIABLE) {
            throw new IllegalArgumentException(
                "Two-variable equation — plot as a curve, not a single-variable root list.");
        }
        if (ctx.kind() == VariableHelper.GraphKind.CONSTANT) {
            boolean holds = Math.abs(evaluator.evaluate(sides[0]) - evaluator.evaluate(sides[1])) < 1e-10;
            return holds ? List.of(0.0) : List.of();
        }

        String variable = ctx.horizontalVar();
        return solveOneVariable(sides[0], sides[1], variable, min, max, step);
    }

    public List<Double> solveOneVariable(String lhs, String rhs, String variable,
                                         double min, double max, double step) {
        List<Double> roots = new ArrayList<>();
        double prev = min;
        double prevF = evaluateDifference(lhs, rhs, variable, prev);

        for (double t = min + step; t <= max + step / 2; t += step) {
            double currF = evaluateDifference(lhs, rhs, variable, t);

            if (!Double.isFinite(prevF) || !Double.isFinite(currF)) {
                prev = t;
                prevF = currF;
                continue;
            }

            if (Math.abs(prevF) < 1e-10) {
                addRootIfNew(roots, prev);
            }

            if (prevF * currF < 0) {
                double root = bisect(lhs, rhs, variable, prev, t);
                addRootIfNew(roots, root);
            } else if (Math.abs(currF) < 1e-10) {
                addRootIfNew(roots, t);
            }

            prev = t;
            prevF = currF;
        }
        return roots;
    }

    public double evaluateDifference(String lhs, String rhs, String variable, double value) {
        return evaluator.evaluateWithVariable(lhs, variable, value)
            - evaluator.evaluateWithVariable(rhs, variable, value);
    }

    public double evaluateSide(String expression, String variable, double value) {
        return evaluator.evaluateWithVariable(expression, variable, value);
    }

    public String[] splitEquation(String equation) {
        String[] parts = equation.split("=", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Equation must contain exactly one '=' sign");
        }
        String lhs = parts[0].trim();
        String rhs = parts[1].trim();
        if (lhs.isEmpty() || rhs.isEmpty()) {
            throw new IllegalArgumentException("Both sides of the equation must be non-empty");
        }
        return new String[]{lhs, rhs};
    }

    public VariableHelper.GraphContext analyzeEquation(String equation) {
        String[] sides = splitEquation(equation);
        return VariableHelper.analyze(sides[0], sides[1]);
    }

    private double bisect(String lhs, String rhs, String variable, double a, double b) {
        double fa = evaluateDifference(lhs, rhs, variable, a);
        for (int i = 0; i < 60; i++) {
            double mid = (a + b) / 2;
            double fmid = evaluateDifference(lhs, rhs, variable, mid);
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
