package com.nce.report;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Serializes a PhaseReport to JSON.
 *
 * Output is a flat JSON object:
 * {
 *   "command text": { "command": "...", "description": "...", "success": true, ... },
 *   ...
 * }
 */
public class ReportWriter {

    private static final Logger log = LoggerFactory.getLogger(ReportWriter.class);

    private final Gson gson;

    public ReportWriter() {
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .serializeNulls()
                .disableHtmlEscaping()
                .create();
    }

    /**
     * Write the flat report to a JSON file.
     */
    public void write(PhaseReport report, String outputPath) throws IOException {
        String json = toJson(report);
        Path path = Paths.get(outputPath);

        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        Files.write(path, json.getBytes(StandardCharsets.UTF_8));
        log.info("Report written to '{}' ({} chars, {} commands)",
                outputPath, json.length(), report.getCommandResults().size());
    }

    /**
     * Serialize the report to a JSON string.
     * Only the flat command map is serialized — no phase/activity wrappers.
     */
    public String toJson(PhaseReport report) {
        return gson.toJson(report.getCommandResults());
    }
}
