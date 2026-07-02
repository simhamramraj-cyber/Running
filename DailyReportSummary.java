package com.roaster;

import java.time.LocalDate;

public class DailyReportSummary {

    private final int reportId;

    private final LocalDate reportDate;

    private final int totalTasks;

    private final int completedTasks;

    private final int incompleteTasks;

    private final int overdueTasks;

    private final String generatedBy;

    public DailyReportSummary(

            int reportId,

            LocalDate reportDate,

            int totalTasks,

            int completedTasks,

            int incompleteTasks,

            int overdueTasks,

            String generatedBy

    ) {

        this.reportId = reportId;
        this.reportDate = reportDate;
        this.totalTasks = totalTasks;
        this.completedTasks = completedTasks;
        this.incompleteTasks = incompleteTasks;
        this.overdueTasks = overdueTasks;
        this.generatedBy = generatedBy;

    }

    public int getReportId() {
        return reportId;
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public int getTotalTasks() {
        return totalTasks;
    }

    public int getCompletedTasks() {
        return completedTasks;
    }

    public int getIncompleteTasks() {
        return incompleteTasks;
    }

    public int getOverdueTasks() {
        return overdueTasks;
    }

    public String getGeneratedBy() {
        return generatedBy;
    }

}