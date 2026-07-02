package com.roaster;

public class DashboardMetrics {

    private final long totalTasks;
    private final long completedTasks;
    private final long pendingTasks;
    private final long overdueTasks;
    private final long upcomingTasks;

    public DashboardMetrics(
            long totalTasks,
            long completedTasks,
            long pendingTasks,
            long overdueTasks,
            long upcomingTasks
    ) {

        this.totalTasks = totalTasks;
        this.completedTasks = completedTasks;
        this.pendingTasks = pendingTasks;
        this.overdueTasks = overdueTasks;
        this.upcomingTasks = upcomingTasks;

    }

    public long getTotalTasks() {
        return totalTasks;
    }

    public long getCompletedTasks() {
        return completedTasks;
    }

    public long getPendingTasks() {
        return pendingTasks;
    }

    public long getOverdueTasks() {
        return overdueTasks;
    }

    public long getUpcomingTasks() {
        return upcomingTasks;
    }

}