package com.roaster;

/**
 * Standard data model representing a calendar scheduled task.
 * Fully optimized to compile with 0 warnings/problems in IntelliJ IDEA.
 */
public class CalendarTask {
    private final int taskId;
    private final String taskName;
    private final String priority;
    private final String status;
    private final String startTimeDisplay;
    private final String endTimeDisplay;
    private final String startTimeIso;
    private final String endTimeIso;

    public CalendarTask(int taskId, String taskName, String priority, String status,
                        String startTimeDisplay, String endTimeDisplay,
                        String startTimeIso, String endTimeIso) {
        this.taskId = taskId;
        this.taskName = taskName;
        this.priority = priority;
        this.status = status;
        this.startTimeDisplay = startTimeDisplay;
        this.endTimeDisplay = endTimeDisplay;
        this.startTimeIso = startTimeIso;
        this.endTimeIso = endTimeIso;
    }

    public int getTaskId() {
        return taskId;
    }

    public String getTaskName() {
        return taskName;
    }

    public String getPriority() {
        return priority;
    }

    public String getStatus() {
        return status;
    }

    public String getStartTimeDisplay() {
        return startTimeDisplay;
    }

    public String getEndTimeDisplay() {
        return endTimeDisplay;
    }

    public String getStartTimeIso() {
        return startTimeIso;
    }

    public String getEndTimeIso() {
        return endTimeIso;
    }
}