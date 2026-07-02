package com.roaster.manager;

public class TimelineEvent {

    private final String time;
    private final String taskName;
    private final String employeeName;
    private final String status;

    public TimelineEvent(
            String time,
            String taskName,
            String employeeName,
            String status
    ) {
        this.time = time;
        this.taskName = taskName;
        this.employeeName = employeeName;
        this.status = status;
    }

    public String getTime() {
        return time;
    }

    public String getTaskName() {
        return taskName;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getStatus() {
        return status;
    }

}