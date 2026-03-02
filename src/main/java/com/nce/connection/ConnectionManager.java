package com.nce.connection;

import com.nce.config.NCEConfig;
import com.nce.config.NetworkElementConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Manages lifecycle of all connections to network elements.
 */
public class ConnectionManager {

    private static final Logger log = LoggerFactory.getLogger(ConnectionManager.class);

    private final NCEConfig config;
    private final ConnectionFactory factory;
    private final Map<String, CommandTransport> connections = new LinkedHashMap<>();

    public ConnectionManager(NCEConfig config, ConnectionFactory factory) {
        this.config = config;
        this.factory = factory;
    }

    /**
     * Connect to the specified network elements.
     *
     * @param neIds set of NE IDs to connect to
     */
    public void connectAll(Set<String> neIds) throws IOException {
        for (String neId : neIds) {
            connect(neId);
        }
    }

    /**
     * Connect to a single network element by ID.
     */
    public void connect(String neId) throws IOException {
        if (connections.containsKey(neId) && connections.get(neId).isConnected()) {
            log.debug("Already connected to '{}'", neId);
            return;
        }

        NetworkElementConfig neConfig = config.findNetworkElement(neId);
        if (neConfig == null) {
            throw new IOException("Network element not found in config: " + neId);
        }

        CommandTransport transport = factory.create(neConfig);
        transport.connect();
        connections.put(neId, transport);
    }

    /**
     * Get an active connection for a network element.
     */
    public CommandTransport getConnection(String neId) {
        CommandTransport transport = connections.get(neId);
        if (transport == null || !transport.isConnected()) {
            return null;
        }
        return transport;
    }

    /**
     * Disconnect all connections.
     */
    public void disconnectAll() {
        for (Map.Entry<String, CommandTransport> entry : connections.entrySet()) {
            try {
                entry.getValue().disconnect();
            } catch (Exception e) {
                log.warn("Error disconnecting '{}': {}", entry.getKey(), e.getMessage());
            }
        }
        connections.clear();
    }

    /**
     * Reconnect to a network element.
     */
    public void reconnect(String neId) throws IOException {
        CommandTransport existing = connections.remove(neId);
        if (existing != null) {
            try {
                existing.disconnect();
            } catch (Exception e) {
                log.debug("Ignoring error during reconnect disconnect: {}", e.getMessage());
            }
        }
        connect(neId);
    }
}
