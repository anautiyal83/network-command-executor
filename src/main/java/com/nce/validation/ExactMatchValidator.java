package com.nce.validation;

/**
 * Validates by checking exact equality (trimmed).
 */
public class ExactMatchValidator implements Validator {

    @Override
    public boolean matches(String output, String expression) {
        if (output == null || expression == null) {
            return false;
        }
        return output.trim().equals(expression.trim());
    }
}
