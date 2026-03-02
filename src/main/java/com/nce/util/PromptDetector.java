package com.nce.util;

import java.util.regex.Pattern;

/**
 * Detects shell prompt patterns in terminal output to determine when a command has completed.
 */
public class PromptDetector {

    private final Pattern promptPattern;

    public PromptDetector(String regex) {
        this.promptPattern = Pattern.compile(regex, Pattern.MULTILINE);
    }

    /**
     * Check if the output buffer ends with a shell prompt, indicating the command has completed.
     */
    public boolean isPromptDetected(String output) {
        if (output == null || output.isEmpty()) {
            return false;
        }
        // Check the last few lines for a prompt match
        String sanitized = OutputSanitizer.sanitize(output);
        String[] lines = sanitized.split("\\n");
        if (lines.length == 0) {
            return false;
        }
        // Check last non-empty line
        for (int i = lines.length - 1; i >= Math.max(0, lines.length - 3); i--) {
            String line = lines[i].trim();
            if (!line.isEmpty() && promptPattern.matcher(line).find()) {
                return true;
            }
        }
        return false;
    }

    public Pattern getPromptPattern() {
        return promptPattern;
    }
}
