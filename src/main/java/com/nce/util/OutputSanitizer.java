package com.nce.util;

import java.util.regex.Pattern;

/**
 * Strips ANSI escape codes and other terminal control sequences from output.
 */
public class OutputSanitizer {

    // Matches ANSI escape sequences: ESC[ ... final_byte
    private static final Pattern ANSI_ESCAPE = Pattern.compile("\\x1B\\[[0-9;]*[a-zA-Z]");
    // Matches other escape sequences (OSC, etc.)
    private static final Pattern OTHER_ESCAPE = Pattern.compile("\\x1B][^\\x07]*\\x07");
    // Matches carriage return without newline (overwrite behavior)
    private static final Pattern LONE_CR = Pattern.compile("\\r(?!\\n)");

    /**
     * Remove ANSI escape codes from the given text.
     */
    public static String sanitize(String text) {
        if (text == null) {
            return null;
        }
        String result = ANSI_ESCAPE.matcher(text).replaceAll("");
        result = OTHER_ESCAPE.matcher(result).replaceAll("");
        result = LONE_CR.matcher(result).replaceAll("");
        return result;
    }
}
