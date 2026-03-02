package com.nce.validation;

/**
 * Result of a validation check.
 */
public class ValidationResult {

    public enum Status {
        success,
        failed,
        skipped
    }

    private final Status status;
    private final String conclusion;

    private ValidationResult(Status status, String conclusion) {
        this.status = status;
        this.conclusion = conclusion;
    }

    public static ValidationResult success(String conclusion) {
        return new ValidationResult(Status.success, conclusion);
    }

    public static ValidationResult failure(String conclusion) {
        return new ValidationResult(Status.failed, conclusion);
    }

    public static ValidationResult skipped() {
        return new ValidationResult(Status.skipped, null);
    }

    public Status getStatus() {
        return status;
    }

    public String getConclusion() {
        return conclusion;
    }

    public boolean isSuccess() {
        return status == Status.success;
    }

    @Override
    public String toString() {
        return "ValidationResult{status=" + status + ", conclusion='" + conclusion + "'}";
    }
}
