package com.roaster.manager;

public class ManagerMetricsBuilder {

    private ManagerMetricsBuilder() {
    }

    public static String build(
            TaskMetrics metrics
    ) {

        return """
        <div class="cards">

            %s

            %s

            %s

            %s

            %s

        </div>
        """.formatted(

                buildCard(
                        "📋",
                        "Total Tasks",
                        metrics.getTotalTasks(),
                        "#2563eb"
                ),

                buildCard(
                        "🔵",
                        "Running",
                        metrics.getInProgressTasks(),
                        "#0ea5e9"
                ),

                buildCard(
                        "✅",
                        "Completed",
                        metrics.getCompletedTasks(),
                        "#10b981"
                ),

                buildCard(
                        "🔴",
                        "Critical",
                        metrics.getCriticalTasks(),
                        "#ef4444"
                ),

                buildCard(
                        "⏰",
                        "Overdue",
                        metrics.getOverdueTasks(),
                        "#f59e0b"
                )

        );

    }

    private static String buildCard(
            String icon,
            String title,
            long value,
            String color
    ) {

        return """
        <div class="card"
             style="
                padding:26px;
                border-top:4px solid %s;">

            <div style="
                display:flex;
                justify-content:space-between;
                align-items:center;">

                <div>

                    <div style="
                        font-size:13px;
                        font-weight:700;
                        color:var(--text-secondary);
                        text-transform:uppercase;
                        letter-spacing:.5px;">

                        %s %s

                    </div>

                    <div style="
                        margin-top:12px;
                        font-size:34px;
                        font-weight:800;">

                        %d

                    </div>

                </div>

            </div>

        </div>
        """.formatted(

                color,

                icon,

                title,

                value

        );

    }

}