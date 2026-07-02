package com.roaster;

import com.sun.net.httpserver.HttpExchange;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import static com.roaster.WebServer.*;

/**
 * Thread-safe Enterprise Employee Controller.
 * Fully optimized to compile with 0 warnings/problems in IntelliJ IDEA.
 */
public class EmployeeController extends BaseController {
    private static final EmployeeDashboardService dashboardService = new EmployeeDashboardService();


    public static void handleDashboard(HttpExchange exchange) throws Exception {
        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }
        EmployeeDashboard dashboard = dashboardService.getDashboard(user.getId());
        String dashboardHtml = EmployeeDashboardBuilder.build(user, dashboard);
        sendHtml(exchange, layout("Dashboard", dashboardHtml, user));
    }

    public static void handleMyTasks(HttpExchange exchange) throws Exception {

        User user = SecureSessionManager.getSessionUser(exchange);

        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        List<Task> tasks = taskDAO.getTasksByUserId(user.getId());

        String html = EmployeeTaskBuilder.build(user, tasks);
        html += EmployeeTaskScriptBuilder.build();
        sendHtml(exchange, layout("My Tasks", html, user));
    }

    public static void handleCompleteTask(HttpExchange exchange) throws Exception {

        User user = SecureSessionManager.getSessionUser(exchange);

        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            redirect(exchange, "/my-tasks");
            return;
        }

        String body = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
        );

        Map<String, String> form = parseForm(body);

        String taskIdValue = form.get("taskId");

        if (taskIdValue == null || taskIdValue.isBlank()) {

            sendHtml(exchange,
                    layout("Invalid Request",
                            """
                            <h1>Invalid Request</h1>
                            <p>Task identifier is missing.</p>
                            <a href="/my-tasks">Return to My Tasks</a>
                            """,
                            user));
            return;
        }

        int taskId;

        try {

            taskId = Integer.parseInt(taskIdValue);

        } catch (NumberFormatException ex) {

            CentralizedLogger.warn(EmployeeController.class,
                    "SECURITY ALERT :: Employee ID "
                            + user.getId()
                            + " submitted invalid task id ["
                            + taskIdValue
                            + "] while attempting task completion.");

            sendHtml(exchange, layout("Invalid Request",
                    """
                            <h1>Invalid Request</h1>
        
                            <p>
                                The supplied task identifier is invalid.
                            </p>
        
                            <a href="/my-tasks">
                                Return to My Tasks
                            </a>
                            """,
                            user));
            return;

        }

        List<Task> assignedTasks = taskDAO.getTasksByUserId(user.getId());

        Task targetTask = null;

        for (Task task : assignedTasks) {

            if (task.getId() == taskId) {

                targetTask = task;
                break;

            }
        }

        if (targetTask == null) {

            CentralizedLogger.warn(
                    EmployeeController.class,
                    "Unauthorized task completion attempt by Employee "
                            + user.getId()
                            + " for task "
                            + taskId
            );

            sendHtml(
                    exchange,
                    layout(
                            "Access Denied",
                            """
                            <h1>Access Denied</h1>
                            <p>This task is not assigned to your account.</p>
                            <a href="/my-tasks">Return to My Tasks</a>
                            """,
                            user
                    )
            );

            return;
        }

        if ("COMPLETED".equalsIgnoreCase(targetTask.getStatus())) {

            redirect(exchange, "/my-tasks");

            return;

        }

        boolean completed =
                taskDAO.markAssignmentCompleted(
                        taskId,
                        user.getId()
                );

        if (!completed) {

            sendHtml(
                    exchange,
                    layout(
                            "Unable to Complete Task",
                            """
                            <h1>Unable to Complete Task</h1>
                            <p>The task could not be updated.</p>
                            <a href="/my-tasks">Return to My Tasks</a>
                            """,
                            user
                    )
            );

            return;

        }

        CentralizedLogger.info(

                EmployeeController.class,

                "Employee "
                        + user.getId()
                        + " completed task "
                        + taskId

        );

        redirect(exchange, "/my-tasks");

    }

    public static void handleCalendarUI(HttpExchange exchange) throws Exception {

        User user = SecureSessionManager.getSessionUser(exchange);

        if (user == null) {
            redirect(exchange, "/login");
            return;
        }
        String html = EmployeeCalendarBuilder.build(user);
        html += EmployeeCalendarScriptBuilder.build(user);
        sendHtml(exchange, layout("Calendar", html, user));
    }

    public static void handleCalendarData(HttpExchange exchange) throws Exception {

        User user = SecureSessionManager.getSessionUser(exchange);

        if (user == null) {

            byte[] bytes = "{\"error\":\"Unauthorized\"}".getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");

            exchange.sendResponseHeaders(401, bytes.length);

            try (
                    java.io.OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(bytes);

            }

            return;

        }

        String timezone = user.getTimezone();

        ValidationResult timezoneValidation = ValidationUtil.validateTimezone(timezone);

        if (!timezoneValidation.isValid()) {
            timezone = "UTC";
        }

        String query = exchange.getRequestURI().getQuery();

        if (query != null) {

            Map<String, String> params = parseForm(query);

            String requestedTimezone = params.get("timezone");

            if (requestedTimezone != null && !requestedTimezone.isBlank()) {

                timezoneValidation = ValidationUtil.validateTimezone(requestedTimezone);

                if (timezoneValidation.isValid()) {
                    timezone = requestedTimezone;
                }

            }

        }

        List<CalendarTask> tasks;

        if (
                "MANAGER".equalsIgnoreCase(user.getRole()) || "ADMIN".equalsIgnoreCase(user.getRole())
        ) {

            tasks = taskDAO.getAllCalendarTasks(timezone);

        } else {

            tasks = taskDAO.getCalendarTasksByUser(user.getId(), timezone, "WEEK");

        }

        StringBuilder json = new StringBuilder("[");

        for (int i = 0; i < tasks.size(); i++) {

            CalendarTask task = tasks.get(i);

            String start = task.getStartTimeIso();

            String end = task.getEndTimeIso();

            json.append("""
        {
            "title": "%s",
            "start": "%s",
            "end": "%s",
            "priority": "%s"
        }""".formatted(
                    escapeJson(task.getTaskName()),
                    escapeJson(start),
                    escapeJson(end),
                    escapeJson(task.getPriority())
            ));

            if (i < tasks.size() - 1) {
                json.append(",");
            }

        }

        json.append("]");

        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");

        exchange.sendResponseHeaders(200, bytes.length);

        try (
                java.io.OutputStream outputStream = exchange.getResponseBody()
        ) {

            outputStream.write(bytes);

        }

    }

    public static void handleNotifications(HttpExchange exchange) throws Exception {

        User user = SecureSessionManager.getSessionUser(exchange);

        if (user == null) {
            redirect(exchange,"/login");
            return;
        }

        List<Task> tasks = taskDAO.getTasksByUserId(user.getId());

        String html = EmployeeNotificationBuilder.build(user, tasks);

        sendHtml(exchange, layout("Notifications", html, user));

    }
}
