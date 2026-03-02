package com.nce.config;

public class TimeoutConfig {
    private long connectionTimeoutMs = 30000;
    private long commandTimeoutMs = 120000;
    private int commandRetries = 1;
    private long retryDelayMs = 5000;

    public TimeoutConfig() {}

    public long getConnectionTimeoutMs() {
        return connectionTimeoutMs;
    }

    public void setConnectionTimeoutMs(long connectionTimeoutMs) {
        this.connectionTimeoutMs = connectionTimeoutMs;
    }

    public long getCommandTimeoutMs() {
        return commandTimeoutMs;
    }

    public void setCommandTimeoutMs(long commandTimeoutMs) {
        this.commandTimeoutMs = commandTimeoutMs;
    }

    public int getCommandRetries() {
        return commandRetries;
    }

    public void setCommandRetries(int commandRetries) {
        this.commandRetries = commandRetries;
    }

    public long getRetryDelayMs() {
        return retryDelayMs;
    }

    public void setRetryDelayMs(long retryDelayMs) {
        this.retryDelayMs = retryDelayMs;
    }
}
