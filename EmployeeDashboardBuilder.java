package com.roaster;

import java.util.List;

public class EmployeeDashboardBuilder {

    private EmployeeDashboardBuilder() {
    }

    public static String build(User user, EmployeeDashboard dashboard) {

        return """

                %s

                <br>

                <div class="cards">

                    %s

                    %s

                </div>

                <br>

                <div class="cards">

                    %s

                    %s

                </div>

                <br>

                %s

                """.formatted(

                buildHeroBanner(user),

                buildCurrentTask(dashboard),

                buildProgress(dashboard),

                buildUpcoming(dashboard),

                buildNotifications(dashboard),

                buildTimeline(dashboard)

        );

    }

    private static String buildHeroBanner(User user){

        return """
        <div class="card"
             style="padding:32px;">
            <span
               style="
                   font-size:12px;
                   font-weight:700;
                   color:var(--accent-blue);
                   text-transform:uppercase;
                   letter-spacing:1px;">
               Employee Workspace
            </span>
            <h1
                style="
                    margin:8px 0;
                    font-size:32px;
                    font-weight:800;">
                Welcome back, %s 👋
            </h1>
            <p
                 style="
                     color:var(--text-secondary);
                     margin:0;">
                 Let's make today productive.
            </p>
        </div>
        """.formatted(BaseController.escape(user.getName()));

    }

