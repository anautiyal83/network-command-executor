package com.nce.model;

import java.util.ArrayList;
import java.util.List;

public class MopDocument {
    private final String sourceFile;
    private final List<Activity> activities;

    public MopDocument(String sourceFile) {
        this.sourceFile = sourceFile;
        this.activities = new ArrayList<>();
    }

    public String getSourceFile() {
        return sourceFile;
    }

    public List<Activity> getActivities() {
        return activities;
    }

    public void addActivity(Activity activity) {
        activities.add(activity);
    }

    public List<Activity> getActivitiesByCategory(ActivityCategory category) {
        List<Activity> result = new ArrayList<>();
        for (Activity a : activities) {
            if (a.getCategory() == category) {
                result.add(a);
            }
        }
        return result;
    }

    public Activity findActivityByActionName(String actionName) {
        for (Activity a : activities) {
            for (ActionEntry action : a.getActions()) {
                if (action.getName().equals(actionName)) {
                    return a;
                }
            }
        }
        return null;
    }

    public List<Activity> getActivitiesByType(ActivityType type) {
        List<Activity> result = new ArrayList<>();
        for (Activity a : activities) {
            if (a.getType() == type) {
                result.add(a);
            }
        }
        return result;
    }

    @Override
    public String toString() {
        return "MopDocument{source='" + sourceFile + "', activities=" + activities.size() + "}";
    }
}
