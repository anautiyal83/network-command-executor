package com.nce.executor;

import com.nce.connection.CommandTransport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * REST API call handling.
 * Wraps a REST CommandTransport for API-specific behavior.
 */
public class RestExecutor {

    private static final Logger log = LoggerFactory.getLogger(RestExecutor.class);

    private final CommandTransport transport;

    public RestExecutor(CommandTransport transport) {
        this.transport = transport;
    }

    /**
     * Execute a REST API call.
     * Command format: "METHOD PATH [BODY]"
     */
    public String execute(String command, long timeoutMs) throws IOException {
        return transport.execute(command, timeoutMs);
    }
}
