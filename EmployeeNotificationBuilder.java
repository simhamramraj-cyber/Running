package com.roaster;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

public class EmployeeNotificationBuilder {

    private EmployeeNotificationBuilder() {
    }

    public static String build(
            User user,
            List<Task> tasks
    ) {

        StringBuilder notifications =
                new StringBuilder();

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        for (Task task : tasks) {

            if ("COMPLETED".equalsIgnoreCase(task.getStatus())) {

                notifications.append(buildCompleted(task));

            } else if (
                    task.getEndDateTimeUtc() != null &&
                            task.getEndDateTimeUtc().isBefore(now)
            ) {

                notifications.append(buildOverdue(task));

            } else {

                notifications.append(buildPending(task));

            }

        }

        if (notifications.isEmpty()) {

            notifications.append("""
                <div class="card"
                     style="
                        text-align:center;
                        padding:40px;">

                    📬

                    <br><br>

                    Your inbox is clean.

                </div>
                """);

        }

        return """
            <h1>Notifications</h1>

            <p style="
                color:var(--text-secondary);
                margin-bottom:24px;">

                Stay informed about assignments,
                reminders and schedule updates.

            </p>

            %s
            """.formatted(notifications);

    }

    private static String buildCompleted(Task task){

        return """
            <div class="card"
                 style="
                    border-left:4px solid #10b981;
                    margin-bottom:16px;">

                <strong>

                    ✅ %s

                </strong>

                <br><br>

                Task completed successfully.

            </div>
            """.formatted(
                BaseController.escape(
                        task.getTaskName()
                )
        );

    }

    private static String buildOverdue(Task task){

        return """
            <div class="card"
                 style="
                    border-left:4px solid #ef4444;
                    margin-bottom:16px;">

                <strong>

                    🔴 %s

                </strong>

                <br><br>

                Task is overdue.

            </div>
            """.formatted(
                BaseController.escape(
                        task.getTaskName()
                )
        );

    }

    private static String buildPending(Task task){

        return """
            <div class="card"
                 style="
                    border-left:4px solid #f59e0b;
                    margin-bottom:16px;">

                <strong>

                    🟡 %s

                </strong>

                <br><br>

                Task is pending.

            </div>
            """.formatted(
                BaseController.escape(
                        task.getTaskName()
                )
        );

    }

}