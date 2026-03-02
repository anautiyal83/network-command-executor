package com.nce.connection;

import java.io.IOException;

/**
 * Interface for executing commands on a network element.
 * Implementations handle SSH shell sessions, REST API calls, etc.
 */
public interface CommandTransport {

    /**
     * Establish a connection to the network element.
     */
    void connect() throws IOException;

    /**
     * Execute a command and return the raw output.
     *
     * @param command   the command to execute
     * @param timeoutMs timeout in milliseconds
     * @return raw output from the command
     */
    String execute(String command, long timeoutMs) throws IOException;

    /**
     * Check if the connection is still active.
     */
    boolean isConnected();

    /**
     * Disconnect from the network element.
     */
    void disconnect();

    /**
     * Get the identifier of this connection (e.g., NE id).
     */
    String getId();
}