    private static String buildCurrentTask(EmployeeDashboard dashboard) {

        String taskName = "No Active Task";
        String priority = "N/A";
        String started = "--:--";
        String elapsed = "--:--";
        String remaining = "--:--";

        int progressPercent = dashboard.getCompletionPercentage();

        if (dashboard.getCurrentTask() != null) {

            Task current = dashboard.getCurrentTask();

            taskName = BaseController.escape(current.getTaskName());
            priority = BaseController.escape(current.getPriority());

            if (current.getStartDateTimeUtc() != null) {

                started = current.getStartDateTimeUtc()
                        .toLocalTime()
                        .toString();
            }

            if (current.getStartDateTimeUtc() != null &&
                    current.getEndDateTimeUtc() != null) {

                long elapsedMinutes =
                        java.time.Duration.between(
                                current.getStartDateTimeUtc(),
                                java.time.LocalDateTime.now(java.time.ZoneOffset.UTC)
                        ).toMinutes();

                if (elapsedMinutes < 0) {
                    elapsedMinutes = 0;
                }

                long totalMinutes =
                        java.time.Duration.between(
                                current.getStartDateTimeUtc(),
                                current.getEndDateTimeUtc()
                        ).toMinutes();

                long remainingMinutes =
                        Math.max(totalMinutes - elapsedMinutes, 0);

                elapsed =
                        (elapsedMinutes / 60) + "h "
                                + (elapsedMinutes % 60) + "m";

                remaining =
                        (remainingMinutes / 60) + "h "
                                + (remainingMinutes % 60) + "m";
            }
        }

        return """
        <div class="card" style="padding:28px;">

            <div style="
                display:flex;
                justify-content:space-between;
                align-items:center;
                margin-bottom:20px;">

                <div>

                    <span style="
                        font-size:12px;
                        font-weight:700;
                        color:var(--accent-blue);
                        text-transform:uppercase;
                        letter-spacing:1px;">

                        🔥 CURRENT TASK

                    </span>

                    <h2 style="
                        margin:8px 0 0 0;
                        font-size:26px;
                        font-weight:800;">

                        %s

                    </h2>

                </div>

                <span style="
                    background:#2563eb20;
                    color:#2563eb;
                    padding:6px 14px;
                    border-radius:999px;
                    font-size:12px;
                    font-weight:700;">

                    %s

                </span>

            </div>

            <div style="
                display:grid;
                grid-template-columns:repeat(3,1fr);
                gap:18px;
                margin-bottom:24px;">

                <div>

                    <div style="
                        font-size:12px;
                        color:var(--text-secondary);">

                        Started

                    </div>

                    <div style="
                        font-weight:700;
                        margin-top:4px;">

                        %s

                    </div>

                </div>

                <div>

                    <div style="
                        font-size:12px;
                        color:var(--text-secondary);">

                        Elapsed

                    </div>

                    <div style="
                        font-weight:700;
                        margin-top:4px;">

                        %s

                    </div>

                </div>

                <div>

                    <div style="
                        font-size:12px;
                        color:var(--text-secondary);">

                        Remaining

                    </div>

                    <div style="
                        font-weight:700;
                        margin-top:4px;">

                        %s

                    </div>

                </div>

            </div>

            <div style="margin-bottom:18px;">

                <div style="
                    display:flex;
                    justify-content:space-between;
                    margin-bottom:6px;
                    font-size:13px;">

                    <span>Overall Progress</span>

                    <strong>%d%%</strong>

                </div>

                <div style="
                    background:rgba(0,0,0,.08);
                    height:10px;
                    border-radius:999px;
                    overflow:hidden;">

                    <div style="
                        width:%d%%;
                        height:100%%;
                        background:#2563eb;">

                    </div>

                </div>

            </div>

            <div style="
                display:flex;
                justify-content:flex-end;">

                <button>

                    View Task

                </button>

            </div>

        </div>
        """.formatted(taskName, priority, started, elapsed, remaining, progressPercent, progressPercent);
    }
    private static String buildProgress(EmployeeDashboard dashboard) {
        String completed = String.valueOf(dashboard.getCompletedTasks());
        String pending = String.valueOf(dashboard.getPendingTasks());
        String total = String.valueOf(dashboard.getTotalTasks());
        String percentage = dashboard.getCompletionPercentage() + "%";

        return """
        <div class="card" style="padding:28px;">

            <div style="
                display:flex;
                justify-content:space-between;
                align-items:center;
                margin-bottom:20px;">

                <div>

                    <span style="
                        font-size:12px;
                        font-weight:700;
                        color:var(--accent-blue);
                        text-transform:uppercase;
                        letter-spacing:1px;">

                        📈 Today's Progress

                    </span>

                    <h2 style="
                        margin:6px 0 0 0;
                        font-size:24px;
                        font-weight:800;">

                        %s / %s Tasks

                    </h2>

                </div>

                <div style="
                    font-size:34px;
                    font-weight:800;
                    color:#10b981;">

                    %s

                </div>

            </div>

            <div style="
                background:rgba(0,0,0,.08);
                height:12px;
                border-radius:999px;
                overflow:hidden;
                margin-bottom:26px;">

                <div style="
                    width:%s;
                    height:100%%;
                    background:#10b981;">

                </div>

            </div>

            <div style="
                display:grid;
                grid-template-columns:repeat(3,1fr);
                gap:18px;">

                <div style="text-align:center;">

                    <div style="
                        font-size:28px;
                        font-weight:800;
                        color:#10b981;">

                        %s

                    </div>

                    <div style="
                        font-size:12px;
                        color:var(--text-secondary);">

                        Completed

                    </div>

                </div>

                <div style="text-align:center;">

                    <div style="
                        font-size:28px;
                        font-weight:800;
                        color:#f59e0b;">

                        %s

                    </div>

                    <div style="
                        font-size:12px;
                        color:var(--text-secondary);">

                        Remaining

                    </div>

                </div>

                <div style="text-align:center;">

                    <div style="
                        font-size:28px;
                        font-weight:800;
                        color:var(--accent-blue);">

                        8h

                    </div>

                    <div style="
                        font-size:12px;
                        color:var(--text-secondary);">

                        Shift

                    </div>

                </div>

            </div>

        </div>
        """.formatted(completed, total, percentage, percentage, completed, pending);
    }
    private static String buildUpcoming(EmployeeDashboard dashboard) {

        StringBuilder upcomingRows = new StringBuilder();

        List<Task> upcomingTasks = dashboard.getUpcomingTasks();

        if (upcomingTasks.isEmpty()) {

            upcomingRows.append("""
            <div style="
                text-align:center;
                padding:30px;
                color:var(--text-secondary);">

                🎉 No upcoming tasks scheduled.

            </div>
            """);

        } else {

            int limit = Math.min(upcomingTasks.size(), 3);

            for (int i = 0; i < limit; i++) {

                Task task = upcomingTasks.get(i);

                String priorityColor = switch (task.getPriority().toUpperCase()) {

                    case "CRITICAL" -> "#ef4444";
                    case "HIGH" -> "#2563eb";
                    case "MEDIUM" -> "#f59e0b";
                    default -> "#10b981";

                };

                String startTime = task.getStartDateTimeUtc() == null ? "--" : task.getStartDateTimeUtc().toLocalTime().toString();

                upcomingRows.append("""
                <div style="
                    display:flex;
                    justify-content:space-between;
                    align-items:center;
                    padding:14px 16px;
                    border:1px solid var(--border-color);
                    border-left:5px solid %s;
                    border-radius:12px;">

                    <div>

                        <div style="
                            font-weight:700;
                            margin-bottom:4px;">

                            %s

                        </div>

                        <div style="
                            font-size:12px;
                            color:var(--text-secondary);">

                            %s

                        </div>

                    </div>

                    <span style="
                        font-size:13px;
                        font-weight:700;
                        color:var(--accent-blue);">

                        %s

                    </span>

                </div>
                """.formatted(priorityColor, BaseController.escape(task.getTaskName()), task.getPriority(), startTime));
            }
        }

        return """
        <div class="card" style="padding:28px;">

            <div style="margin-bottom:22px;">

                <span style="
                    font-size:12px;
                    font-weight:700;
                    color:var(--accent-blue);
                    text-transform:uppercase;
                    letter-spacing:1px;">

                    ⏭ Upcoming Tasks

                </span>

                <h2 style="
                    margin:6px 0 0 0;
                    font-size:24px;
                    font-weight:800;">

                    What's Next?

                </h2>

            </div>

            <div style="
                display:flex;
                flex-direction:column;
                gap:16px;">

                %s

            </div>

        </div>
        """.formatted(upcomingRows);
    }

