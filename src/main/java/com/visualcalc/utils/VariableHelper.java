package com.visualcalc.utils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Detects variables in expressions and picks graph axes when more than one
 * letter appears. The canvas is always 2D, so:
 *   - 0 variables  → flat horizontal line (constant)
 *   - 1 variable   → plot output vs that variable (x, y, z, t, …)
 *   - 2 variables  → equation/inequality drawn in the (var₁, var₂) plane
 *   - 3+ variables → not supported on a flat graph
 */
public final class VariableHelper {

    private static final List<String> HORIZONTAL_PRIORITY = List.of("x", "y", "z", "t", "n", "a", "b", "c");

    private VariableHelper() {}

    public enum GraphKind {
        CONSTANT,
        SINGLE_VARIABLE,
        TWO_VARIABLE,
        TOO_MANY_VARIABLES
    }

    public record GraphContext(
        GraphKind kind,
        Set<String> variables,
        String horizontalVar,
        String verticalVar
    ) {}

    public static Set<String> findVariables(String... expressions) {
        Set<String> vars = new LinkedHashSet<>();
        for (String expression : expressions) {
            if (expression == null || expression.isBlank()) {
                continue;
            }
            for (String token : ExpressionEvaluator.tokenize(expression)) {
                if (ExpressionEvaluator.isVariableToken(token)) {
                    vars.add(token);
                }
            }
        }
        return vars;
    }

    public static GraphContext analyze(String... expressions) {
        Set<String> vars = findVariables(expressions);
        return classify(vars);
    }

    public static GraphContext classify(Set<String> vars) {
        if (vars.size() > 2) {
            return new GraphContext(GraphKind.TOO_MANY_VARIABLES, vars, null, null);
        }
        if (vars.size() == 2) {
            List<String> ordered = orderTwo(vars);
            return new GraphContext(GraphKind.TWO_VARIABLE, vars, ordered.get(0), ordered.get(1));
        }
        if (vars.size() == 1) {
            String only = vars.iterator().next();
            return new GraphContext(GraphKind.SINGLE_VARIABLE, vars, only, null);
        }
        return new GraphContext(GraphKind.CONSTANT, vars, null, null);
    }

    /** Horizontal axis first (prefers x), then vertical. */
    public static List<String> orderTwo(Set<String> vars) {
        List<String> list = new ArrayList<>(vars);
        list.sort((a, b) -> {
            int pa = HORIZONTAL_PRIORITY.indexOf(a);
            int pb = HORIZONTAL_PRIORITY.indexOf(b);
            if (pa >= 0 && pb >= 0) {
                return Integer.compare(pa, pb);
            }
            if (pa >= 0) {
                return -1;
            }
            if (pb >= 0) {
                return 1;
            }
            return a.compareTo(b);
        });
        return list;
    }

    public static String describeVariables(Set<String> vars) {
        return String.join(", ", vars);
    }
}
