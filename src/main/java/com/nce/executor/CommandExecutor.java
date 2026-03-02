package com.nce.executor;

import com.nce.config.CommandConfig;
import com.nce.config.ExtractConfig;
import com.nce.config.ForEachConfig;
import com.nce.config.NCEConfig;
import com.nce.config.ValidationConfig;
import com.nce.connection.CommandTransport;
import com.nce.connection.ConnectionManager;
import com.nce.model.CommandLine;
import com.nce.report.CommandResult;
import com.nce.report.CommandResultDetail;
import com.nce.validation.ValidationEngine;
import com.nce.validation.ValidationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Executes commands: send to transport, substitute variables, validate output, collect results.
 *
 * Supports two advanced features:
 *
 *   1. Dependent Commands — ${VAR} placeholders in MOP command text are substituted
 *      at runtime from values extracted by earlier commands in the same phase.
 *
 *   2. Dynamic Commands (forEach) — a command tagged with ForEachConfig is expanded
 *      into N commands at runtime, one per item in the named extracted list.
 *      executeExpanded() returns a List<CommandResult> (one entry per expansion).
 */
public class CommandExecutor {

    private static final Logger log = LoggerFactory.getLogger(CommandExecutor.class);

    private final NCEConfig config;
    private final ConnectionManager connectionManager;
    private final ValidationEngine validationEngine;

    // Extracted single values:  ${VAR_NAME} → value
    private final Map<String, String> extractedValues = new HashMap<>();

    // Extracted lists (mode=all):  VARNAME → [item1, item2, ...]
    // Used as source for forEach dynamic expansion.
    private final Map<String, List<String>> extractedLists = new HashMap<>();

    public CommandExecutor(NCEConfig config, ConnectionManager connectionManager,
                           ValidationEngine validationEngine) {
        this.config = config;
        this.connectionManager = connectionManager;
        this.validationEngine = validationEngine;
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Execute (or dry-run) a command, expanding it if forEach is configured.
     * Always returns a list; regular commands return a single-element list.
     *
     * @param commandLine the MOP command (may contain ${VAR} placeholders)
     * @param actionName  action this command belongs to
     * @param cmdIndex    0-based index within the action
     * @param targetNeId  default NE for this activity
     * @param dryRun      if true, skip actual execution
     * @return one result per execution (multiple for forEach)
     */
    public List<CommandResult> executeExpanded(CommandLine commandLine, String actionName,
                                               int cmdIndex, String targetNeId, boolean dryRun) {
        CommandConfig cmdConfig = config.getCommandConfig(actionName, cmdIndex);
        ForEachConfig forEach = (cmdConfig != null) ? cmdConfig.getForEach() : null;

        if (forEach == null) {
            // Normal single command
            CommandResult result = dryRun
                    ? dryRun(commandLine, actionName, cmdIndex, targetNeId)
                    : execute(commandLine, actionName, cmdIndex, targetNeId);
            return Collections.singletonList(result);
        }

        // --- Dynamic expansion ---
        List<String> items = extractedLists.get(forEach.getSourceVar());

        if (dryRun) {
            // In dry-run, the list won't be populated, so show a descriptive placeholder
            return Collections.singletonList(
                    dryRunForEach(commandLine, actionName, cmdIndex, targetNeId, forEach));
        }

        if (items == null || items.isEmpty()) {
            log.warn("[forEach] Source list '{}' is empty or not yet extracted for cmd#{} of '{}'. " +
                     "Executing template command as-is.", forEach.getSourceVar(), cmdIndex, actionName);
            return Collections.singletonList(execute(commandLine, actionName, cmdIndex, targetNeId));
        }

        log.info("[forEach] Expanding cmd#{} of '{}' into {} commands ({}={})",
                cmdIndex, actionName, items.size(), forEach.getSourceVar(), items);

        List<CommandResult> results = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            String item = items.get(i);
            // Temporarily inject itemVar so substituteVariables() can replace it
            extractedValues.put(forEach.getItemVar(), item);
            try {
                CommandResult result = execute(commandLine, actionName, cmdIndex, targetNeId);
                results.add(result);
            } finally {
                extractedValues.remove(forEach.getItemVar());
            }
        }
        return results;
    }

