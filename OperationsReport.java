package com.roaster.manager;

import com.roaster.ReportItem;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Executive Operations Report.
 *
 * This model is the single source of truth
 * for exported Operations Reports.
 */
public class OperationsReport {

    private final TaskMetrics taskMetrics;

    private final WorkforceMetrics workforceMetrics;

    private final OperationsHealth operationsHealth;

    private final List<AlertItem> alerts;

    private final List<LiveOperation> liveOperations;

    private final List<TimelineEvent> timeline;

    private final List<ReportItem> incompleteTasks;

    private final LocalDateTime generatedOn;

    private final String generatedBy;

    public OperationsReport(

            TaskMetrics taskMetrics,

            WorkforceMetrics workforceMetrics,

            OperationsHealth operationsHealth,

            List<AlertItem> alerts,

            List<LiveOperation> liveOperations,

            List<TimelineEvent> timeline,

            List<ReportItem> incompleteTasks,

            LocalDateTime generatedOn,

            String generatedBy

    ) {

        this.taskMetrics = taskMetrics;
        this.workforceMetrics = workforceMetrics;
        this.operationsHealth = operationsHealth;
        this.alerts = alerts;
        this.liveOperations = liveOperations;
        this.timeline = timeline;
        this.incompleteTasks = incompleteTasks;
        this.generatedOn = generatedOn;
        this.generatedBy = generatedBy;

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

    public List<AlertItem> getAlerts() {
        return alerts;
    }

    public List<LiveOperation> getLiveOperations() {
        return liveOperations;
    }

    public List<TimelineEvent> getTimeline() {
        return timeline;
    }

    public List<ReportItem> getIncompleteTasks() {
        return incompleteTasks;
    }

    public LocalDateTime getGeneratedOn() {
        return generatedOn;
    }

    public String getGeneratedBy() {
        return generatedBy;
    }

}