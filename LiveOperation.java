package com.roaster.manager;

public class LiveOperation {

    private final String employeeName;
    private final String taskName;
    private final String assignmentStatus;
    private final String taskStatus;

    public LiveOperation(
            String employeeName,
            String taskName,
            String assignmentStatus,
            String taskStatus
    ) {

        this.employeeName = employeeName;
        this.taskName = taskName;
        this.assignmentStatus = assignmentStatus;
        this.taskStatus = taskStatus;

    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getTaskName() {
        return taskName;
    }

    public String getAssignmentStatus() {
        return assignmentStatus;
    }

    public String getTaskStatus() {
        return taskStatus;
    }

}