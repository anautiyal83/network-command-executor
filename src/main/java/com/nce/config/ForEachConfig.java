package com.nce.config;

/**
 * Configuration for dynamic command expansion (forEach).
 *
 * A command tagged with forEach is a template that gets expanded into N
 * commands at runtime — one per item in the named extracted list.
 *
 * The itemVar name is substituted into the MOP command using ${itemVar} syntax.
 *
 * --- Single-command forEach (commandCount = 1, the default) ---
 *
 * YAML example:
 *   commands:
 *     "AUSF_UDM_NRF_HEALTH_PRECHECK":
 *       - index: 3
 *         description: "Get worker node IPs"
 *         extract:
 *           WORKER_IPS:
 *             pattern: "(\\d+\\.\\d+\\.\\d+\\.\\d+)"
 *             mode: all
 *
 *       - index: 4
 *         description: "Ping each worker node"
 *         forEach:
 *           sourceVar: "WORKER_IPS"    # list extracted above
 *           itemVar:   "WORKER_IP"     # placeholder used in MOP command
 *         validation:
 *           enabled: true
 *           type: contains
 *           expression: "0% packet loss"
 *           criteria: "Worker should be reachable"
 *
 * Corresponding MOP command line:
 *   ping -c 3 ${WORKER_IP}
 *
 * At runtime this becomes:
 *   ping -c 3 10.0.0.1
 *   ping -c 3 10.0.0.2
 *   ping -c 3 10.0.0.3
 *   ... (one per item in WORKER_IPS)
 *
 * --- Block forEach (commandCount > 1) ---
 *
 * When commandCount > 1, this command and the next (commandCount-1) consecutive
 * commands form a block that is executed together for each item. Only the first
 * command in the block carries the forEach config; the rest have normal configs.
 *
 * YAML example (login + chroot + config change for each worker node):
 *
 *   - index: 6
 *     description: "Debug into worker node ${WORKER}"
 *     forEach:
 *       sourceVar: "WORKER_NODES"
 *       itemVar:   "WORKER"
 *       commandCount: 3            # commands 6, 7, 8 all run per worker
 *     validation: ...
 *
 *   - index: 7
 *     description: "Chroot into host filesystem"
 *     validation: ...
 *
 *   - index: 8
 *     description: "Check IP route on worker"
 *     validation: ...
 *
 * At runtime, for WORKER_NODES = [wrk01, wrk02]:
 *   cmd6 for wrk01  →  cmd7 for wrk01  →  cmd8 for wrk01
 *   cmd6 for wrk02  →  cmd7 for wrk02  →  cmd8 for wrk02
 */
public class ForEachConfig {

    /** Name of the List<String> variable previously extracted with mode=all. */
    private String sourceVar;

    /** Variable name substituted into the command template as ${itemVar}. */
    private String itemVar;

    /**
     * Number of consecutive commands (starting from this one) that form a block
     * executed together for each item. Default is 1 (only this command repeats).
     * Use commandCount > 1 when multiple sequential commands all need to run per item.
     */
    private int commandCount = 1;

    public ForEachConfig() {}

    public String getSourceVar() {
        return sourceVar;
    }

    public void setSourceVar(String sourceVar) {
        this.sourceVar = sourceVar;
    }

    public String getItemVar() {
        return itemVar;
    }

    public void setItemVar(String itemVar) {
        this.itemVar = itemVar;
    }

    public int getCommandCount() {
        return commandCount;
    }

    public void setCommandCount(int commandCount) {
        this.commandCount = commandCount;
    }
}
