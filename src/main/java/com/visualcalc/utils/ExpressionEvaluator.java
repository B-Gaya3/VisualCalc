package com.visualcalc.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * ExpressionEvaluator turns a raw string like "2+3*4" into a double result,
 * WITHOUT using JavaScript's ScriptEngine or any external math library.
 *
 * We implement this as a classic two-stage interpreter:
 *   1. Tokenizer  (String  -> List<String> tokens)
 *   2. Parser     (List<String> tokens -> double result)
 *
 * The parser is a "recursive descent parser" — a very common, very
 * interview-friendly technique where each grammar rule becomes a method,
 * and rules call each other in order of operator precedence:
 *
 *   expression := term (('+' | '-') term)*
 *   term       := factor (('*' | '/' | '%') factor)*
 *   factor     := unary ('^' factor)?        // '^' is right-associative
 *   unary      := '-' unary | postfix
 *   postfix    := primary ('!')?
 *   primary    := NUMBER | VARIABLE | '(' expression ')' | FUNC '(' expression ')'
 *                 where FUNC is sqrt, sin, cos, or tan
 *
 * Lower-precedence rules (expression) sit on top and call into
 * higher-precedence rules (term, factor...), which is exactly why
 * "2+3*4" correctly evaluates to 14, not 20.
 */
public class ExpressionEvaluator {

    private static final Set<String> FUNCTIONS = Set.of("sqrt", "sin", "cos", "tan");

    // The token stream we are currently parsing, and our read position in it.
    private List<String> tokens;
    private int position;

    // When non-null, letter tokens (x, y, z, …) resolve to these values.
    private Map<String, Double> variables;

    /**
     * Public entry point. Example: evaluate("2+3*4") -> 14.0
     */
    public double evaluate(String expression) {
        return evaluateInternal(expression);
    }

    /**
     * Evaluates an expression with variables bound to concrete values.
     * Example: evaluateWithVariables("x+y", Map.of("x", 2, "y", 3)) -> 5.0
     */
    public double evaluateWithVariables(String expression, Map<String, Double> vars) {
        this.variables = vars;
        try {
            return evaluateInternal(expression);
        } finally {
            this.variables = null;
        }
    }

    /**
     * Evaluates with a single independent variable bound.
     * Example: evaluateWithVariable("y^2", "y", 3) -> 9.0
     */
    public double evaluateWithVariable(String expression, String variable, double value) {
        return evaluateWithVariables(expression, Collections.singletonMap(variable, value));
    }

    /**
     * Evaluates an expression with x substituted by a concrete value.
     * Example: evaluateWithX("x^2+1", 3) -> 10.0
     */
    public double evaluateWithX(String expression, double x) {
        return evaluateWithVariable(expression, "x", x);
    }

    /** Tokenizes an expression for variable detection and parsing. */
    public static List<String> tokenize(String expression) {
        return new ExpressionEvaluator().tokenizeInternal(expression);
    }

    /** True for letter identifiers that are variables, not functions. */
    public static boolean isVariableToken(String token) {
        return token.matches("[a-zA-Z]+") && !FUNCTIONS.contains(token);
    }

    private double evaluateInternal(String expression) {
        this.tokens = tokenizeInternal(expression);
        this.position = 0;

        if (tokens.isEmpty()) {
            throw new IllegalArgumentException("Empty expression");
        }

        double result = parseExpression();

        if (position != tokens.size()) {
            throw new IllegalArgumentException("Unexpected token: " + tokens.get(position));
        }
        return result;
    }

    /**
     * Converts a raw string into a list of tokens: numbers, operators,
     * parentheses, and the word "sqrt". We scan character by character
     * so we fully control how numbers (including decimals) are grouped.
     */
    private List<String> tokenizeInternal(String expression) {
        List<String> result = new ArrayList<>();
        String clean = expression.replaceAll("\\s+", "");
        int i = 0;

        while (i < clean.length()) {
            char c = clean.charAt(i);

            if (Character.isDigit(c) || c == '.') {
                StringBuilder number = new StringBuilder();
                while (i < clean.length() && (Character.isDigit(clean.charAt(i)) || clean.charAt(i) == '.')) {
                    number.append(clean.charAt(i));
                    i++;
                }
                result.add(number.toString());
            } else if (Character.isLetter(c)) {
                StringBuilder word = new StringBuilder();
                while (i < clean.length() && Character.isLetter(clean.charAt(i))) {
                    word.append(clean.charAt(i));
                    i++;
                }
                result.add(word.toString());
            } else if ("+-*/^!%()".indexOf(c) >= 0) {
                result.add(String.valueOf(c));
                i++;
            } else {
                throw new IllegalArgumentException("Unknown character: " + c);
            }
        }
        return result;
    }

