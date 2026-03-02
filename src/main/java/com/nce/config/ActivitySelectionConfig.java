package com.nce.config;

import java.util.ArrayList;
import java.util.List;

public class ActivitySelectionConfig {
    private List<String> enabledTypes = new ArrayList<>();
    private boolean runPrechecks = true;
    private boolean runExecution = true;
    private boolean runPostchecks = true;

    public ActivitySelectionConfig() {}

    public List<String> getEnabledTypes() {
        return enabledTypes;
    }

    public void setEnabledTypes(List<String> enabledTypes) {
        this.enabledTypes = enabledTypes;
    }

    public boolean isRunPrechecks() {
        return runPrechecks;
    }

    public void setRunPrechecks(boolean runPrechecks) {
        this.runPrechecks = runPrechecks;
    }

    public boolean isRunExecution() {
        return runExecution;
    }

    public void setRunExecution(boolean runExecution) {
        this.runExecution = runExecution;
    }

    public boolean isRunPostchecks() {
        return runPostchecks;
    }

    public void setRunPostchecks(boolean runPostchecks) {
        this.runPostchecks = runPostchecks;
    }

    public boolean isTypeEnabled(String type) {
        if (enabledTypes == null || enabledTypes.isEmpty()) {
            return true;
        }
        for (String t : enabledTypes) {
            if (t.equalsIgnoreCase(type)) {
                return true;
            }
        }
        return false;
    }
}
