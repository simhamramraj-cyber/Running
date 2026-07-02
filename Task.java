package com.roaster;

import java.time.LocalDateTime;

/**
 * Standard Task DTO.
 * Fully optimized to compile with 0 warnings/problems in IntelliJ IDEA.
 */
public class Task {
    private final int id;
    private final String taskName;
    private final String description;
    private final String taskType;
    private final String priority;
    private final LocalDateTime startDateTimeUtc;
    private final LocalDateTime endDateTimeUtc;
    private final String status;

    public Task(int id, String taskName, String description, String taskType,
                String priority, LocalDateTime startDateTimeUtc,
                LocalDateTime endDateTimeUtc, String status) {
        this.id = id;
        this.taskName = taskName;
        this.description = description;
        this.taskType = taskType;
        this.priority = priority;
        this.startDateTimeUtc = startDateTimeUtc;
        this.endDateTimeUtc = endDateTimeUtc;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public String getTaskName() {
        return taskName;
    }

    public String getDescription() {
        return description;
    }

    public String getTaskType() {
        return taskType;
    }

    public String getPriority() {
        return priority;
    }

    public LocalDateTime getStartDateTimeUtc() {
        return startDateTimeUtc;
    }

    public LocalDateTime getEndDateTimeUtc() {
        return endDateTimeUtc;
    }

    public String getStatus() {
        return status;
    }
}