    // expression := term (('+' | '-') term)*
    private double parseExpression() {
        double value = parseTerm();
        while (position < tokens.size() && isAddSub(tokens.get(position))) {
            String operator = tokens.get(position);
            position++;
            double next = parseTerm();
            value = operator.equals("+") ? value + next : value - next;
        }
        return value;
    }

    // term := factor (('*' | '/' | '%') factor)*
    //
    // We also support IMPLICIT multiplication: "9(3+1)" or "2sqrt(4)" mean
    // the same as "9*(3+1)" and "2*sqrt(4)". We detect this by noticing the
    // next token starts a new primary ('(' or "sqrt") with no operator in
    // between, and treat that as an invisible '*' without consuming a token
    // for it. This matters because GraphGenerator substitutes x with a
    // parenthesized number, so "9x" becomes "9(-3.0)" -- without this,
    // that would fail to parse.
    private double parseTerm() {
        double value = parseFactor();
        while (position < tokens.size() && (isMulDivMod(tokens.get(position)) || startsImplicitFactor(tokens.get(position)))) {
            String operator = isMulDivMod(tokens.get(position)) ? tokens.get(position) : "*";
            if (isMulDivMod(tokens.get(position))) {
                position++;
            }
            double next = parseFactor();
            switch (operator) {
                case "*" -> value = value * next;
                case "/" -> {
                    if (next == 0) throw new ArithmeticException("Cannot divide by zero");
                    value = value / next;
                }
                case "%" -> {
                    if (next == 0) throw new ArithmeticException("Cannot perform modulo by zero");
                    value = value % next;
                }
            }
        }
        return value;
    }

    private boolean startsImplicitFactor(String token) {
        return token.equals("(") || isFunction(token) || isVariable(token);
    }

    // factor := unary ('^' factor)?   -- right associative, so '^' recurses into itself
    private double parseFactor() {
        double base = parseUnary();
        if (position < tokens.size() && tokens.get(position).equals("^")) {
            position++;
            double exponent = parseFactor();
            return Math.pow(base, exponent);
        }
        return base;
    }

    // unary := '-' unary | postfix
    private double parseUnary() {
        if (position < tokens.size() && tokens.get(position).equals("-")) {
            position++;
            return -parseUnary();
        }
        return parsePostfix();
    }

    // postfix := primary ('!' | '%')*   -- trailing factorial or standalone percent
    private double parsePostfix() {
        double value = parsePrimary();
        while (position < tokens.size() && (tokens.get(position).equals("!") || tokens.get(position).equals("%"))) {
            String operator = tokens.get(position);
            position++;
            value = operator.equals("!") ? factorial(value) : value / 100.0;
        }
        return value;
    }

    // primary := NUMBER | VARIABLE | '(' expression ')' | FUNC '(' expression ')'
    private double parsePrimary() {
        if (position >= tokens.size()) {
            throw new IllegalArgumentException("Unexpected end of expression");
        }
        String token = tokens.get(position);

        if (token.equals("(")) {
            position++;
            double value = parseExpression();
            expect(")");
            return value;
        }

        if (isVariable(token)) {
            if (variables == null || !variables.containsKey(token)) {
                throw new IllegalArgumentException("Unknown variable: " + token);
            }
            position++;
            return variables.get(token);
        }

        if (isFunction(token)) {
            String func = token;
            position++;
            expect("(");
            double value = parseExpression();
            expect(")");
            return applyFunction(func, value);
        }

        if (isNumber(token)) {
            position++;
            return Double.parseDouble(token);
        }

        throw new IllegalArgumentException("Unexpected token: " + token);
    }

    private boolean isVariable(String token) {
        return isVariableToken(token);
    }

    private boolean isFunction(String token) {
        return FUNCTIONS.contains(token);
    }

    private double applyFunction(String func, double value) {
        return switch (func) {
            case "sqrt" -> {
                if (value < 0) throw new ArithmeticException("Cannot take square root of a negative number");
                yield Math.sqrt(value);
            }
            case "sin" -> Math.sin(value);
            case "cos" -> Math.cos(value);
            case "tan" -> Math.tan(value);
            default -> throw new IllegalArgumentException("Unknown function: " + func);
        };
    }

    private void expect(String expected) {
        if (position >= tokens.size() || !tokens.get(position).equals(expected)) {
            throw new IllegalArgumentException("Expected '" + expected + "'");
        }
        position++;
    }

    private double factorial(double value) {
        if (value < 0 || value != Math.floor(value)) {
            throw new ArithmeticException("Factorial is only defined for non-negative integers");
        }
        double result = 1;
        for (int i = 2; i <= (int) value; i++) {
            result *= i;
        }
        return result;
    }

    private boolean isAddSub(String token) {
        return token.equals("+") || token.equals("-");
    }

    private boolean isMulDivMod(String token) {
        return token.equals("*") || token.equals("/") || token.equals("%");
    }

    private boolean isNumber(String token) {
        return token.matches("\\d+(\\.\\d+)?");
    }
}
