package com.nce.report;

import java.util.LinkedHashMap;

/**
 * Report for a single NCE invocation (one phase or one specific activity).
 *
 * Serialized as a flat JSON object:
 * {
 *   "command text 1": { "command": "...", "description": "...", "success": true, ... },
 *   "command text 2": { ... },
 *   ...
 * }
 *
 * Insertion order is preserved so commands appear in execution sequence.
 */
public class PhaseReport {

    // Flat map: command string → result detail.
    // LinkedHashMap preserves the order commands were executed.
    private final LinkedHashMap<String, CommandResultDetail> commandResults = new LinkedHashMap<>();

    private boolean hasFailure = false;

    public PhaseReport() {}

    /**
     * Add the result of one executed command.
     * For forEach-expanded commands, this is called once per expansion.
     */
    public void addCommandResult(CommandResult result) {
        String cmd = result.getCommand();
        CommandResultDetail detail = result.getCommandDetail();
        if (cmd != null && detail != null) {
            //commandResults.put(cmd, detail);
            String key = uniqueKey(cmd);
            commandResults.put(key, detail);
        }
        if (!result.isExecutionSuccess()) {
            hasFailure = true;
        }
    }

    /**
     * Return a key that does not already exist in commandResults.
     * If {@code base} is not taken, return it as-is.
     * Otherwise append " (2)", " (3)", ... until a free slot is found.
     */
    private String uniqueKey(String base) {
    	if (!commandResults.containsKey(base)) {
    		return base;
    	}
    	int n = 2;
    	while (commandResults.containsKey(base + " (" + n + ")")) {
    		n++;
    	}
    	return base + " (" + n + ")";
    }
    
    /**
     * The flat map that is serialized directly to JSON.
     */
    public LinkedHashMap<String, CommandResultDetail> getCommandResults() {
        return commandResults;
    }

    public String getOverallStatus() {
        return hasFailure ? "FAILURE" : "SUCCESS";
    }

    public boolean isSuccess() {
        return !hasFailure;
    }
}
