package com.visualcalc.utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * InequalityEvaluator determines where a comparison holds.
 *
 * One variable  → intervals on that axis (e.g. y^2<9).
 * Two variables → shaded region in the plane (e.g. x+y<10).
 */
public class InequalityEvaluator {

    public record Interval(double start, double end) {}

    public record PlanePoint(double horizontal, double vertical) {}

    private static final Pattern INEQUALITY_PATTERN =
        Pattern.compile("(.+?)(<=|>=|<|>)(.+)");

    private final ExpressionEvaluator evaluator = new ExpressionEvaluator();

    public List<Interval> evaluate(String inequality, String variable,
                                   double min, double max, double step) {
        ParsedInequality parsed = parse(inequality);

        List<Interval> intervals = new ArrayList<>();
        Double intervalStart = null;

        for (double t = min; t <= max + step / 2; t += step) {
            boolean holds;
            try {
                holds = holdsAt(parsed, variable, t);
            } catch (RuntimeException ex) {
                if (intervalStart != null) {
                    intervals.add(new Interval(intervalStart, t - step));
                    intervalStart = null;
                }
                continue;
            }

            if (holds && intervalStart == null) {
                intervalStart = t;
            } else if (!holds && intervalStart != null) {
                intervals.add(new Interval(intervalStart, t - step));
                intervalStart = null;
            }
        }

        if (intervalStart != null) {
            intervals.add(new Interval(intervalStart, max));
        }
        return intervals;
    }

    /**
     * Returns grid cells (horizontal, vertical) in math coordinates where the inequality holds.
     */
    public List<PlanePoint> evaluateRegion(String inequality,
                                           String horizontalVar, String verticalVar,
                                           double hMin, double hMax,
                                           double vMin, double vMax,
                                           int gridSize) {
        ParsedInequality parsed = parse(inequality);
        List<PlanePoint> region = new ArrayList<>();
        double hStep = (hMax - hMin) / gridSize;
        double vStep = (vMax - vMin) / gridSize;

        for (int i = 0; i <= gridSize; i++) {
            double h = hMin + i * hStep;
            for (int j = 0; j <= gridSize; j++) {
                double v = vMin + j * vStep;
                try {
                    if (holdsAt(parsed, horizontalVar, verticalVar, h, v)) {
                        region.add(new PlanePoint(h, v));
                    }
                } catch (RuntimeException ignored) {
                    // Skip undefined grid cells.
                }
            }
        }
        return region;
    }

    public ParsedInequality parse(String inequality) {
        String clean = inequality.replaceAll("\\s+", "");
        Matcher matcher = INEQUALITY_PATTERN.matcher(clean);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid inequality: " + inequality);
        }
        String left = matcher.group(1).trim();
        String operator = matcher.group(2).trim();
        String right = matcher.group(3).trim();
        if (left.isEmpty() || right.isEmpty()) {
            throw new IllegalArgumentException("Both sides of the inequality must be non-empty");
        }
        return new ParsedInequality(left, operator, right);
    }

    public record ParsedInequality(String left, String operator, String right) {}

    public VariableHelper.GraphContext analyzeInequality(String inequality) {
        ParsedInequality parsed = parse(inequality);
        return VariableHelper.analyze(parsed.left(), parsed.right());
    }

    private boolean holdsAt(ParsedInequality parsed, String variable, double value) {
        double leftVal = evaluator.evaluateWithVariable(parsed.left(), variable, value);
        double rightVal = evaluator.evaluateWithVariable(parsed.right(), variable, value);
        return compare(parsed.operator(), leftVal, rightVal);
    }

    private boolean holdsAt(ParsedInequality parsed,
                            String horizontalVar, String verticalVar,
                            double horizontal, double vertical) {
        Map<String, Double> bindings = new HashMap<>();
        bindings.put(horizontalVar, horizontal);
        bindings.put(verticalVar, vertical);
        double leftVal = evaluator.evaluateWithVariables(parsed.left(), bindings);
        double rightVal = evaluator.evaluateWithVariables(parsed.right(), bindings);
        return compare(parsed.operator(), leftVal, rightVal);
    }

    private boolean compare(String operator, double leftVal, double rightVal) {
        return switch (operator) {
            case "<" -> leftVal < rightVal;
            case ">" -> leftVal > rightVal;
            case "<=" -> leftVal <= rightVal;
            case ">=" -> leftVal >= rightVal;
            default -> throw new IllegalArgumentException("Unknown operator: " + operator);
        };
    }
}
