package com.roaster.manager;

import com.roaster.User;

import java.time.LocalDateTime;

public class OperationsReportService {

    private final ManagerDashboardService dashboardService =
            new ManagerDashboardService();

    public OperationsReport buildReport(
            User manager
    ) {

        ManagerDashboard dashboard =
                dashboardService.getDashboard();

        return new OperationsReport(

                dashboard.getTaskMetrics(),

                dashboard.getWorkforceMetrics(),

                dashboard.getOperationsHealth(),

                dashboard.getAlerts(),

                dashboard.getLiveOperations(),

                dashboard.getTimeline(),

                dashboard.getIncompleteTasks(),

                LocalDateTime.now(),

                manager.getName()

        );

    }

}