    /**
     * Execute a block of consecutive commands for each item in a list (block forEach).
     *
     * The first command in the block carries the ForEachConfig (with commandCount > 1).
     * Every command in the block shares the same itemVar substitution.
     *
     * Execution order for WORKER_NODES = [wrk01, wrk02] and a block of 3 commands:
     *   cmd6/wrk01  →  cmd7/wrk01  →  cmd8/wrk01
     *   cmd6/wrk02  →  cmd7/wrk02  →  cmd8/wrk02
     *
     * @param block         the consecutive CommandLines forming this group
     * @param actionName    action these commands belong to
     * @param firstCmdIndex config index of the first command in the block
     * @param targetNeId    default target NE
     * @param dryRun        if true, skip actual execution
     * @return all results ordered by item then by command within the block
     */
    public List<CommandResult> executeExpandedBlock(List<CommandLine> block, String actionName,
                                                    int firstCmdIndex, String targetNeId, boolean dryRun) {
        CommandConfig firstConfig = config.getCommandConfig(actionName, firstCmdIndex);
        ForEachConfig forEach = (firstConfig != null) ? firstConfig.getForEach() : null;

        if (forEach == null) {
            // No forEach on first command — fall back to individual execution
            List<CommandResult> results = new ArrayList<>();
            for (int i = 0; i < block.size(); i++) {
                results.addAll(executeExpanded(block.get(i), actionName, firstCmdIndex + i, targetNeId, dryRun));
            }
            return results;
        }

        if (dryRun) {
            List<CommandResult> results = new ArrayList<>();
            for (int i = 0; i < block.size(); i++) {
                CommandConfig cmdConfig = config.getCommandConfig(actionName, firstCmdIndex + i);
                String description = resolveDescription(cmdConfig, actionName)
                        + " [forEachBlock over " + forEach.getSourceVar() + "]";
                String neId = resolveNeId(cmdConfig, targetNeId);
                ValidationConfig valConfig = (cmdConfig != null) ? cmdConfig.getValidation() : null;
                boolean validationEnabled = (valConfig != null && valConfig.isEnabled());
                String validationCriteria = (valConfig != null) ? valConfig.getCriteria() : null;
                String command = block.get(i).getCommand();
                log.info("[DRY-RUN] [forEachBlock:{}→{}] [{}] cmd#{} -> NE:{} : {}",
                        forEach.getSourceVar(), forEach.getItemVar(), actionName,
                        firstCmdIndex + i, neId, command);
                results.add(buildResult(command, description, true, null,
                        validationEnabled, validationCriteria, ValidationResult.skipped(), null));
            }
            return results;
        }

        List<String> items = extractedLists.get(forEach.getSourceVar());
        if (items == null || items.isEmpty()) {
            log.warn("[forEachBlock] Source list '{}' is empty or not yet extracted for block at cmd#{} of '{}'.",
                    forEach.getSourceVar(), firstCmdIndex, actionName);
            List<CommandResult> results = new ArrayList<>();
            for (int i = 0; i < block.size(); i++) {
                results.add(execute(block.get(i), actionName, firstCmdIndex + i, targetNeId));
            }
            return results;
        }

        log.info("[forEachBlock] Expanding {} commands at cmd#{} of '{}' x {} items ({}={})",
                block.size(), firstCmdIndex, actionName, items.size(), forEach.getSourceVar(), items);

        List<CommandResult> results = new ArrayList<>();
        for (String item : items) {
            extractedValues.put(forEach.getItemVar(), item);
            try {
                for (int i = 0; i < block.size(); i++) {
                    CommandResult result = execute(block.get(i), actionName, firstCmdIndex + i, targetNeId);
                    results.add(result);
                }
            } finally {
                extractedValues.remove(forEach.getItemVar());
            }
        }
        return results;
    }

