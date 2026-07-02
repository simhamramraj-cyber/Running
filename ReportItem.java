package com.roaster;

public class ReportItem {
    private final int taskId;
    private final String taskName;
    private final String employeeName;
    private final String employeeEmail;
    private final String assignmentStatus;
    private final String taskStatus;

    public ReportItem(int taskId, String taskName, String employeeName,
                      String employeeEmail, String assignmentStatus, String taskStatus) {
        this.taskId = taskId;
        this.taskName = taskName;
        this.employeeName = employeeName;
        this.employeeEmail = employeeEmail;
        this.assignmentStatus = assignmentStatus;
        this.taskStatus = taskStatus;
    }

    public int getTaskId() {
        return taskId;
    }

    public String getTaskName() {
        return taskName;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getEmployeeEmail() {
        return employeeEmail;
    }

    public String getAssignmentStatus() {
        return assignmentStatus;
    }

    public String getTaskStatus() {
        return taskStatus;
    }
}