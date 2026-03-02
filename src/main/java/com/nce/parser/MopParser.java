package com.nce.parser;

import com.nce.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses a pre-resolved MOP text file into a MopDocument.
 * Variables and block iterations are already resolved; $BlockN markers are skipped.
 */
public class MopParser {

    private static final Logger log = LoggerFactory.getLogger(MopParser.class);

    private static final Pattern ACTIVITY_HEADER = Pattern.compile("^##ACTIVITY_(\\S+)");
    private static final Pattern TYPE_LINE = Pattern.compile("^\\$(CREATE_MODIFY_ROLLBACK|CREATE_ROLLBACK|MODIFY_ROLLBACK|CREATE|MODIFY)\\s*$");
    private static final Pattern ACTION_NAME = Pattern.compile("^ACTIVITY_EXECUTION_(?:ACTION|ROLLBACK)_(\\d+)=(.+)$");
    private static final Pattern METHOD_LINE = Pattern.compile("^ACTIVITY_EXECUTION_METHOD_(\\d+)=(\\S+)$");
    private static final Pattern PAYLOAD_START = Pattern.compile("^ACTIVITY_EXECUTION_PAYLOAD_(\\d+)=\\{\\s*$");
    private static final Pattern OPTIONAL_LINE = Pattern.compile("^##\\s*OPTIONAL\\s*$");

    private final PayloadParser payloadParser = new PayloadParser();

    /**
     * Parse a MOP file into a MopDocument.
     */
    public MopDocument parse(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        List<String> lines = new ArrayList<>();
        try (BufferedReader br = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = br.readLine()) != null) {
                lines.add(line);
            }
        }
        return parseLines(lines, filePath);
    }

    /**
     * Parse MOP content from a list of lines.
     */
    public MopDocument parseLines(List<String> lines, String sourceFile) {
        MopDocument doc = new MopDocument(sourceFile);
        Activity currentActivity = null;
        String pendingActionName = null;
        boolean pendingIsRollback = false;
        ExecutionMethod pendingMethod = ExecutionMethod.CLI;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String trimmed = line.trim();
            int lineNum = i + 1;

            // Activity header
            Matcher activityMatcher = ACTIVITY_HEADER.matcher(trimmed);
            if (activityMatcher.find()) {
                currentActivity = new Activity(activityMatcher.group(1));
                doc.addActivity(currentActivity);
                log.debug("Line {}: Found activity '{}'", lineNum, currentActivity.getName());
                continue;
            }

            if (currentActivity == null) {
                continue;
            }

            // Activity type ($CREATE, $MODIFY, etc.)
            Matcher typeMatcher = TYPE_LINE.matcher(trimmed);
            if (typeMatcher.find()) {
                ActivityType type = ActivityType.fromString(typeMatcher.group(1));
                currentActivity.setType(type);
                log.debug("Line {}: Activity type = {}", lineNum, type);
                continue;
            }

            // Optional marker
            if (OPTIONAL_LINE.matcher(trimmed).matches()) {
                currentActivity.setOptional(true);
                log.debug("Line {}: Activity marked as OPTIONAL", lineNum);
                continue;
            }

            // Action or Rollback name
            Matcher actionMatcher = ACTION_NAME.matcher(trimmed);
            if (actionMatcher.find()) {
                pendingActionName = actionMatcher.group(2).trim();
                pendingIsRollback = trimmed.contains("ROLLBACK_");
                log.debug("Line {}: Action name = '{}', rollback={}", lineNum, pendingActionName, pendingIsRollback);
                continue;
            }

            // Execution method
            Matcher methodMatcher = METHOD_LINE.matcher(trimmed);
            if (methodMatcher.find()) {
                pendingMethod = ExecutionMethod.fromString(methodMatcher.group(2));
                log.debug("Line {}: Method = {}", lineNum, pendingMethod);
                continue;
            }

            // Payload start
            Matcher payloadMatcher = PAYLOAD_START.matcher(trimmed);
            if (payloadMatcher.find()) {
                if (pendingActionName == null) {
                    log.warn("Line {}: Payload found but no action name set", lineNum);
                    pendingActionName = "UNKNOWN_ACTION";
                }

                // Collect payload lines until closing }
                List<String> payloadLines = new ArrayList<>();
                int payloadStartLine = lineNum + 1;
                i++;
                while (i < lines.size()) {
                    String pLine = lines.get(i);
                    if (pLine.trim().equals("}")) {
                        break;
                    }
                    payloadLines.add(pLine);
                    i++;
                }

                // Parse payload into commands
                List<CommandLine> commands = payloadParser.parse(payloadLines, payloadStartLine);

                ActionEntry action = new ActionEntry(pendingActionName, pendingMethod, pendingIsRollback);
                for (CommandLine cmd : commands) {
                    action.addCommand(cmd);
                }
                currentActivity.addAction(action);

                log.debug("Line {}: Parsed action '{}' with {} commands",
                        lineNum, pendingActionName, commands.size());

                // Reset pending state
                pendingActionName = null;
                pendingIsRollback = false;
                pendingMethod = ExecutionMethod.CLI;
            }
        }

        log.info("Parsed MOP '{}': {} activities", sourceFile, doc.getActivities().size());
        return doc;
    }
}
