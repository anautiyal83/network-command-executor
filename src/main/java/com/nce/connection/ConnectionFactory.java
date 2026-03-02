package com.nce.connection;

import com.nce.config.NetworkElementConfig;
import com.nce.config.TimeoutConfig;

/**
 * Creates appropriate CommandTransport instances based on network element configuration.
 */
public class ConnectionFactory {

    private final TimeoutConfig timeoutConfig;

    public ConnectionFactory(TimeoutConfig timeoutConfig) {
        this.timeoutConfig = timeoutConfig;
    }

    /**
     * Create a CommandTransport for the given network element.
     */
    public CommandTransport create(NetworkElementConfig neConfig) {
        if (neConfig.isRest()) {
            return new RestConnection(neConfig, timeoutConfig.getConnectionTimeoutMs());
        }
        return new SshConnection(neConfig, timeoutConfig.getConnectionTimeoutMs());
    }
}
