package com.nce;

import com.nce.config.ConfigLoader;
import com.nce.config.NCEConfig;
import com.nce.model.MopDocument;
import com.nce.orchestrator.MopOrchestrator;
import com.nce.parser.MopParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * CLI entry point for the Network Command Executor.
 *
 * Usage:
 *   java -jar nce.jar --mop <mop-file> --config <config.yaml> --action <action> [--output <report.json>] [--dry-run]
 *
 * --action accepts:
 *   PRECHECK / POSTCHECK / ROLLBACK  - runs ALL activities of that category
 *   <specific-action-name>           - runs a single activity by action name
 *
 * --dry-run: prints commands without connecting to NEs
 */
public class NCEMain {

    private static final Logger log = LoggerFactory.getLogger(NCEMain.class);

    public static void main(String[] args) {
        int exitCode = run(args);
        System.exit(exitCode);
    }

    static int run(String[] args) {
        // Parse CLI arguments
        String mopFile = null;
        String nodeType = null;
        String configFile = "src/main/resources/";
        String configFileSuffix = "-config.yaml";
        String action = null;
        String outputFile = null;
        boolean dryRun = false;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--mop":
                    if (i + 1 < args.length) mopFile = args[++i];
                    break;
                case "--node-type":
                    if (i + 1 < args.length) nodeType = args[++i];
                    break;
                case "--action":
                    if (i + 1 < args.length) action = args[++i];
                    break;
                case "--output":
                    if (i + 1 < args.length) outputFile = args[++i];
                    break;
                case "--dry-run":
                    dryRun = true;
                    break;
                case "--help":
                case "-h":
                    printUsage();
                    return 0;
                default:
                    System.err.println("Unknown argument: " + args[i]);
                    printUsage();
                    return 1;
            }
        }

        // Validate required arguments
        if (mopFile == null || nodeType == null || action == null) {
            System.err.println("Error: --mop, --node-type, and --action are required.");
            printUsage();
            return 1;
        }

        try {
            log.info("=== Network Command Executor ===");
            log.info("MOP file:    {}", mopFile);
            log.info("Node Type    {}", nodeType);
            log.info("Action:      {}", action);
            log.info("Output:      {}", outputFile != null ? outputFile : "(stdout)");
            log.info("Dry run:     {}", dryRun);

            // Load configuration
            ConfigLoader configLoader = new ConfigLoader();
            NCEConfig config = configLoader.load(configFile + nodeType + configFileSuffix);

            // Parse MOP file
            MopParser parser = new MopParser();
            MopDocument mopDoc = parser.parse(mopFile);

            // Execute
            MopOrchestrator orchestrator = new MopOrchestrator(config, mopDoc, dryRun);
            boolean success = orchestrator.execute(action, outputFile);

            return success ? 0 : 1;

        } catch (Exception e) {
            log.error("Execution failed: {}", e.getMessage(), e);
            System.err.println("Error: " + e.getMessage());
            return 1;
        }
    }

    private static void printUsage() {
        System.out.println("Usage: java -jar nce.jar --mop <mop-file> --node-type <udm> --action <action> [--output <report.json>] [--dry-run]");
        System.out.println();
        System.out.println("Arguments:");
        System.out.println("  --mop <file>       Path to the MOP text file (required)");
        System.out.println("  --node-type <file>    Path to the YAML config file (required)");
        System.out.println("  --action <action>  Action to execute (required):");
        System.out.println("                       PRECHECK  - run all precheck activities");
        System.out.println("                       POSTCHECK - run all postcheck activities");
        System.out.println("                       ROLLBACK  - run all rollback activities");
        System.out.println("                       <name>    - run a specific activity by action name");
        System.out.println("  --output <file>    JSON report output file (default: stdout)");
        System.out.println("  --dry-run          Print commands without executing");
        System.out.println("  --help, -h         Show this help message");
    }
}
