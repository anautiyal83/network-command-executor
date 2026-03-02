package com.nce.validation;

import com.nce.config.ValidationConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Dispatches validation to the appropriate validator based on rule type.
 */
public class ValidationEngine {

    private static final Logger log = LoggerFactory.getLogger(ValidationEngine.class);

    private final Map<String, Validator> validators = new HashMap<>();

    public ValidationEngine() {
        validators.put("contains", new ContainsValidator());
        validators.put("regex", new RegexValidator());
        validators.put("exact", new ExactMatchValidator());
    }

    /**
     * Validate command output against a validation configuration.
     *
     * @param output           the command output
     * @param validationConfig the validation rules
     * @return the validation result
     */
    public ValidationResult validate(String output, ValidationConfig validationConfig) {
        if (validationConfig == null || !validationConfig.isEnabled()) {
            return ValidationResult.skipped();
        }

        String type = validationConfig.getType();
        if (type == null) {
            log.warn("Validation type is null, skipping validation");
            return ValidationResult.skipped();
        }

        Validator validator = validators.get(type.toLowerCase());
        if (validator == null) {
            log.warn("Unknown validation type '{}', skipping", type);
            return ValidationResult.skipped();
        }

        String expression = validationConfig.getExpression();
        boolean matched = validator.matches(output, expression);
        boolean negate = validationConfig.isNegate();

        // Apply negation: if negate=true, pass when NOT matched
        boolean passed = negate ? !matched : matched;

        String criteria = validationConfig.getCriteria();
        String conclusion;
        if (passed) {
            // Use custom successMessage if set; otherwise build a default conclusion
            String msg = validationConfig.getSuccessMessage();
            conclusion = (msg != null && !msg.isEmpty()) ? msg
                    : buildPassConclusion(criteria, type, expression, negate, matched);
        } else {
            // Use custom failureMessage if set; otherwise build a default conclusion
            String msg = validationConfig.getFailureMessage();
            conclusion = (msg != null && !msg.isEmpty()) ? msg
                    : buildFailConclusion(criteria, type, expression, negate, matched);
        }

        log.debug("Validation [{}]: matched={}, negate={}, passed={}, conclusion='{}'",
                type, matched, negate, passed, conclusion);

        return passed
                ? ValidationResult.success(conclusion)
                : ValidationResult.failure(conclusion);
    }

    private String buildPassConclusion(String criteria, String type, String expression,
                                       boolean negate, boolean matched) {
        if (criteria != null && !criteria.isEmpty()) {
            return criteria + " - PASSED";
        }
        if (negate) {
            return "Pattern '" + expression + "' was " + (matched ? "found" : "not found") + " as expected";
        }
        return "Validation passed: " + type + " check matched";
    }

    private String buildFailConclusion(String criteria, String type, String expression,
                                       boolean negate, boolean matched) {
        if (criteria != null && !criteria.isEmpty()) {
            return criteria + " - FAILED";
        }
        if (negate) {
            return "Pattern '" + expression + "' was unexpectedly found in output";
        }
        return "Validation failed: " + type + " check did not match expression '" + expression + "'";
    }
}
