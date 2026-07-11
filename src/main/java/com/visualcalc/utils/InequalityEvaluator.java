package com.visualcalc.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * InequalityEvaluator determines which x-values satisfy a single-variable
 * inequality such as "x^2<9" or "2>x".
 *
 * Because this app only ever has one variable (x), an inequality here is
 * NOT a 2D shaded region like a textbook y > x² picture — it is simply
 * "which x-values make this true", i.e. a set of intervals on the x-axis.
 *
 * Algorithm:
 *   1. Parse into left expression, operator, right expression
 *   2. Sample across [xMin, xMax]
 *   3. At each sample, evaluate both sides and check the comparison
 *   4. Merge consecutive true samples into intervals for drawing
 */
public class InequalityEvaluator {

    /** A contiguous x-range where the inequality holds. */
    public record Interval(double start, double end) {}

    private static final Pattern INEQUALITY_PATTERN =
        Pattern.compile("(.+?)(<=|>=|<|>)(.+)");

    private final ExpressionEvaluator evaluator = new ExpressionEvaluator();

    /**
     * Finds all x-intervals within [xMin, xMax] where the inequality is true.
     */
    public List<Interval> evaluate(String inequality, double xMin, double xMax, double step) {
        ParsedInequality parsed = parse(inequality);

        List<Interval> intervals = new ArrayList<>();
        Double intervalStart = null;

        for (double x = xMin; x <= xMax + step / 2; x += step) {
            boolean holds;
            try {
                holds = holdsAt(parsed, x);
            } catch (RuntimeException ex) {
                if (intervalStart != null) {
                    intervals.add(new Interval(intervalStart, x - step));
                    intervalStart = null;
                }
                continue;
            }

            if (holds && intervalStart == null) {
                intervalStart = x;
            } else if (!holds && intervalStart != null) {
                intervals.add(new Interval(intervalStart, x - step));
                intervalStart = null;
            }
        }

        if (intervalStart != null) {
            intervals.add(new Interval(intervalStart, xMax));
        }
        return intervals;
    }

    /** Parses "x^2<9" into left, operator, right. */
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

    private boolean holdsAt(ParsedInequality parsed, double x) {
        double leftVal = evaluator.evaluateWithX(parsed.left(), x);
        double rightVal = evaluator.evaluateWithX(parsed.right(), x);
        return switch (parsed.operator()) {
            case "<" -> leftVal < rightVal;
            case ">" -> leftVal > rightVal;
            case "<=" -> leftVal <= rightVal;
            case ">=" -> leftVal >= rightVal;
            default -> throw new IllegalArgumentException("Unknown operator: " + parsed.operator());
        };
    }
}
