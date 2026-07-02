package com.roaster.manager;

import com.roaster.BaseController;

import java.util.*;

public class LiveOperationsBuilder {
    private LiveOperationsBuilder() {
    }
    public static String build(List<LiveOperation> operations) {

        StringBuilder rows = new StringBuilder();

        if (operations == null || operations.isEmpty()) {

            rows.append("""
                <tr>
                    <td colspan="5"
                        style="
                            text-align:center;
                            padding:30px;
                            color:var(--text-secondary);">

                        No live operations found.

                    </td>
                </tr>
                """);

        } else {

            for (LiveOperation operation : operations) {
                rows.append(buildEmployee(operation));

            }
        }

        return """
        <div class="card"
             style="padding:30px;">
            <span style="
                font-size:12px;
                font-weight:700;
                color:var(--accent-blue);
                text-transform:uppercase;
                letter-spacing:1px;">
                👥 Live Team Activity

            </span>

            <h2 style="
                margin-top:10px;
                margin-bottom:24px;">
                Current Workforce
            </h2>

            <table>
                <thead>
                    <tr>
                        <th>Employee</th>
                        <th>Current Task</th>
                        <th>Assignment</th>
                        <th>Task Status</th>
                        <th>Remarks</th>
                    </tr>
                </thead>
                <tbody>
                    %s
                </tbody>
            </table>
        </div>
        """.formatted(rows);

    }

    private static String buildEmployee(LiveOperation operation) {

        String assignmentBadge = switch (operation.getAssignmentStatus().toUpperCase()) {

                    case "COMPLETED" -> "✅ Completed";

                    case "ASSIGNED" -> "🟢 Assigned";

                    case "IN_PROGRESS" -> "🔵 In Progress";

                    default -> "⏳ " + BaseController.escape(operation.getAssignmentStatus());

        };

        String taskBadge = switch (operation.getTaskStatus().toUpperCase()) {

                    case "COMPLETED" -> "✅ Completed";

                    case "IN_PROGRESS" -> "🟢 Running";

                    case "PENDING" -> "🟡 Pending";

                    default -> BaseController.escape(operation.getTaskStatus());

        };

        return """
        <tr>

            <td>
                <strong>%s</strong>
            </td>

            <td>%s</td>

            <td>%s</td>

            <td>%s</td>

            <td>

                Live

            </td>

        </tr>
        """.formatted(BaseController.escape(operation.getEmployeeName()), BaseController.escape(operation.getTaskName()), assignmentBadge, taskBadge);

    }

}