package com.nce.model;

public class CommandLine {
    private final String command;
    private final int lineNumber;

    public CommandLine(String command, int lineNumber) {
        this.command = command;
        this.lineNumber = lineNumber;
    }

    public String getCommand() {
        return command;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    @Override
    public String toString() {
        return "CommandLine{line=" + lineNumber + ", cmd='" + command + "'}";
    }
}
