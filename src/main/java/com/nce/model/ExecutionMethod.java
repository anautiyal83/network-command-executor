package com.nce.model;

public enum ExecutionMethod {
    CLI,
    API;

    public static ExecutionMethod fromString(String s) {
        if (s == null) {
            return CLI;
        }
        String upper = s.trim().toUpperCase();
        if ("API".equals(upper)) {
            return API;
        }
        return CLI;
    }
}
