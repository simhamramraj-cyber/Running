package com.roaster;

import java.util.List;

public class EmployeeDashboard {

    private final long totalTasks;
    private final long completedTasks;
    private final long pendingTasks;
    private final long overdueTasks;
    private final long upcomingThisWeek;

    private final List<Task> todayTasks;
    private final List<Task> recentTasks;

    private final Task currentTask;
    private final Task nextTask;
    private final List<Task> upcomingTasks;

    private final int completionPercentage;

    public EmployeeDashboard(
            long totalTasks,
            long completedTasks,
            long pendingTasks,
            long overdueTasks,
            long upcomingThisWeek,
            List<Task> todayTasks,
            List<Task> recentTasks,
            Task currentTask,
            Task nextTask,
            List<Task> upcomingTasks,
            int completionPercentage
    ) {

        this.totalTasks = totalTasks;
        this.completedTasks = completedTasks;
        this.pendingTasks = pendingTasks;
        this.overdueTasks = overdueTasks;
        this.upcomingThisWeek = upcomingThisWeek;

        this.todayTasks = todayTasks;
        this.recentTasks = recentTasks;

        this.currentTask = currentTask;
        this.nextTask = nextTask;
        this.upcomingTasks = upcomingTasks;

        this.completionPercentage = completionPercentage;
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

    public long getUpcomingThisWeek() {
        return upcomingThisWeek;
    }

    public List<Task> getTodayTasks() {
        return todayTasks;
    }

    public List<Task> getRecentTasks() {
        return recentTasks;
    }

    public Task getCurrentTask() {
        return currentTask;
    }

    public Task getNextTask() {
        return nextTask;
    }

    public List<Task> getUpcomingTasks() {
        return upcomingTasks;
    }

    public int getCompletionPercentage() {
        return completionPercentage;
    }
}