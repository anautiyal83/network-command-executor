package com.nce.validation;

/**
 * Validates by checking if the output contains the expression as a substring.
 */
public class ContainsValidator implements Validator {

    @Override
    public boolean matches(String output, String expression) {
        if (output == null || expression == null) {
            return false;
        }
        return output.contains(expression);
    }
}
