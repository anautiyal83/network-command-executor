package com.nce.config;

public class NetworkElementConfig {
    private String id;
    private String host;
    private int port = 22;
    private String protocol = "ssh";     // ssh | rest
    private String username;
    private String password;
    private String keyFile;
    private String neType;               // nokia-oam | openshift | linux-node
    private String shellPromptRegex;
    private String initialCommands;

    public NetworkElementConfig() {}

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getProtocol() {
        return protocol;
    }

    public void setProtocol(String protocol) {
        this.protocol = protocol;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getKeyFile() {
        return keyFile;
    }

    public void setKeyFile(String keyFile) {
        this.keyFile = keyFile;
    }

    public String getNeType() {
        return neType;
    }

    public void setNeType(String neType) {
        this.neType = neType;
    }

    public String getShellPromptRegex() {
        return shellPromptRegex;
    }

    public void setShellPromptRegex(String shellPromptRegex) {
        this.shellPromptRegex = shellPromptRegex;
    }

    public String getInitialCommands() {
        return initialCommands;
    }

    public void setInitialCommands(String initialCommands) {
        this.initialCommands = initialCommands;
    }

    public boolean isSsh() {
        return "ssh".equalsIgnoreCase(protocol);
    }

    public boolean isRest() {
        return "rest".equalsIgnoreCase(protocol);
    }
}
