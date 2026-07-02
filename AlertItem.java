package com.roaster.manager;

/**
 * Represents a single operational alert
 * displayed in the Manager Operations Center.
 */
public class AlertItem {

    public enum Severity {
        INFO,
        WARNING,
        CRITICAL,
        SUCCESS
    }

    private final Severity severity;
    private final String title;
    private final String description;
    private final String action;

    public AlertItem(
            Severity severity,
            String title,
            String description,
            String action
    ) {

        this.severity = severity;
        this.title = title;
        this.description = description;
        this.action = action;

    }

    public Severity getSeverity() {
        return severity;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getAction() {
        return action;
    }

}