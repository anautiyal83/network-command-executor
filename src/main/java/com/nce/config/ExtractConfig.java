package com.nce.config;

/**
 * Configuration for extracting named values from command output.
 *
 * Supports two modes:
 *   "first" (default) - extract the first regex match into a single String variable
 *   "all"             - extract ALL regex matches into a List<String> variable
 *                       (used as the source for forEach dynamic commands)
 *
 * YAML examples:
 *   # Shorthand - plain string = first mode (backward compatible)
 *   extract:
 *     POD_NAME: "^(\\S+)\\s+Running"
 *
 *   # Full form - collect ALL matches into a list
 *   extract:
 *     WORKER_IPS:
 *       pattern: "(\\d+\\.\\d+\\.\\d+\\.\\d+)"
 *       mode: all
 */
public class ExtractConfig {

    private String pattern;
    private String mode = "first";   // "first" | "all"

    public ExtractConfig() {}

    /** Convenience constructor for plain-string shorthand (first mode). */
    public ExtractConfig(String pattern) {
        this.pattern = pattern;
        this.mode = "first";
    }

    public String getPattern() {
        return pattern;
    }

    public void setPattern(String pattern) {
        this.pattern = pattern;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public boolean isAllMode() {
        return "all".equalsIgnoreCase(mode);
    }
}
