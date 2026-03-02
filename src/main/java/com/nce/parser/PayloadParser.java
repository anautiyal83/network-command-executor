package com.nce.parser;

import com.nce.model.CommandLine;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Extracts executable command lines from a payload block,
 * filtering out $BlockN markers, #BID comments, empty lines, and comment-only lines.
 */
public class PayloadParser {

    private static final Pattern BLOCK_MARKER = Pattern.compile("^\\$Block\\d+");
    private static final Pattern BID_REFERENCE = Pattern.compile("^#BID_");

    /**
     * Parse raw payload lines into executable CommandLine objects.
     *
     * @param rawLines   the lines between { and } (exclusive)
     * @param lineOffset the 1-based line number in the MOP file where the payload starts
     * @return list of executable command lines
     */
    public List<CommandLine> parse(List<String> rawLines, int lineOffset) {
        List<CommandLine> commands = new ArrayList<>();
        for (int i = 0; i < rawLines.size(); i++) {
            String line = rawLines.get(i);
            String trimmed = line.trim();
            int mopLineNumber = lineOffset + i;

            if (shouldSkip(trimmed)) {
                continue;
            }

            // Strip inline #BID_ comments (tab + #BID_...)
            String cleaned = stripInlineComment(line);
            commands.add(new CommandLine(cleaned, mopLineNumber));
        }
        return commands;
    }

    private boolean shouldSkip(String trimmed) {
        if (trimmed.isEmpty()) {
            return true;
        }
        if (BLOCK_MARKER.matcher(trimmed).find()) {
            return true;
        }
        if (trimmed.startsWith("#")) {
            return true;
        }
        return false;
    }

    private String stripInlineComment(String line) {
        // Remove trailing tab + #BID_... comments
        int tabBid = line.indexOf("\t#BID_");
        if (tabBid >= 0) {
            return line.substring(0, tabBid).trim();
        }
        // Also handle space-separated #BID_ at end of line
        int spaceBid = line.indexOf(" #BID_");
        // Only strip if it's clearly a trailing comment (after actual content)
        if (spaceBid > 0) {
            String before = line.substring(0, spaceBid).trim();
            if (!before.isEmpty()) {
                return before;
            }
        }
        return line.trim();
    }
}
