package com.roaster;

import java.util.List;

public class EmployeeTaskBuilder {

    private EmployeeTaskBuilder() {
    }

    public static String build(
            User user,
            List<Task> tasks
    ) {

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
                
                """.formatted(

                buildFilters(),

                buildCurrentTask(tasks),

                buildPendingTasks(tasks),

                buildCompletedTasks(tasks),

                buildTaskHistory(tasks)

        );

    }

    private static String buildFilters() {

        return """
        <div class="card"
             style="padding:20px 24px;
                    margin-bottom:24px;
                    display:flex;
                    gap:16px;
                    align-items:end;
                    flex-wrap:wrap;">

            <div style="flex:1; min-width:250px;">

                <label
                    style="font-weight:600;
                           font-size:13px;
                           display:block;
                           margin-bottom:6px;">

                    Search Task

                </label>

                <input
                    type="text"
                    placeholder="Search your tasks..."
                    style="width:100%%;">

            </div>

            <div>

                <label
                    style="font-weight:600;
                           font-size:13px;
                           display:block;
                           margin-bottom:6px;">

                    Status

                </label>

                <select style="width:170px;">

                    <option>All</option>

                    <option>Pending</option>

                    <option>In Progress</option>

                    <option>Completed</option>

                </select>

            </div>

        </div>
        """;
    }

    private static String buildCurrentTask(List<Task> tasks) {

        Task currentTask = null;

        for (Task task : tasks) {

            if ("IN_PROGRESS".equalsIgnoreCase(task.getStatus())) {
                currentTask = task;
                break;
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

        if (currentTask == null) {

            return """
            <div class="card">

                <h2>🔥 Current Task</h2>

                <p style="color:var(--text-secondary);margin-top:16px;">

                    🎉 You're all caught up.

                </p>

            </div>
            """;
        }

        return """
        <div class="card task-card"
             data-status="%s"
             style="padding:28px;">

            <span style="
                font-size:12px;
                font-weight:700;
                color:var(--accent-blue);
                text-transform:uppercase;">

                🔥 Current Task

            </span>

            <h2 style="margin-top:10px;">

                %s

            </h2>

            <div style="
                margin-top:18px;
                display:flex;
                gap:24px;">

                <div>

                    <div style="font-size:12px;color:var(--text-secondary);">

                        Priority

                    </div>

                    <strong>%s</strong>

                </div>

                <div>

                    <div style="font-size:12px;color:var(--text-secondary);">

                        Status

                    </div>

                    <strong>%s</strong>

                </div>

            </div>

            <div style="
                margin-top:24px;
                display:flex;
                justify-content:flex-end;">

                <button>

                    Open Task

                </button>

            </div>

        </div>
        """.formatted(

                currentTask.getStatus().toLowerCase(),

                BaseController.escape(currentTask.getTaskName()),

                BaseController.escape(currentTask.getPriority()),

                BaseController.escape(currentTask.getStatus())

        );

    }

    private static String buildPendingTasks(List<Task> tasks) {
        StringBuilder pending = new StringBuilder();
        int count = 0;
        for (Task task : tasks) {
            if (!"PENDING".equalsIgnoreCase(task.getStatus())) {
                continue;
            }
            count++;
            String priorityColor = switch (task.getPriority().toUpperCase()) {
                case "CRITICAL" -> "#ef4444";
                case "HIGH" -> "#2563eb";
                case "MEDIUM" -> "#f59e0b";
                default -> "#10b981";
            };
            pending.append("""
            <div class="task-card"
                 data-status="pending"
                 style="
                    display:flex;
                    justify-content:space-between;
                    align-items:center;
                    padding:16px;
                    border-left:5px solid %s;
                    border-radius:12px;
                    border:1px solid var(--border-color);
                    margin-bottom:14px;">

                <div>
                    <div style="
                        font-weight:700;
                        font-size:16px;">
                        %s
                    </div>

                    <div style="
                        margin-top:6px;
                        color:var(--text-secondary);
                        font-size:12px;">
                        Priority :
                        %s
                    </div>
                </div>

                <button>
                    Open
                </button>

            </div>
            """.formatted(
                    priorityColor,
                    BaseController.escape(task.getTaskName()),
                    BaseController.escape(task.getPriority())
            ));

            if (count == 5) {
                break;
            }
        }

        if (count == 0) {
            pending.append("""
            <div style="
                text-align:center;
                padding:30px;
                color:var(--text-secondary);">

                🎉 No pending tasks.

            </div>
            """);
        }

        return """
        <div class="card" style="padding:28px;">
            <span style="
                font-size:12px;
                font-weight:700;
                color:var(--accent-blue);
                text-transform:uppercase;">
                📋 Pending Tasks

            </span>

            <h2 style="
                margin-top:10px;
                margin-bottom:24px;">

                Ready To Work

            </h2>

            %s

        </div>
        """.formatted(pending);
    }

    private static String buildCompletedTasks(List<Task> tasks) {

        StringBuilder completed = new StringBuilder();

        int count = 0;

        for (Task task : tasks) {

            if (!"COMPLETED".equalsIgnoreCase(task.getStatus())) {
                continue;
            }

            count++;

            completed.append("""
            <div class="task-card"
                 data-status="completed"
                 style="
                    display:flex;
                    justify-content:space-between;
                    align-items:center;
                    padding:16px;
                    border-left:5px solid #10b981;
                    border-radius:12px;
                    border:1px solid var(--border-color);
                    margin-bottom:14px;">

                <div>

                    <div style="
                        font-weight:700;
                        font-size:16px;">

                        %s

                    </div>

                    <div style="
                        margin-top:6px;
                        color:var(--text-secondary);
                        font-size:12px;">

                        ✅ Completed Successfully

                    </div>

                </div>

                <span style="
                    color:#10b981;
                    font-weight:700;">

                    DONE

                </span>

            </div>
            """.formatted(

                    BaseController.escape(task.getTaskName())

            ));

            if (count == 5) {
                break;
            }
        }

        if (count == 0) {

            completed.append("""
            <div style="
                text-align:center;
                padding:30px;
                color:var(--text-secondary);">

                🚀 No completed tasks yet.

            </div>
            """);
        }

        return """
        <div class="card" style="padding:28px;">

            <span style="
                font-size:12px;
                font-weight:700;
                color:#10b981;
                text-transform:uppercase;">

                ✅ Completed Today

            </span>

            <h2 style="
                margin-top:10px;
                margin-bottom:24px;">

                Great Progress

            </h2>

            %s

        </div>
        """.formatted(completed);
    }

    private static String buildTaskHistory(List<Task> tasks) {
        StringBuilder history = new StringBuilder();
        int count = 0;
        for (Task task : tasks) {

            history.append("""
            <tr>

                <td>%s</td>

                <td>%s</td>

                <td>%s</td>

            </tr>
            """.formatted(
                    BaseController.escape(task.getTaskName()),
                    BaseController.escape(task.getPriority()),
                    BaseController.escape(task.getStatus())
            ));

            count++;

            if (count == 10) {
                break;
            }
        }

        if (count == 0) {

            history.append("""
            <tr>

                <td colspan="3"
                    style="
                        text-align:center;
                        padding:24px;
                        color:var(--text-secondary);">

                    No task history available.

                </td>

            </tr>
            """);
        }

        return """
        <div class="card" style="padding:28px;">

            <span style="
                font-size:12px;
                font-weight:700;
                color:var(--accent-blue);
                text-transform:uppercase;">

                📚 Task History

            </span>

            <h2 style="
                margin-top:10px;
                margin-bottom:24px;">

                Recent Activity

            </h2>

            <table>

                <thead>

                    <tr>

                        <th>Task</th>

                        <th>Priority</th>

                        <th>Status</th>

                    </tr>

                </thead>

                <tbody>

                    %s

                </tbody>

            </table>

        </div>
        """.formatted(history);
    }

}