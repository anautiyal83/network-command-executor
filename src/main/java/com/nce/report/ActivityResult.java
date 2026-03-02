package com.nce.report;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Activity-level result grouping command results.
 */
public class ActivityResult {

    @SerializedName("ActivityName")
    private final String activityName;

    @SerializedName("ActionName")
    private final String actionName;

    @SerializedName("Status")
    private String status = "SUCCESS";

    //@SerializedName("Commands")
    //private final List<CommandResult> commands = new ArrayList<>();

    @SerializedName("Commands")
    private final Map<String, CommandResultDetail> commands = new HashMap<String, CommandResultDetail>();
    
    public ActivityResult(String activityName, String actionName) {
        this.activityName = activityName;
        this.actionName = actionName;
    }

    public void addCommandResult(CommandResult result) {
        commands.put(result.getCommand(), result.getCommandDetail());
        if (!result.isExecutionSuccess()) {
            status = "FAILURE";
        }
    }

    public String getActivityName() {
        return activityName;
    }

    public String getActionName() {
        return actionName;
    }

    public String getStatus() {
        return status;
    }

	/*
	 * public List<CommandResult> getCommands() { return commands; }
	 */

    public boolean isSuccess() {
        return "SUCCESS".equals(status);
    }
}
