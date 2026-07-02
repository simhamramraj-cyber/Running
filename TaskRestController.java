package com.roaster;

import com.sun.net.httpserver.HttpExchange;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Enterprise JSON REST API Endpoint.
 */
public class TaskRestController {

    private static final TaskDAO taskDAO = new TaskDAO();

    private TaskRestController() {
    }

    public static void handleTasksApi(HttpExchange exchange) {

        try {

            User currentUser = SecureSessionManager.getSessionUser(exchange);

            if (currentUser == null) {

                sendJsonResponse(exchange, 401, jsonError("Unauthorized - Valid session cookie required."));

                return;

            }

            String method = exchange.getRequestMethod();

            if ("GET".equalsIgnoreCase(method)) {

                getUserTasks(exchange, currentUser);

            } else if ("POST".equalsIgnoreCase(method)) {

                createNewTask(exchange, currentUser);

            } else {

                sendJsonResponse(exchange, 405, jsonError("HTTP method not supported."));

            }

        } catch (Exception e) {

            CentralizedLogger.error(TaskRestController.class, "Unexpected error inside REST API handler", e);

            try {

                sendJsonResponse(exchange, 500, jsonError("Internal server error processing request."));

            } catch (Exception ignored) {
            }

        }

    }

    private static void getUserTasks(HttpExchange exchange, User user) throws Exception {

        List<Task> tasks = taskDAO.getTasksByUserId(user.getId());

        StringBuilder json = new StringBuilder("[");

        for (int i = 0; i < tasks.size(); i++) {

            Task task = tasks.get(i);

            json.append(String.format("{\"id\":%d,\"taskName\":\"%s\",\"type\":\"%s\",\"priority\":\"%s\",\"status\":\"%s\",\"start\":\"%s\"}",
                            task.getId(),
                            escapeJson(task.getTaskName()),
                            escapeJson(task.getTaskType()),
                            escapeJson(task.getPriority()),
                            escapeJson(task.getStatus()),
                            escapeJson(task.getStartDateTimeUtc() == null ? "" : task.getStartDateTimeUtc().toString()))
            );

            if (i < tasks.size() - 1) {
                json.append(",");
            }

        }

        json.append("]");

        sendJsonResponse(exchange, 200, json.toString());

    }

    private static void createNewTask(HttpExchange exchange, User manager) throws Exception {

        if (!"MANAGER".equalsIgnoreCase(manager.getRole()) && !"ADMIN".equalsIgnoreCase(manager.getRole())) {

            sendJsonResponse(exchange, 403, jsonError("Forbidden - Manager access required."));

            return;

        }

        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

        String taskName = parseField(body, "taskName").trim();

        String priority = parseField(body, "priority").trim().toUpperCase();

        if (priority.isBlank()) {
            priority = "MEDIUM";
        }

        ValidationResult validationResult = ValidationUtil.validateTaskName(taskName);

        if (!validationResult.isValid()) {

            sendJsonResponse(exchange, 400, jsonError(validationResult.getMessage()));

            return;

        }

        validationResult = ValidationUtil.validatePriority(priority);

        if (!validationResult.isValid()) {

            sendJsonResponse(exchange, 400, jsonError(validationResult.getMessage()));

            return;

        }

        String timezone = manager.getTimezone();
        if (timezone == null || timezone.isBlank()) {
            timezone = "UTC";
        }

        validationResult = ValidationUtil.validateTimezone(timezone);

        if (!validationResult.isValid()) {
            timezone = "UTC";
        }

        LocalDateTime startDateTime = LocalDateTime.now();

        LocalDateTime endDateTime = startDateTime.plusHours(4);

        int taskId = taskDAO.createTaskWithAssignments(taskName, "API Generated Schedule Task", "GENERAL",
                        priority,
                        startDateTime,
                        endDateTime,
                        timezone,
                        manager.getId(),
                        1,
                        List.of(manager.getId())
                );

        if (taskId > 0) {

            sendJsonResponse(exchange, 201, "{\"message\":\"Task created successfully.\",\"id\":" + taskId + "}");

        } else {

            sendJsonResponse(exchange, 500, jsonError("Database insertion failure."));

        }

    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String responseJson) throws Exception {

        byte[] bytes = responseJson.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");

        exchange.sendResponseHeaders(statusCode, bytes.length);

        try (
                OutputStream outputStream = exchange.getResponseBody()
        ) {

            outputStream.write(bytes);

        }

    }

    private static String parseField(String json, String key) {

        if (json == null || json.isBlank() || key == null || key.isBlank()) {
            return "";
        }

        try {

            String pattern = "\""
                            + java.util.regex.Pattern.quote(key)
                            + "\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"";

            java.util.regex.Pattern regex = java.util.regex.Pattern.compile(pattern);

            java.util.regex.Matcher matcher = regex.matcher(json);

            if (matcher.find()) {
                return unescapeJsonString(matcher.group(1)).trim();
            }

        } catch (Exception e) {

            CentralizedLogger.error(TaskRestController.class, "Failed parsing JSON field: " + key, e);

        }

        return "";

    }

    private static String jsonError(String message) {

        return "{\"error\":\"" + escapeJson(message) + "\"}";

    }

    private static String escapeJson(String raw) {

        if (raw == null) {
            return "";
        }

        return raw
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");

    }

    private static String unescapeJsonString(String raw) {

        if (raw == null) {
            return "";
        }

        return raw
                .replace("\\\"", "\"")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
                .replace("\\\\", "\\");

    }

}