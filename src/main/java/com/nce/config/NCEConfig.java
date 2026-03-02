package com.nce.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class NCEConfig {
    private List<NetworkElementConfig> networkElements = new ArrayList<>();
    private List<ActivityTargetMapping> activityTargetMapping = new ArrayList<>();
    private ActivitySelectionConfig activitySelection = new ActivitySelectionConfig();
    private Map<String, List<CommandConfig>> commands = new LinkedHashMap<>();
    private TimeoutConfig timeouts = new TimeoutConfig();
    private boolean parallelExecution = false;
    private int maxParallelConnections = 1;

    public NCEConfig() {}

    public List<NetworkElementConfig> getNetworkElements() {
        return networkElements;
    }

    public void setNetworkElements(List<NetworkElementConfig> networkElements) {
        this.networkElements = networkElements;
    }

    public List<ActivityTargetMapping> getActivityTargetMapping() {
        return activityTargetMapping;
    }

    public void setActivityTargetMapping(List<ActivityTargetMapping> activityTargetMapping) {
        this.activityTargetMapping = activityTargetMapping;
    }

    public ActivitySelectionConfig getActivitySelection() {
        return activitySelection;
    }

    public void setActivitySelection(ActivitySelectionConfig activitySelection) {
        this.activitySelection = activitySelection;
    }

    public Map<String, List<CommandConfig>> getCommands() {
        return commands;
    }

    public void setCommands(Map<String, List<CommandConfig>> commands) {
        this.commands = commands;
    }

    public TimeoutConfig getTimeouts() {
        return timeouts;
    }

    public void setTimeouts(TimeoutConfig timeouts) {
        this.timeouts = timeouts;
    }

    public boolean isParallelExecution() {
        return parallelExecution;
    }

    public void setParallelExecution(boolean parallelExecution) {
        this.parallelExecution = parallelExecution;
    }

    public int getMaxParallelConnections() {
        return maxParallelConnections;
    }

    public void setMaxParallelConnections(int maxParallelConnections) {
        this.maxParallelConnections = maxParallelConnections;
    }

    /**
     * Find a network element config by its ID.
     */
    public NetworkElementConfig findNetworkElement(String id) {
        if (id == null) return null;
        for (NetworkElementConfig ne : networkElements) {
            if (id.equals(ne.getId())) {
                return ne;
            }
        }
        return null;
    }

    /**
     * Resolve target NE for an activity name using activityTargetMapping.
     * Supports simple wildcard patterns (e.g., "*OAM*").
     */
    public String resolveTargetNe(String activityName) {
        if (activityTargetMapping == null) return null;
        for (ActivityTargetMapping mapping : activityTargetMapping) {
            if (matchesPattern(activityName, mapping.getPattern())) {
                return mapping.getTargetNe();
            }
        }
        return null;
    }

    /**
     * Get command config for a specific action name and command index.
     */
    public CommandConfig getCommandConfig(String actionName, int index) {
        List<CommandConfig> configs = commands.get(actionName);
        if (configs == null) return null;
        for (CommandConfig cc : configs) {
            if (cc.getIndex() == index) {
                return cc;
            }
        }
        return null;
    }

    private boolean matchesPattern(String text, String pattern) {
        if (pattern == null || text == null) return false;
        if ("*".equals(pattern)) return true;
        // Simple wildcard: *TEXT* or TEXT* or *TEXT
        String regex = "^" + pattern.replace("*", ".*") + "$";
        return text.matches(regex);
    }

    /**
     * Activity target mapping entry.
     */
    public static class ActivityTargetMapping {
        private String pattern;
        private String targetNe;

        public ActivityTargetMapping() {}

        public String getPattern() {
            return pattern;
        }

        public void setPattern(String pattern) {
            this.pattern = pattern;
        }

        public String getTargetNe() {
            return targetNe;
        }

        public void setTargetNe(String targetNe) {
            this.targetNe = targetNe;
        }
    }
}
