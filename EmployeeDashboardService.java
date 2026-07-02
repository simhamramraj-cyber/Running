package com.roaster;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static com.roaster.WebServer.taskDAO;

public class EmployeeDashboardService {

    public EmployeeDashboard getDashboard(int userId) {

        List<Task> tasks = taskDAO.getTasksByUserId(userId);

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        long totalTasks = tasks.size();
        long completedTasks = 0;
        long overdueTasks = 0;
        long upcomingThisWeek = 0;

        List<Task> todayTasks = new ArrayList<>();
        List<Task> recentTasks = new ArrayList<>();
        List<Task> upcomingTasks = new ArrayList<>();

        Task currentTask = null;
        Task nextTask = null;

        boolean currentTaskFound = false;

        int recentCount = 0;

        for (Task task : tasks) {

            if (recentCount < 5) {
                recentTasks.add(task);
                recentCount++;
            }

            if ("COMPLETED".equalsIgnoreCase(task.getStatus())) {

                completedTasks++;

            } else if (
                    task.getEndDateTimeUtc() != null &&
                            task.getEndDateTimeUtc().isBefore(now)
            ) {

                overdueTasks++;

            }

            if (task.getStartDateTimeUtc() != null) {

                if (task.getStartDateTimeUtc()
                        .toLocalDate()
                        .equals(now.toLocalDate())) {

                    todayTasks.add(task);

                }

                if (
                        task.getStartDateTimeUtc().isAfter(now) &&
                                task.getStartDateTimeUtc().isBefore(now.plusDays(7))
                ) {

                    upcomingThisWeek++;

                    upcomingTasks.add(task);

                }

            }

            if (!currentTaskFound &&
                    "IN_PROGRESS".equalsIgnoreCase(task.getStatus())) {

                currentTask = task;

                currentTaskFound = true;

                continue;

            }

            if (currentTaskFound &&
                    nextTask == null &&
                    !"COMPLETED".equalsIgnoreCase(task.getStatus())) {

                nextTask = task;

            }

        }

        if (currentTask == null) {

            for (Task task : tasks) {

                if ("PENDING".equalsIgnoreCase(task.getStatus())) {

                    currentTask = task;

                    break;

                }

            }

        }

        long pendingTasks =
                totalTasks -
                        completedTasks -
                        overdueTasks;

        int completionPercentage = 0;

        if (totalTasks > 0) {

            completionPercentage =
                    (int) ((completedTasks * 100) / totalTasks);

        }

        return new EmployeeDashboard(totalTasks, completedTasks, pendingTasks, overdueTasks, upcomingThisWeek, todayTasks, recentTasks, currentTask, nextTask, upcomingTasks, completionPercentage);

    }
}