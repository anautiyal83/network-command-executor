package com.nce.model;

public enum ActivityCategory {
    PRECHECK,
    EXECUTION,
    POSTCHECK,
    ROLLBACK;

    public static ActivityCategory fromActivityName(String name) {
        if (name == null) {
            return EXECUTION;
        }
        String upper = name.toUpperCase();
        if (upper.contains("_PRECHECK") || upper.endsWith("_PRECHECK")) {
            return PRECHECK;
        }
        if (upper.contains("_ROLLBACK") || upper.endsWith("_ROLLBACK")) {
            return ROLLBACK;
        }
        if (upper.contains("_POSTCHECK") || upper.endsWith("_POSTCHECK")) {
            return POSTCHECK;
        }
        return EXECUTION;
    }
}
