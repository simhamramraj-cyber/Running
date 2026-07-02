package com.roaster.manager;

/**
 * Represents task-related metrics displayed
 * in the Manager Operations Center.
 */
public class TaskMetrics {

    private final long totalTasks;
    private final long completedTasks;
    private final long inProgressTasks;
    private final long pendingTasks;
    private final long criticalTasks;
    private final long overdueTasks;

    public TaskMetrics(
            long totalTasks,
            long completedTasks,
            long inProgressTasks,
            long pendingTasks,
            long criticalTasks,
            long overdueTasks
    ) {

        this.totalTasks = totalTasks;
        this.completedTasks = completedTasks;
        this.inProgressTasks = inProgressTasks;
        this.pendingTasks = pendingTasks;
        this.criticalTasks = criticalTasks;
        this.overdueTasks = overdueTasks;

    }

    public long getTotalTasks() {
        return totalTasks;
    }

    public long getCompletedTasks() {
        return completedTasks;
    }

    public long getInProgressTasks() {
        return inProgressTasks;
    }

    public long getPendingTasks() {
        return pendingTasks;
    }

    public long getCriticalTasks() {
        return criticalTasks;
    }

    public long getOverdueTasks() {
        return overdueTasks;
    }

}