    /**
     * Execute a single command (no forEach handling).
     * Called directly or from executeExpanded.
     */
    public CommandResult execute(CommandLine commandLine, String actionName,
                                 int cmdIndex, String targetNeId) {
        CommandConfig cmdConfig = config.getCommandConfig(actionName, cmdIndex);

        String neId = resolveNeId(cmdConfig, targetNeId);
        long timeoutMs = resolveTimeout(cmdConfig);
        String description = resolveDescription(cmdConfig, actionName);
        ValidationConfig valConfig = (cmdConfig != null) ? cmdConfig.getValidation() : null;

        // Resolve ${VAR} in all validation fields so expressions like
        // "expression: ${EXTRACTED_IP}" are substituted at runtime.
        ValidationConfig resolvedValConfig = resolveValidationConfig(valConfig);

        boolean validationEnabled = (resolvedValConfig != null && resolvedValConfig.isEnabled());
        String validationCriteria = (resolvedValConfig != null) ? resolvedValConfig.getCriteria() : null;

        // Substitute ${VAR} placeholders from previously extracted values
        String command = substituteVariables(commandLine.getCommand());

        String rawOutput = null;
        boolean executionSuccess = true;
        String reasonOfFailure = null;

        try {
            CommandTransport transport = connectionManager.getConnection(neId);
            if (transport == null) {
                throw new Exception("No connection available for NE '" + neId + "'");
            }

            log.info("Executing [{}] cmd#{}: {}", actionName, cmdIndex, command);
            rawOutput = transport.execute(command, timeoutMs);

            // Extract values for use in subsequent commands
            if (cmdConfig != null && cmdConfig.getExtract() != null) {
                for (Map.Entry<String, ExtractConfig> entry : cmdConfig.getExtract().entrySet()) {
                    extractValue(entry.getKey(), entry.getValue(), rawOutput);
                }
            }

        } catch (Exception e) {
            executionSuccess = false;
            reasonOfFailure = e.getMessage();
            log.error("Command execution failed [{}] cmd#{}: {}", actionName, cmdIndex, e.getMessage());
        }

        // Validate using the resolved config (expression already has ${VAR} substituted)
        ValidationResult valResult = runValidation(validationEnabled, resolvedValConfig, rawOutput);

        return buildResult(command, description, executionSuccess, reasonOfFailure,
                           validationEnabled, validationCriteria, valResult, rawOutput);
    }

    /**
     * Dry-run a single command (no forEach handling).
     */
    public CommandResult dryRun(CommandLine commandLine, String actionName,
                                int cmdIndex, String targetNeId) {
        CommandConfig cmdConfig = config.getCommandConfig(actionName, cmdIndex);

        String description = resolveDescription(cmdConfig, actionName);
        String neId = resolveNeId(cmdConfig, targetNeId);
        ValidationConfig valConfig = (cmdConfig != null) ? cmdConfig.getValidation() : null;
        boolean validationEnabled = (valConfig != null && valConfig.isEnabled());
        String validationCriteria = (valConfig != null) ? valConfig.getCriteria() : null;

        // Still substitute known variables (those extracted in earlier dry-run steps — will be empty)
        String command = substituteVariables(commandLine.getCommand());

        log.info("[DRY-RUN] [{}] cmd#{} -> NE:{} : {}", actionName, cmdIndex, neId, command);

        return buildResult(command, description, true, null,
                           validationEnabled, validationCriteria, ValidationResult.skipped(), null);
    }

    /** Accessor so tests / orchestrator can inspect extracted state. */
    public Map<String, String> getExtractedValues() {
        return extractedValues;
    }

