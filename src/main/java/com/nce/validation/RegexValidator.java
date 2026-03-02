package com.nce.validation;

import java.util.regex.Pattern;

/**
 * Validates by checking if the output matches a regular expression pattern.
 */
public class RegexValidator implements Validator {

    @Override
    public boolean matches(String output, String expression) {
        if (output == null || expression == null) {
            return false;
        }
        Pattern pattern = Pattern.compile(expression, Pattern.MULTILINE);
        return pattern.matcher(output).find();
    }
}
