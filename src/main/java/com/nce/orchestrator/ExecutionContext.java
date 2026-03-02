package com.nce.orchestrator;

import com.nce.config.NCEConfig;
import com.nce.connection.ConnectionManager;
import com.nce.executor.CommandExecutor;
import com.nce.report.ResultCollector;
import com.nce.validation.ValidationEngine;

import java.util.HashMap;
import java.util.Map;

/**
 * Shared state during a MOP execution run.
 */
public class ExecutionContext {

    private final NCEConfig config;
    private final ConnectionManager connectionManager;
    private final CommandExecutor commandExecutor;
    private final ValidationEngine validationEngine;
    private final ResultCollector resultCollector;
    private final boolean dryRun;
    private final Map<String, String> extractedValues = new HashMap<>();

    public ExecutionContext(NCEConfig config, ConnectionManager connectionManager,
                           CommandExecutor commandExecutor, ValidationEngine validationEngine,
                           ResultCollector resultCollector, boolean dryRun) {
        this.config = config;
        this.connectionManager = connectionManager;
        this.commandExecutor = commandExecutor;
        this.validationEngine = validationEngine;
        this.resultCollector = resultCollector;
        this.dryRun = dryRun;
    }

    public NCEConfig getConfig() {
        return config;
    }

    public ConnectionManager getConnectionManager() {
        return connectionManager;
    }

    public CommandExecutor getCommandExecutor() {
        return commandExecutor;
    }

    public ValidationEngine getValidationEngine() {
        return validationEngine;
    }

    public ResultCollector getResultCollector() {
        return resultCollector;
    }

    public boolean isDryRun() {
        return dryRun;
    }

    public Map<String, String> getExtractedValues() {
        return extractedValues;
    }

    public void putExtractedValue(String key, String value) {
        extractedValues.put(key, value);
    }
}
