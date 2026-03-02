package com.nce.orchestrator;

import com.nce.config.CommandConfig;
import com.nce.config.ForEachConfig;
import com.nce.model.ActionEntry;
import com.nce.model.Activity;
import com.nce.model.CommandLine;
import com.nce.report.CommandResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Runs all actions within one activity.
 *
 * For each command the executor may return multiple results (forEach expansion).
 * Every result is recorded in the ResultCollector.
 */
public class ActivityRunner {

    private static final Logger log = LoggerFactory.getLogger(ActivityRunner.class);

    private final ExecutionContext context;

    public ActivityRunner(ExecutionContext context) {
        this.context = context;
    }

    /**
     * Execute all actions within an activity.
     *
     * @param activity   the activity to execute
     * @param targetNeId the default target NE for this activity
     */
    public void run(Activity activity, String targetNeId) {
        log.info("Running activity '{}' (type={}, category={}, optional={})",
                activity.getName(), activity.getType(), activity.getCategory(), activity.isOptional());

        for (ActionEntry action : activity.getActions()) {
            log.info("  Running action '{}' ({} commands)", action.getName(), action.getCommands().size());

            context.getResultCollector().beginActivity(activity.getName(), action.getName());

            List<CommandLine> cmds = action.getCommands();
            for (int i = 0; i < cmds.size(); i++) {
                CommandLine cmdLine = cmds.get(i);
                String actionName = action.getName();

                // Check whether this command starts a forEach block (commandCount > 1)
                CommandConfig cmdConfig = context.getConfig().getCommandConfig(actionName, i);
                ForEachConfig forEach = (cmdConfig != null) ? cmdConfig.getForEach() : null;
                int commandCount = (forEach != null) ? forEach.getCommandCount() : 1;

                List<CommandResult> results;
                if (commandCount > 1) {
                    // Block forEach: execute this command and the next (commandCount-1) commands
                    // as a group for each item in the list, then skip those commands.
                    int end = Math.min(i + commandCount, cmds.size());
                    List<CommandLine> block = cmds.subList(i, end);
                    log.info("  [forEachBlock] cmd#{} starts a block of {} commands over '{}'",
                            i, block.size(), forEach.getSourceVar());
                    results = context.getCommandExecutor()
                            .executeExpandedBlock(block, actionName, i, targetNeId, context.isDryRun());
                    i += (end - i - 1); // advance past the block (loop will do i++ too)
                } else {
                    // Normal single command or single-command forEach
                    results = context.getCommandExecutor()
                            .executeExpanded(cmdLine, actionName, i, targetNeId, context.isDryRun());
                }

                for (CommandResult result : results) {
                    context.getResultCollector().addCommandResult(result);

                    if (!result.isExecutionSuccess() && !activity.isOptional()) {
                        log.warn("Command failed in non-optional activity: {} -> {}",
                                result.getCommand(), result.getReasonOfFailure());
                    }
                }
            }

            context.getResultCollector().endActivity();
        }
    }
}
