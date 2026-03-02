package com.nce.executor;

import com.nce.connection.CommandTransport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * NE-type-specific SSH behavior for different network element types.
 * Wraps a CommandTransport to add NE-specific handling.
 */
public class SshExecutor {

    private static final Logger log = LoggerFactory.getLogger(SshExecutor.class);

    private final CommandTransport transport;
    private final String neType;

    public SshExecutor(CommandTransport transport, String neType) {
        this.transport = transport;
        this.neType = neType;
    }

    /**
     * Execute a command with NE-type-specific handling.
     */
    public String execute(String command, long timeoutMs) throws IOException {
        if ("nokia-oam".equals(neType)) {
            return executeNokiaOam(command, timeoutMs);
        } else if ("openshift".equals(neType)) {
            return executeOpenshift(command, timeoutMs);
        }
        return transport.execute(command, timeoutMs);
    }

    private String executeNokiaOam(String command, long timeoutMs) throws IOException {
        // Nokia OAM may need special handling for config mode, commit, etc.
        // For now, pass through to the shell channel
        return transport.execute(command, timeoutMs);
    }

    private String executeOpenshift(String command, long timeoutMs) throws IOException {
        // OpenShift commands (oc, crictl) pass through directly
        return transport.execute(command, timeoutMs);
    }
}
