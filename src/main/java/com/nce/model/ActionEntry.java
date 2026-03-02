package com.nce.model;

import java.util.ArrayList;
import java.util.List;

public class ActionEntry {
    private final String name;
    private final ExecutionMethod method;
    private final List<CommandLine> commands;
    private final boolean isRollbackAction;

    public ActionEntry(String name, ExecutionMethod method, boolean isRollbackAction) {
        this.name = name;
        this.method = method;
        this.commands = new ArrayList<>();
        this.isRollbackAction = isRollbackAction;
    }

    public String getName() {
        return name;
    }

    public ExecutionMethod getMethod() {
        return method;
    }

    public List<CommandLine> getCommands() {
        return commands;
    }

    public void addCommand(CommandLine cmd) {
        commands.add(cmd);
    }

    public boolean isRollbackAction() {
        return isRollbackAction;
    }

    @Override
    public String toString() {
        return "ActionEntry{name='" + name + "', method=" + method +
               ", commands=" + commands.size() + ", rollback=" + isRollbackAction + "}";
    }
}
