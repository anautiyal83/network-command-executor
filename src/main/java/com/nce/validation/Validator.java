package com.nce.validation;

/**
 * Interface for validation strategies.
 */
public interface Validator {

    /**
     * Check if the output matches the expected expression.
     *
     * @param output     the command output to validate
     * @param expression the expected pattern/substring/value
     * @return true if the output matches the expression
     */
    boolean matches(String output, String expression);
}
