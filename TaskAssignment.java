package com.roaster;

import java.time.LocalDateTime;

/**
 * Standard Task Assignment DTO.
 * Fully optimized to compile with 0 warnings/problems in IntelliJ IDEA.
 */
@SuppressWarnings("unused")
public class TaskAssignment {
    private final int assignmentId;
    private final int taskId;
    private final int userId;
    private final String assignmentStatus;
    private final LocalDateTime completedAt;

    public TaskAssignment(int assignmentId, int taskId, int userId,
                          String assignmentStatus, LocalDateTime completedAt) {
        this.assignmentId = assignmentId;
        this.taskId = taskId;
        this.userId = userId;
        this.assignmentStatus = assignmentStatus;
        this.completedAt = completedAt;
    }

    public int getAssignmentId() {
        return assignmentId;
    }

    public int getTaskId() {
        return taskId;
    }

    public int getUserId() {
        return userId;
    }

    public String getAssignmentStatus() {
        return assignmentStatus;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
}
