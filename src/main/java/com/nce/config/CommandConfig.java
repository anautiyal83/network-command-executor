package com.nce.config;

import java.util.Map;

public class CommandConfig {
    private int index;
    private String description;
    private String targetNe;
    private Integer timeoutMs;
    private ValidationConfig validation;

    /**
     * Named extractors: varName -> ExtractConfig.
     * Mode "first" (default) stores a single String in extractedValues.
     * Mode "all"             stores a List<String> in extractedLists.
     */
    private Map<String, ExtractConfig> extract;

    /**
     * When set, this command is a template that is expanded into N commands at
     * runtime — one per item in the list named by sourceVar.
     */
    private ForEachConfig forEach;

    public CommandConfig() {}

    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTargetNe() {
        return targetNe;
    }

    public void setTargetNe(String targetNe) {
        this.targetNe = targetNe;
    }

    public Integer getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(Integer timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public ValidationConfig getValidation() {
        return validation;
    }

    public void setValidation(ValidationConfig validation) {
        this.validation = validation;
    }

    public Map<String, ExtractConfig> getExtract() {
        return extract;
    }

    public void setExtract(Map<String, ExtractConfig> extract) {
        this.extract = extract;
    }

    public ForEachConfig getForEach() {
        return forEach;
    }

    public void setForEach(ForEachConfig forEach) {
        this.forEach = forEach;
    }
}