    private static String buildNotifications(EmployeeDashboard dashboard) {

        StringBuilder alerts = new StringBuilder();

        if (dashboard.getOverdueTasks() > 0) {

            alerts.append("""
            <div style="
                padding:14px 16px;
                border-left:4px solid #ef4444;
                background:rgba(239,68,68,.06);
                border-radius:10px;">

                <strong>
                    🔴 You have overdue tasks.
                </strong>

                <div style="
                    font-size:12px;
                    color:var(--text-secondary);
                    margin-top:6px;">

                    Please complete them as soon as possible.

                </div>

            </div>
            """);
        }

        if (dashboard.getPendingTasks() > 0) {

            alerts.append("""
            <div style="
                padding:14px 16px;
                border-left:4px solid #2563eb;
                background:rgba(37,99,235,.06);
                border-radius:10px;">

                <strong>
                    📌 Pending work available.
                </strong>

                <div style="
                    font-size:12px;
                    color:var(--text-secondary);
                    margin-top:6px;">

                    Continue with your assigned tasks.

                </div>

            </div>
            """);
        }

        if (dashboard.getCompletedTasks() > 0) {

            alerts.append("""
            <div style="
                padding:14px 16px;
                border-left:4px solid #10b981;
                background:rgba(16,185,129,.06);
                border-radius:10px;">

                <strong>
                    🎉 Nice work!
                </strong>

                <div style="
                    font-size:12px;
                    color:var(--text-secondary);
                    margin-top:6px;">

                    Keep the momentum going.

                </div>

            </div>
            """);
        }

        if (alerts.isEmpty()) {

            alerts.append("""
            <div style="
                text-align:center;
                padding:30px;
                color:var(--text-secondary);">

                📬 No work alerts.

            </div>
            """);
        }

        return """
        <div class="card" style="padding:28px;">

            <div style="margin-bottom:22px;">

                <span style="
                    font-size:12px;
                    font-weight:700;
                    color:var(--accent-blue);
                    text-transform:uppercase;
                    letter-spacing:1px;">

                    🚨 Work Alerts

                </span>

                <h2 style="
                    margin:6px 0 0 0;
                    font-size:24px;
                    font-weight:800;">

                    Stay Updated

                </h2>

            </div>

            <div style="
                display:flex;
                flex-direction:column;
                gap:14px;">

                %s

            </div>

        </div>
        """.formatted(alerts);
    }

    private static String buildTimeline(EmployeeDashboard dashboard) {

        StringBuilder timeline = new StringBuilder();

        List<Task> todayTasks = dashboard.getTodayTasks();

        if (todayTasks.isEmpty()) {

            timeline.append("""
            <div style="
                text-align:center;
                padding:30px;
                color:var(--text-secondary);">

                📅 No tasks scheduled for today.

            </div>
            """);

        } else {

            for (Task task : todayTasks) {

                String color = switch (task.getPriority().toUpperCase()) {

                    case "CRITICAL" -> "#ef4444";
                    case "HIGH" -> "#2563eb";
                    case "MEDIUM" -> "#f59e0b";
                    default -> "#10b981";

                };

                String startTime =
                        task.getStartDateTimeUtc() == null
                                ? "--:--"
                                : task.getStartDateTimeUtc()
                                .toLocalTime()
                                .toString();

                timeline.append("""
                <div style="
                    display:flex;
                    gap:20px;">

                    <div style="
                        width:80px;
                        font-weight:700;
                        color:var(--accent-blue);">

                        %s

                    </div>

                    <div style="
                        flex:1;
                        border-left:4px solid %s;
                        padding-left:18px;">

                        <div style="
                            font-weight:700;">

                            %s

                        </div>

                        <div style="
                            font-size:12px;
                            color:var(--text-secondary);
                            margin-top:4px;">

                            %s

                        </div>

                    </div>

                </div>
                """.formatted(

                        startTime,

                        color,

                        BaseController.escape(
                                task.getTaskName()
                        ),

                        BaseController.escape(
                                task.getPriority()
                        )

                ));

            }

        }

        return """
        <div class="card" style="padding:28px;">

            <div style="margin-bottom:24px;">

                <span style="
                    font-size:12px;
                    font-weight:700;
                    color:var(--accent-blue);
                    text-transform:uppercase;
                    letter-spacing:1px;">

                    📅 Today's Timeline

                </span>

                <h2 style="
                    margin:6px 0 0 0;
                    font-size:24px;
                    font-weight:800;">

                    Your Workday

                </h2>

            </div>

            <div style="
                display:flex;
                flex-direction:column;
                gap:22px;">

                %s

            </div>

        </div>
        """.formatted(timeline);
    }

}