package com.nce.report;

import com.google.gson.annotations.SerializedName;

public class CommandResultDetail {

	@SerializedName("command")
    private final String command;

    @SerializedName("description")
    private final String commandDescription;

    @SerializedName("success")
    private final boolean executionStatus;

    @SerializedName("reason")
    private final String reasonOfFailure;

    @SerializedName("validate")
    private final boolean validationEnabled;

    @SerializedName("validation_criteria")
    private final String validationCriteria;

    @SerializedName("validation_status")
    private final String validationStatus;

    @SerializedName("validation_failure_reason")
    private final String validationConclusion;

    @SerializedName("output")
    private final String rawOutput;

    public CommandResultDetail (String command, String commandDescription, boolean executionStatus,
                         String reasonOfFailure, boolean validationEnabled,
                         String validationCriteria, String validationStatus,
                         String validationConclusion, String rawOutput) {
        this.command = command;
        this.commandDescription = commandDescription;
        this.executionStatus = executionStatus;
        this.reasonOfFailure = reasonOfFailure;
        this.validationEnabled = validationEnabled;
        this.validationCriteria = validationCriteria;
        this.validationStatus = validationStatus;
        this.validationConclusion = validationConclusion;
        this.rawOutput = rawOutput;
    }

    public String getCommand() {
        return command;
    }

    public String getCommandDescription() {
        return commandDescription;
    }

    public boolean getExecutionStatus() {
        return executionStatus;
    }

    public String getReasonOfFailure() {
        return reasonOfFailure;
    }

    public boolean isValidationEnabled() {
        return validationEnabled;
    }

    public String getValidationCriteria() {
        return validationCriteria;
    }

    public String getValidationStatus() {
        return validationStatus;
    }

    public String getValidationConclusion() {
        return validationConclusion;
    }

    public String getRawOutput() {
        return rawOutput;
    }

    public boolean isExecutionSuccess() {
        return executionStatus; //"SUCCESS".equals(executionStatus) || "DRY_RUN".equals(executionStatus);
    }

    public boolean isValidationSuccess() {
        return "SUCCESS".equals(validationStatus);
    }
}
