package com.visualcalc.model;

import java.util.List;

/**
 * Calculator is the MODEL in our MVC architecture.
 *
 * It knows NOTHING about JavaFX, buttons, or text fields.
 * It only knows about numbers and math rules.
 *
 * This separation matters: tomorrow we could reuse this exact class
 * in an Android app, a REST API, or a command-line tool, because it
 * has zero dependency on how the user interacts with it.
 */
public class Calculator {

    // Memory register for M+, M-, MR, MC operations.
    private double memory = 0.0;

    public double add(double a, double b) {
        return a + b;
    }

    public double subtract(double a, double b) {
        return a - b;
    }

    public double multiply(double a, double b) {
        return a * b;
    }

    /**
     * Division needs a guard clause: dividing by zero is mathematically
     * undefined, and in Java, double division by zero doesn't throw —
     * it silently returns Infinity or NaN. We enforce a real exception
     * so the Controller can catch it and show a friendly error instead
     * of printing "Infinity" to the user.
     */
    public double divide(double a, double b) {
        if (b == 0) {
            throw new ArithmeticException("Cannot divide by zero");
        }
        return a / b;
    }

    public double power(double base, double exponent) {
        return Math.pow(base, exponent);
    }

    public double squareRoot(double a) {
        if (a < 0) {
            throw new ArithmeticException("Cannot take square root of a negative number");
        }
        return Math.sqrt(a);
    }

    public double percentage(double a) {
        return a / 100.0;
    }

    public double modulo(double a, double b) {
        if (b == 0) {
            throw new ArithmeticException("Cannot perform modulo by zero");
        }
        return a % b;
    }

    /**
     * Factorial is only defined for non-negative integers, so we validate
     * both conditions before looping. We use long, not int, because
     * factorials grow extremely fast (13! already overflows an int).
     */
    public long factorial(double value) {
        if (value < 0 || value != Math.floor(value)) {
            throw new ArithmeticException("Factorial is only defined for non-negative integers");
        }
        long n = (long) value;
        long result = 1;
        for (long i = 2; i <= n; i++) {
            result *= i;
        }
        return result;
    }

    public double average(List<Double> values) {
        validateNonEmpty(values);
        double sum = 0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.size();
    }

    public double maximum(List<Double> values) {
        validateNonEmpty(values);
        double max = values.get(0);
        for (double v : values) {
            if (v > max) {
                max = v;
            }
        }
        return max;
    }

    public double minimum(List<Double> values) {
        validateNonEmpty(values);
        double min = values.get(0);
        for (double v : values) {
            if (v < min) {
                min = v;
            }
        }
        return min;
    }

    private void validateNonEmpty(List<Double> values) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException("Value list cannot be empty");
        }
    }

    // ---------- Memory operations ----------

    public void memoryAdd(double value) {
        memory += value;
    }

    public void memorySubtract(double value) {
        memory -= value;
    }

    public double memoryRecall() {
        return memory;
    }

    public void memoryClear() {
        memory = 0.0;
    }
}
