package com.roaster.manager;

public class WorkforceBuilder {

    private WorkforceBuilder() {
    }

    public static String build(WorkforceMetrics metrics) {

        int totalEmployees = metrics.getTotalEmployees();

        return """
        <div class="card"
             style="padding:30px;">

            <span style="
                font-size:12px;
                font-weight:700;
                color:var(--accent-blue);
                text-transform:uppercase;
                letter-spacing:1px;">

                👥 Workforce Utilization

            </span>

            <h2 style="
                margin-top:10px;
                margin-bottom:26px;">

                Workforce Overview

            </h2>

            %s

            <br>

            %s

            <br>

            %s

            <br>

            %s

        </div>
        """.formatted(
                buildMetric(
                        "👨‍💼 Working",
                        metrics.getWorkingEmployees(),
                        totalEmployees,
                        "#10b981"
                ),

                buildMetric(
                        "🟢 Available",
                        metrics.getAvailableEmployees(),
                        totalEmployees,
                        "#2563eb"
                ),

                buildMetric(
                        "🏖 PTO",
                        metrics.getPtoEmployees(),
                        totalEmployees,
                        "#f59e0b"
                ),

                buildMetric(
                        "🌙 Week Off",
                        metrics.getWeekOffEmployees(),
                        totalEmployees,
                        "#ef4444"
                )

        );

    }

    private static String buildMetric(String label, int value, int totalEmployees, String color) {

        int percentage = totalEmployees <= 0 ? 0 : Math.min(100, Math.max(0, (value * 100) / totalEmployees));

        return """
        <div>

            <div style="
                display:flex;
                justify-content:space-between;
                margin-bottom:8px;">

                <strong>

                    %s

                </strong>

                <strong style="color:%s;">

                    %d / %d

                </strong>

            </div>

            <div style="
                background:rgba(0,0,0,.08);
                height:10px;
                border-radius:999px;
                overflow:hidden;">

                <div style="
                    width:%d%%;
                    height:100%%;
                    background:%s;">

                </div>

            </div>

        </div>
        """.formatted(label, color, value, totalEmployees, percentage, color);

    }

}