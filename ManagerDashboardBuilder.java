package com.roaster.manager;

import com.roaster.User;

public class ManagerDashboardBuilder {

    private ManagerDashboardBuilder() {
    }

    public static String build(User user, ManagerDashboard dashboard) {
        return """

                %s

                <br>

                %s

                <br>

                %s

                <br>

                %s

                <br>

                %s

                <br>

                %s

                <br>

                %s

                <br>

                %s

                """.formatted(ManagerHeroBuilder.build(user, dashboard.getOperationsHealth()),
                ManagerMetricsBuilder.build(dashboard.getTaskMetrics()),
                WorkforceBuilder.build(dashboard.getWorkforceMetrics()),
                AlertBuilder.build(dashboard.getAlerts()),
                LiveOperationsBuilder.build(dashboard.getLiveOperations()),
                TimelineBuilder.build(dashboard.getTimeline()),
                IntelligenceBuilder.build(),

                """
                <div style="
                        height:40px;
                ">
                </div>
                """

        );

    }

}