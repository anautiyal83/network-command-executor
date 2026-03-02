package com.nce.report;

/**
 * Accumulates command results during execution and builds the flat PhaseReport.
 *
 * beginActivity / endActivity are kept for compatibility with ActivityRunner
 * but have no effect on the flat report structure.
 */
public class ResultCollector {

    private final PhaseReport report;

    public ResultCollector() {
        this.report = new PhaseReport();
    }

    /** No-op — activity boundaries are not reflected in the flat report. */
    public void beginActivity(String activityName, String actionName) {}

    /**
     * Add a command result to the flat report map.
     * For forEach expansions, call this once per expanded command.
     */
    public void addCommandResult(CommandResult result) {
        report.addCommandResult(result);
    }

    /** No-op — activity boundaries are not reflected in the flat report. */
    public void endActivity() {}

    public PhaseReport getReport() {
        return report;
    }
}
