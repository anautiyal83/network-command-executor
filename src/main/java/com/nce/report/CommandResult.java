package com.nce.report;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.annotations.SerializedName;

public class CommandResult {

    @SerializedName("command")
    private Map<String, CommandResultDetail> commandMap = new HashMap<>();

    public CommandResult(Map<String, CommandResultDetail> command) {
		super();
		this.commandMap = command;
	}

	public Map<String, CommandResultDetail> getCommandMap() {
        return commandMap;
    }

    public void setCommandMap(Map<String, CommandResultDetail> command) {
        this.commandMap = command;
    }

    public boolean isExecutionSuccess() {

        if (commandMap == null || commandMap.isEmpty()) {
            return false;
        }

        return commandMap.values()
                      .stream()
                      .findFirst()
                      .map(CommandResultDetail::isExecutionSuccess)
                      .orElse(false);
    }
    
    public String getReasonOfFailure() {

        if (commandMap == null || commandMap.isEmpty()) {
            return null;
        }

        return commandMap.values()
                      .stream()
                      .findFirst()
                      .map(CommandResultDetail::getReasonOfFailure)
                      .orElse(null);
    }
    
    public CommandResultDetail getCommandDetail() {

        if (commandMap == null || commandMap.isEmpty()) {
            return null;
        }

        return commandMap.values()
                      .stream()
                      .findFirst()
                      .orElse(null);
    }
    
    public String getCommand() {

        if (commandMap == null || commandMap.isEmpty()) {
            return null;
        }

        return commandMap.keySet()
                      .stream()
                      .findFirst()
                      .orElse(null);
    }
}
