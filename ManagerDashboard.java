package com.roaster.manager;

import com.roaster.ReportItem;

import java.util.List;

/**
 * Root view model for the Manager Operations Center.
 * Aggregates all dashboard sections.
 */
public class ManagerDashboard {

    private final TaskMetrics taskMetrics;
    private final WorkforceMetrics workforceMetrics;
    private final OperationsHealth operationsHealth;
    private final List<LiveOperation> liveOperations;
    private final List<TimelineEvent> timeline;
    private final List<AlertItem> alerts;
    private final List<ReportItem> incompleteTasks;



    public ManagerDashboard(
            TaskMetrics taskMetrics,
            WorkforceMetrics workforceMetrics,
            OperationsHealth operationsHealth,
            List<LiveOperation> liveOperations,
            List<TimelineEvent> timeline,
            List<AlertItem> alerts,
            List<ReportItem> incompleteTasks
    ) {

        this.taskMetrics = taskMetrics;
        this.workforceMetrics = workforceMetrics;
        this.operationsHealth = operationsHealth;
        this.liveOperations = liveOperations;
        this.timeline = timeline;
        this.alerts = alerts;
        this.incompleteTasks = incompleteTasks;

    }

    public TaskMetrics getTaskMetrics() {
        return taskMetrics;
    }

    public WorkforceMetrics getWorkforceMetrics() {
        return workforceMetrics;
    }

    public OperationsHealth getOperationsHealth() {
        return operationsHealth;
    }

    public List<LiveOperation> getLiveOperations() {
        return liveOperations;
    }

    public List<TimelineEvent> getTimeline() {
        return timeline;
    }

    public List<AlertItem> getAlerts() {
        return alerts;
    }

    public List<ReportItem> getIncompleteTasks() {
        return incompleteTasks;
    }

}