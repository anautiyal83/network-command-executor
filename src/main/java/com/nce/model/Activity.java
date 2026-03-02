package com.nce.model;

import java.util.ArrayList;
import java.util.List;

public class Activity {
    private final String name;
    private ActivityType type;
    private ActivityCategory category;
    private boolean optional;
    private final List<ActionEntry> actions;

    public Activity(String name) {
        this.name = name;
        this.category = ActivityCategory.fromActivityName(name);
        this.actions = new ArrayList<>();
        this.optional = false;
    }

    public String getName() {
        return name;
    }

    public ActivityType getType() {
        return type;
    }

    public void setType(ActivityType type) {
        this.type = type;
    }

    public ActivityCategory getCategory() {
        return category;
    }

    public void setCategory(ActivityCategory category) {
        this.category = category;
    }

    public boolean isOptional() {
        return optional;
    }

    public void setOptional(boolean optional) {
        this.optional = optional;
    }

    public List<ActionEntry> getActions() {
        return actions;
    }

    public void addAction(ActionEntry action) {
        actions.add(action);
    }

    @Override
    public String toString() {
        return "Activity{name='" + name + "', type=" + type + ", category=" + category +
               ", optional=" + optional + ", actions=" + actions.size() + "}";
    }
}
