package com.nce.connection;

import com.jcraft.jsch.*;
import com.nce.config.NetworkElementConfig;
import com.nce.util.OutputSanitizer;
import com.nce.util.PromptDetector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;

/**
 * SSH shell channel connection using JSch.
 * Uses an interactive shell (not exec) to maintain persistent state (e.g., Nokia OAM config mode).
 */
public class SshConnection implements CommandTransport {

    private static final Logger log = LoggerFactory.getLogger(SshConnection.class);
    private static final String DEFAULT_PROMPT_REGEX = "\\S+@\\S+[#>$]\\s*$";

    private final NetworkElementConfig config;
    private final PromptDetector promptDetector;
    private final long connectionTimeoutMs;

    private Session session;
    private ChannelShell channel;
    private OutputStream outputStream;
    private InputStream inputStream;

    public SshConnection(NetworkElementConfig config, long connectionTimeoutMs) {
        this.config = config;
        this.connectionTimeoutMs = connectionTimeoutMs;
        String promptRegex = config.getShellPromptRegex() != null
                ? config.getShellPromptRegex()
                : DEFAULT_PROMPT_REGEX;
        this.promptDetector = new PromptDetector(promptRegex);
    }

    @Override
    public void connect() throws IOException {
        try {
            JSch jsch = new JSch();

            // Key-based auth
            if (config.getKeyFile() != null && !config.getKeyFile().isEmpty()) {
                jsch.addIdentity(config.getKeyFile());
            }

            session = jsch.getSession(config.getUsername(), config.getHost(), config.getPort());

            // Password auth
            if (config.getPassword() != null) {
                session.setPassword(config.getPassword());
            }

            // Disable strict host key checking for lab environments
            session.setConfig("StrictHostKeyChecking", "no");
            session.setConfig("PreferredAuthentications", "publickey,keyboard-interactive,password");
            session.setServerAliveInterval(30000);
            session.setServerAliveCountMax(3);

            log.info("Connecting to {}@{}:{} ({})",
                    config.getUsername(), config.getHost(), config.getPort(), config.getId());
            session.connect((int) connectionTimeoutMs);

            // Open shell channel
            channel = (ChannelShell) session.openChannel("shell");
            channel.setPtyType("xterm");
            inputStream = channel.getInputStream();
            outputStream = channel.getOutputStream();
            channel.connect((int) connectionTimeoutMs);

            // Wait for initial prompt
            String initialOutput = readUntilPrompt(connectionTimeoutMs);
            log.debug("Initial shell output for '{}': {}", config.getId(),
                    initialOutput.length() > 200 ? initialOutput.substring(0, 200) + "..." : initialOutput);

            // Execute initial commands if configured
            if (config.getInitialCommands() != null && !config.getInitialCommands().isEmpty()) {
                String[] initCmds = config.getInitialCommands().split(";");
                for (String cmd : initCmds) {
                    String trimmed = cmd.trim();
                    if (!trimmed.isEmpty()) {
                        execute(trimmed, connectionTimeoutMs);
                    }
                }
            }

            log.info("Connected to '{}' successfully", config.getId());
        } catch (JSchException e) {
            throw new IOException("SSH connection failed for '" + config.getId() + "': " + e.getMessage(), e);
        }
    }

    @Override
    public String execute(String command, long timeoutMs) throws IOException {
        if (!isConnected()) {
            throw new IOException("Not connected to '" + config.getId() + "'");
        }

        log.debug("[{}] Executing: {}", config.getId(), command);

        // Send command
        outputStream.write((command + "\n").getBytes(StandardCharsets.UTF_8));
        outputStream.flush();

        // Read output until prompt is detected
        String output = readUntilPrompt(timeoutMs);

        // Remove the echo of the command itself from the beginning
        output = stripCommandEcho(output, command);

        log.debug("[{}] Output ({} chars): {}", config.getId(), output.length(),
                output.length() > 500 ? output.substring(0, 500) + "..." : output);

        return output;
    }

    @Override
    public boolean isConnected() {
        return session != null && session.isConnected() && channel != null && channel.isConnected();
    }

    @Override
    public void disconnect() {
        try {
            if (channel != null && channel.isConnected()) {
                channel.disconnect();
            }
            if (session != null && session.isConnected()) {
                session.disconnect();
            }
            log.info("Disconnected from '{}'", config.getId());
        } catch (Exception e) {
            log.warn("Error disconnecting from '{}': {}", config.getId(), e.getMessage());
        }
    }

    @Override
    public String getId() {
        return config.getId();
    }

    /**
     * Read from the input stream until the prompt is detected or timeout.
     */
    private String readUntilPrompt(long timeoutMs) throws IOException {
        StringBuilder buffer = new StringBuilder();
        long deadline = System.currentTimeMillis() + timeoutMs;
        byte[] readBuffer = new byte[4096];

        while (System.currentTimeMillis() < deadline) {
            if (inputStream.available() > 0) {
                int bytesRead = inputStream.read(readBuffer);
                if (bytesRead > 0) {
                    String chunk = new String(readBuffer, 0, bytesRead, StandardCharsets.UTF_8);
                    buffer.append(chunk);

                    // Check for prompt
                    String sanitized = OutputSanitizer.sanitize(buffer.toString());
                    if (promptDetector.isPromptDetected(sanitized)) {
                        return buffer.toString();
                    }
                }
            } else {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted while reading from '" + config.getId() + "'");
                }
            }
        }

        // Timeout reached - return what we have
        log.warn("[{}] Command timed out after {}ms. Buffer size: {} chars",
                config.getId(), timeoutMs, buffer.length());
        throw new IOException("Command timed out after " + timeoutMs + "ms on '" + config.getId() + "'");
    }

    /**
     * Strip the echoed command from the beginning of the output.
     */
    private String stripCommandEcho(String output, String command) {
        if (output == null) return output;
        String sanitized = OutputSanitizer.sanitize(output);
        // The first line is typically the echoed command
        int firstNewline = sanitized.indexOf('\n');
        if (firstNewline >= 0) {
            String firstLine = sanitized.substring(0, firstNewline).trim();
            if (firstLine.contains(command.trim()) || command.trim().contains(firstLine)) {
                return sanitized.substring(firstNewline + 1);
            }
        }
        return sanitized;
    }
}
