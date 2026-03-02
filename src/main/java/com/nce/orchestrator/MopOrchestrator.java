package com.nce.orchestrator;

import com.nce.config.NCEConfig;
import com.nce.connection.ConnectionFactory;
import com.nce.connection.ConnectionManager;
import com.nce.executor.CommandExecutor;
import com.nce.model.*;
import com.nce.report.PhaseReport;
import com.nce.report.ReportWriter;
import com.nce.report.ResultCollector;
import com.nce.validation.ValidationEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * Drives a single phase/activity per invocation.
 * Resolves --action arg, filters activities, connects to NEs, executes, and generates report.
 */
public class MopOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(MopOrchestrator.class);

    private static final Set<String> GROUP_ACTIONS = new HashSet<>(
            Arrays.asList("PRECHECK", "POSTCHECK", "ROLLBACK")
    );

    private final NCEConfig config;
    private final MopDocument mopDocument;
    private final boolean dryRun;

    public MopOrchestrator(NCEConfig config, MopDocument mopDocument, boolean dryRun) {
        this.config = config;
        this.mopDocument = mopDocument;
        this.dryRun = dryRun;
    }

    /**
     * Execute based on the --action argument.
     *
     * @param action     PRECHECK, POSTCHECK, ROLLBACK (group), or specific action name
     * @param outputPath path for the JSON report
     * @return true if all commands succeeded
     */
    public boolean execute(String action, String outputPath) throws IOException {
        // Resolve which activities to run
        List<Activity> selectedActivities = resolveActivities(action);

        if (selectedActivities.isEmpty()) {
            log.warn("No activities matched for action '{}'. Check MOP file and activitySelection config.", action);
            return true;
        }

        log.info("Selected {} activities for action '{}':", selectedActivities.size(), action);
        for (Activity a : selectedActivities) {
            log.info("  - {} (type={}, category={})", a.getName(), a.getType(), a.getCategory());
        }

        // Determine which NEs we need to connect to
        Set<String> requiredNes = resolveRequiredNes(selectedActivities);
        log.info("Required network elements: {}", requiredNes);

        // Set up infrastructure
        ValidationEngine validationEngine = new ValidationEngine();
        ConnectionFactory connectionFactory = new ConnectionFactory(config.getTimeouts());
        ConnectionManager connectionManager = new ConnectionManager(config, connectionFactory);
        ResultCollector resultCollector = new ResultCollector();
        CommandExecutor commandExecutor = new CommandExecutor(config, connectionManager, validationEngine);

        ExecutionContext context = new ExecutionContext(
                config, connectionManager, commandExecutor, validationEngine, resultCollector, dryRun);
        ActivityRunner activityRunner = new ActivityRunner(context);

        try {
            // Connect to required NEs (skip in dry-run mode)
            if (!dryRun) {
                connectionManager.connectAll(requiredNes);
            }

            // Execute activities sequentially
            for (Activity activity : selectedActivities) {
                String targetNeId = resolveActivityTargetNe(activity);
                activityRunner.run(activity, targetNeId);
            }

        } finally {
            // Always disconnect
            if (!dryRun) {
                connectionManager.disconnectAll();
            }
        }

        // Generate report
        PhaseReport report = resultCollector.getReport();
        if (outputPath != null) {
            ReportWriter writer = new ReportWriter();
            writer.write(report, outputPath);
        } else {
            // Print to stdout
            ReportWriter writer = new ReportWriter();
            String jsonForReport = writer.toJson(report);
			System.out.println(jsonForReport);
            Files.write(Paths.get("precheck-report.json"), jsonForReport.getBytes());
        }

        log.info("Execution complete. Overall status: {}", report.getOverallStatus());
        return report.isSuccess();
    }

    /**
     * Resolve which activities to run based on the --action argument.
     */
    private List<Activity> resolveActivities(String action) {
        List<Activity> selected = new ArrayList<>();
        String actionUpper = action.toUpperCase();

        if (GROUP_ACTIONS.contains(actionUpper)) {
            // Group action: select all activities of this category
            ActivityCategory category = ActivityCategory.valueOf(actionUpper);
            for (Activity a : mopDocument.getActivitiesByCategory(category)) {
                if (isActivityTypeEnabled(a)) {
                    selected.add(a);
                }
            }
        } else {
            // Specific action name: find the activity containing this action
            for (Activity a : mopDocument.getActivities()) {
                for (ActionEntry entry : a.getActions()) {
                    if (entry.getName().equals(action)) {
                        if (isActivityTypeEnabled(a)) {
                            selected.add(a);
                        }
                        break;
                    }
                }
            }
        }

        return selected;
    }

    /**
     * Check if the activity's type is enabled in the config.
     */
    private boolean isActivityTypeEnabled(Activity activity) {
        if (activity.getType() == null) {
            return true;
        }

        ActivityType type = activity.getType();

        // For rollback types, check if the base types are enabled
        if (type.isRollback()) {
            // Rollbacks are always enabled if their base type is enabled
            switch (type) {
                case CREATE_ROLLBACK:
                    return config.getActivitySelection().isTypeEnabled("CREATE");
                case MODIFY_ROLLBACK:
                    return config.getActivitySelection().isTypeEnabled("MODIFY");
                case CREATE_MODIFY_ROLLBACK:
                    return config.getActivitySelection().isTypeEnabled("CREATE")
                            || config.getActivitySelection().isTypeEnabled("MODIFY");
                default:
                    return true;
            }
        }

        return config.getActivitySelection().isTypeEnabled(type.name());
    }

    /**
     * Determine which network elements are needed for the selected activities.
     */
    private Set<String> resolveRequiredNes(List<Activity> activities) {
        Set<String> neIds = new LinkedHashSet<>();

        for (Activity activity : activities) {
            // Check activity-level mapping
            String activityNe = resolveActivityTargetNe(activity);
            if (activityNe != null) {
                neIds.add(activityNe);
            }

            // Check command-level overrides
            for (ActionEntry action : activity.getActions()) {
                for (int i = 0; i < action.getCommands().size(); i++) {
                    com.nce.config.CommandConfig cmdConfig =
                            config.getCommandConfig(action.getName(), i);
                    if (cmdConfig != null && cmdConfig.getTargetNe() != null) {
                        neIds.add(cmdConfig.getTargetNe());
                    }
                }
            }
        }

        // If we still have no NEs, add the first one from config as fallback
        if (neIds.isEmpty() && !config.getNetworkElements().isEmpty()) {
            neIds.add(config.getNetworkElements().get(0).getId());
        }

        return neIds;
    }

    /**
     * Resolve the target NE for an activity using activityTargetMapping.
     */
    private String resolveActivityTargetNe(Activity activity) {
        // Try mapping by activity name
        String neId = config.resolveTargetNe(activity.getName());
        if (neId != null) {
            return neId;
        }

        // Try mapping by action names within the activity
        for (ActionEntry action : activity.getActions()) {
            neId = config.resolveTargetNe(action.getName());
            if (neId != null) {
                return neId;
            }
        }

        // Fallback to first NE
        if (!config.getNetworkElements().isEmpty()) {
            return config.getNetworkElements().get(0).getId();
        }

        return null;
    }
}
