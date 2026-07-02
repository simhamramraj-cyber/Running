package com.roaster.manager;


import com.roaster.OperationsDAO;
import com.roaster.ReportDAO;
import com.roaster.ReportItem;
import com.roaster.RosterAvailability;
import com.roaster.RosterDAO;
import com.roaster.Task;
import com.roaster.TaskDAO;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

public class ManagerDashboardService {

    private final TaskDAO taskDAO = new TaskDAO();
    private final RosterDAO rosterDAO = new RosterDAO();
    private final ReportDAO reportDAO = new ReportDAO();
    private final OperationsDAO operationsDAO = new OperationsDAO();


    public ManagerDashboard getDashboard() {

        TaskMetrics taskMetrics = buildTaskMetrics();

        WorkforceMetrics workforceMetrics = buildWorkforceMetrics();

        List<LiveOperation> liveOperations = operationsDAO.getLiveOperations();

        List<ReportItem> incompleteTasks = reportDAO.getIncompleteTasksForToday();

        List<AlertItem> alerts = buildAlerts(taskMetrics, incompleteTasks);

        OperationsHealth operationsHealth = buildOperationsHealth(taskMetrics, workforceMetrics);

        List<TimelineEvent> timeline = operationsDAO.getTodayTimeline();

        return new ManagerDashboard(taskMetrics, workforceMetrics, operationsHealth, liveOperations, timeline, alerts, incompleteTasks);

    }

    /**
     * Builds task statistics.
     */
    private TaskMetrics buildTaskMetrics() {

        List<Task> tasks = taskDAO.getAllTasks();

        long total = 0;
        long completed = 0;
        long pending = 0;
        long inProgress = 0;
        long critical = 0;
        long overdue = 0;

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        for (Task task : tasks) {

            if (task.getStartDateTimeUtc() == null) {
                continue;
            }

            boolean isToday = task.getStartDateTimeUtc().toLocalDate().equals(now.toLocalDate());

            if (!isToday) {
                continue;
            }

            total++;

            String status = task.getStatus() == null ? "PENDING" : task.getStatus();

            String priority = task.getPriority() == null ? "" : task.getPriority();

            switch (status.toUpperCase()) {

                case "COMPLETED" -> completed++;

                case "IN_PROGRESS" -> inProgress++;

                default -> pending++;

            }

            if ("CRITICAL".equalsIgnoreCase(priority)) {
                critical++;
            }

            if (task.getEndDateTimeUtc() != null && task.getEndDateTimeUtc().isBefore(now) && !"COMPLETED".equalsIgnoreCase(status)) {
                overdue++;
            }

        }

        return new TaskMetrics(total, completed, inProgress, pending, critical, overdue);

    }
    /**
     * Builds workforce statistics.
     */
    private WorkforceMetrics buildWorkforceMetrics() {

        List<RosterAvailability> workforce = rosterDAO.getTeamAvailabilityForDate(LocalDateTime.now(ZoneOffset.UTC).toLocalDate());

        int totalEmployees = workforce.size();

        int workingEmployees = 0;
        int availableEmployees = 0;
        int ptoEmployees = 0;
        int weekOffEmployees = 0;

        for (RosterAvailability employee : workforce) {

            String status = employee.getAvailabilityStatus();

            if (status == null) {
                continue;
            }

            switch (status.toUpperCase()) {

                case "AVAILABLE" -> {
                    availableEmployees++;
                    workingEmployees++;
                }

                case "PTO",
                     "LEAVE" -> ptoEmployees++;

                case "WO",
                     "OFF",
                     "WEEK_OFF" -> weekOffEmployees++;

            }

        }

        return new WorkforceMetrics(totalEmployees, workingEmployees, availableEmployees, ptoEmployees, weekOffEmployees);

    }

    /**
     * Calculates the Operations Health score.
     */
    private OperationsHealth buildOperationsHealth(TaskMetrics taskMetrics, WorkforceMetrics workforceMetrics) {

        int healthScore = 100;

        healthScore -= (int) taskMetrics.getCriticalTasks() * 5;

        healthScore -= (int) taskMetrics.getOverdueTasks() * 3;

        healthScore -= workforceMetrics.getPtoEmployees();

        healthScore -= workforceMetrics.getWeekOffEmployees();

        return OperationsHealth.fromScore(healthScore);

    }
    private List<AlertItem> buildAlerts(TaskMetrics taskMetrics, List<ReportItem> incompleteTasks) {

        List<AlertItem> alerts = new ArrayList<>();

        if (taskMetrics.getOverdueTasks() > 0) {

            alerts.add(new AlertItem(AlertItem.Severity.CRITICAL, "Overdue Tasks", taskMetrics.getOverdueTasks() + " task(s) are overdue.", "/team-tasks"));

        }

        if (taskMetrics.getCriticalTasks() > 0) {

            alerts.add(new AlertItem(AlertItem.Severity.WARNING, "Critical Tasks", taskMetrics.getCriticalTasks() + " critical task(s) require attention.", "/team-tasks"));

        }

        if (!incompleteTasks.isEmpty()) {

            alerts.add(new AlertItem(AlertItem.Severity.INFO, "Incomplete Assignments", incompleteTasks.size() + " assignment(s) are still incomplete today.", "/reports"));

        }

        if (alerts.isEmpty()) {

            alerts.add(new AlertItem(AlertItem.Severity.SUCCESS, "Operations Healthy", "No operational alerts at this time.", "/dashboard"));

        }

        return alerts;

    }

}