    public Map<String, List<String>> getExtractedLists() {
        return extractedLists;
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Return a copy of the ValidationConfig with ${VAR} placeholders substituted
     * in expression, criteria, successMessage, and failureMessage.
     *
     * This allows dynamic validation, e.g.:
     *   expression: "${EXTRACTED_IP}"   → resolved at runtime to the actual IP
     *   criteria:   "IP ${EXTRACTED_IP} should be present in routing table"
     *
     * If valConfig is null or extractedValues is empty the original is returned as-is.
     */
    private ValidationConfig resolveValidationConfig(ValidationConfig valConfig) {
        if (valConfig == null || extractedValues.isEmpty()) {
            return valConfig;
        }
        ValidationConfig resolved = new ValidationConfig();
        resolved.setEnabled(valConfig.isEnabled());
        resolved.setType(valConfig.getType());
        resolved.setNegate(valConfig.isNegate());
        resolved.setExpression(substituteVariables(valConfig.getExpression()));
        resolved.setCriteria(substituteVariables(valConfig.getCriteria()));
        resolved.setSuccessMessage(substituteVariables(valConfig.getSuccessMessage()));
        resolved.setFailureMessage(substituteVariables(valConfig.getFailureMessage()));
        return resolved;
    }

    /**
     * Replace every ${VAR_NAME} in the command with the corresponding extracted value.
     * Unknown placeholders are left as-is.
     */
    private String substituteVariables(String command) {
        if (command == null || extractedValues.isEmpty()) {
            return command;
        }
        for (Map.Entry<String, String> entry : extractedValues.entrySet()) {
            command = command.replace("${" + entry.getKey() + "}", entry.getValue());
        }
        return command;
    }

    /**
     * Extract a named value from command output.
     *  mode=first → stores one String in extractedValues
     *  mode=all   → stores List<String> in extractedLists
     */
    private void extractValue(String name, ExtractConfig ec, String output) {
        if (ec == null || ec.getPattern() == null || output == null) {
            return;
        }
        try {
            Pattern pattern = Pattern.compile(ec.getPattern(), Pattern.MULTILINE);
            if (ec.isAllMode()) {
                List<String> values = new ArrayList<>();
                Matcher matcher = pattern.matcher(output);
                while (matcher.find()) {
                    values.add(matcher.groupCount() > 0 ? matcher.group(1) : matcher.group());
                }
                extractedLists.put(name, values);
                log.info("Extracted list {}={} ({} items)", name, values, values.size());
            } else {
                Matcher matcher = pattern.matcher(output);
                if (matcher.find()) {
                    String value = matcher.groupCount() > 0 ? matcher.group(1) : matcher.group();
                    extractedValues.put(name, value);
                    log.info("Extracted {}={}", name, value);
                } else {
                    log.warn("No match for extraction '{}' with pattern '{}'", name, ec.getPattern());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract '{}': {}", name, e.getMessage());
        }
    }

    /**
     * Dry-run placeholder for a forEach command (list not yet populated).
     */
    private CommandResult dryRunForEach(CommandLine commandLine, String actionName,
                                        int cmdIndex, String targetNeId, ForEachConfig forEach) {
        CommandConfig cmdConfig = config.getCommandConfig(actionName, cmdIndex);
        String description = resolveDescription(cmdConfig, actionName)
                + " [forEach over " + forEach.getSourceVar() + "]";
        String neId = resolveNeId(cmdConfig, targetNeId);
        ValidationConfig valConfig = (cmdConfig != null) ? cmdConfig.getValidation() : null;
        boolean validationEnabled = (valConfig != null && valConfig.isEnabled());
        String validationCriteria = (valConfig != null) ? valConfig.getCriteria() : null;

        String command = commandLine.getCommand();
        log.info("[DRY-RUN] [forEach:{}→{}] [{}] cmd#{} -> NE:{} : {}",
                forEach.getSourceVar(), forEach.getItemVar(), actionName, cmdIndex, neId, command);

        return buildResult(command, description, true, null,
                           validationEnabled, validationCriteria, ValidationResult.skipped(), null);
    }

    private ValidationResult runValidation(boolean validationEnabled, ValidationConfig valConfig,
                                           String rawOutput) {
        if (!validationEnabled) {
            return ValidationResult.skipped();
        }
        if (rawOutput == null) {
            return ValidationResult.failure("Cannot validate - no output (execution failed)");
        }
        return validationEngine.validate(rawOutput, valConfig);
    }

    private CommandResult buildResult(String command, String description,
                                      boolean executionSuccess, String reasonOfFailure,
                                      boolean validationEnabled, String validationCriteria,
                                      ValidationResult valResult, String rawOutput) {
        Map<String, CommandResultDetail> resultMap = new HashMap<>();
        resultMap.put(command, new CommandResultDetail(
                command,
                description,
                executionSuccess,
                reasonOfFailure,
                validationEnabled,
                validationCriteria,
                valResult.getStatus().name(),
                valResult.getConclusion(),
                rawOutput
        ));
        return new CommandResult(resultMap);
    }

    private String resolveNeId(CommandConfig cmdConfig, String activityNeId) {
        if (cmdConfig != null && cmdConfig.getTargetNe() != null) {
            return cmdConfig.getTargetNe();
        }
        return activityNeId;
    }

    private long resolveTimeout(CommandConfig cmdConfig) {
        if (cmdConfig != null && cmdConfig.getTimeoutMs() != null) {
            return cmdConfig.getTimeoutMs();
        }
        return config.getTimeouts().getCommandTimeoutMs();
    }

    private String resolveDescription(CommandConfig cmdConfig, String fallback) {
    	 String raw = (cmdConfig != null && cmdConfig.getDescription() != null)
              ? cmdConfig.getDescription()
             : fallback;
    	 
      return substituteVariables(raw);  
    }
}
