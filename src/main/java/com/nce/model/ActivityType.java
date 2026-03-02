package com.nce.model;

public enum ActivityType {
    CREATE,
    MODIFY,
    CREATE_ROLLBACK,
    MODIFY_ROLLBACK,
    CREATE_MODIFY_ROLLBACK;

    public static ActivityType fromString(String s) {
        if (s == null) {
            return null;
        }
        String cleaned = s.trim().toUpperCase();
        if (cleaned.startsWith("$")) {
            cleaned = cleaned.substring(1);
        }
        switch (cleaned) {
            case "CREATE": return CREATE;
            case "MODIFY": return MODIFY;
            case "CREATE_ROLLBACK": return CREATE_ROLLBACK;
            case "MODIFY_ROLLBACK": return MODIFY_ROLLBACK;
            case "CREATE_MODIFY_ROLLBACK": return CREATE_MODIFY_ROLLBACK;
            default: return null;
        }
    }

    public boolean isRollback() {
        return this == CREATE_ROLLBACK || this == MODIFY_ROLLBACK || this == CREATE_MODIFY_ROLLBACK;
    }
}
