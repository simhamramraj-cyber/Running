package com.roaster;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.net.URLDecoder;
import com.roaster.manager.controller.OperationsReportController;
import com.roaster.manager.controller.ManagerDashboardController;

/**
 * Upgraded, thread-safe enterprise web entry point for TaskRoster Lite.
 */
public class WebServer extends BaseController {

    public static final UserDAO userDAO = new UserDAO();
    public static final TaskDAO taskDAO = new TaskDAO();
    public static final ReportDAO reportDAO = new ReportDAO();
    public static final RosterDAO rosterDAO = new RosterDAO();
    public static final UploadDAO uploadDAO = new UploadDAO();

    // Background thread pool to handle scheduled systems tasks
    private static final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // Core Endpoint Mappings
        server.createContext("/", exchange -> safeHandle(exchange, WebServer::handleHome));
        server.createContext("/login", exchange -> safeHandle(exchange, WebServer::handleLogin));
        server.createContext("/dashboard", exchange -> safeHandle(exchange, WebServer::handleDashboardRouter));
        server.createContext("/my-tasks", exchange -> safeHandle(exchange, EmployeeController::handleMyTasks));
        server.createContext("/complete-task", exchange -> safeHandle(exchange, EmployeeController::handleCompleteTask));
        server.createContext("/calendar", exchange -> safeHandle(exchange, WebServer::handleCalendar));
        server.createContext("/upload", exchange -> safeHandle(exchange, ManagerController::handleUpload));
        server.createContext("/create-task", exchange -> safeHandle(exchange, ManagerController::handleCreateTask));
        server.createContext("/reports", exchange -> safeHandle(exchange, ManagerController::handleReports));
        server.createContext("/team-tasks", exchange -> safeHandle(exchange, ManagerController::handleTeamTasks));
        server.createContext("/reassign-task", exchange -> safeHandle(exchange, ManagerController::handleReassignTask));
        server.createContext("/edit-task", exchange -> safeHandle(exchange, ManagerController::handleEditTask));
        server.createContext("/delete-task", exchange -> safeHandle(exchange, ManagerController::handleDeleteTask));
        server.createContext("/generate-report", exchange -> safeHandle(exchange, ManagerController::handleGenerateReport));
        server.createContext("/logout", exchange -> safeHandle(exchange, WebServer::handleLogout));
        server.createContext("/import-task-csv", exchange -> safeHandle(exchange, ManagerController::handleImportTaskCsv));
        server.createContext("/import-roster-csv", exchange -> safeHandle(exchange, ManagerController::handleImportRosterCsv));
        server.createContext("/calendar-ui", exchange -> safeHandle(exchange, EmployeeController::handleCalendarUI));
        server.createContext("/notifications", exchange -> safeHandle(exchange, EmployeeController::handleNotifications));
        server.createContext("/calendar-data", exchange -> safeHandle(exchange, EmployeeController::handleCalendarData));
        server.createContext("/create-task-api", exchange -> safeHandle(exchange, ManagerController::handleCreateTaskApi));
        server.createContext("/availability", exchange -> safeHandle(exchange, ManagerController::handleAvailability));
        server.createContext("/employee-tasks", exchange -> safeHandle(exchange, ManagerController::handleEmployeeTasks));


        // ADMIN USER MANAGEMENT ROUTING PATHS (No duplicates!)
        server.createContext("/admin-users", exchange -> safeHandle(exchange, AdminController::handleUsers));
        server.createContext("/admin-add-user", exchange -> safeHandle(exchange, AdminController::handleCreateUser));
        server.createContext("/admin-edit-user", exchange -> safeHandle(exchange, AdminController::handleEditUser));
        server.createContext("/admin-deactivate-user", exchange -> safeHandle(exchange, AdminController::handleDeactivateUser));
        server.createContext("/admin-view-logs", exchange -> safeHandle(exchange, AdminController::handleViewAuditLogs));
        server.createContext("/admin/logs", exchange -> safeHandle(exchange, AdminController::handleDownloadLogs));
        server.createContext("/admin-sessions", exchange -> safeHandle(exchange, AdminController::handleSessions));
        server.createContext("/admin-kill-session", exchange -> safeHandle(exchange, AdminController::handleKillSession));
        server.createContext("/admin-settings", exchange -> safeHandle(exchange, AdminController::handleSettings));
        server.createContext("/admin-upload-logs", exchange -> safeHandle(exchange, ManagerController::handleViewUploadHistory));
        server.createContext("/admin-upload-errors", exchange -> safeHandle(exchange, ManagerController::handleViewUploadErrors));


        // New Endpoint for REST JSON API Integration
        server.createContext("/api/tasks", exchange -> safeHandle(exchange, TaskRestController::handleTasksApi));

        // CSV Template Downloads pathways
        server.createContext("/download-task-template", exchange -> safeHandle(exchange, ManagerController::handleDownloadTaskTemplate));
        server.createContext("/download-roster-template", exchange -> safeHandle(exchange, ManagerController::handleDownloadRosterTemplate));
        server.createContext("/operations-report", exchange -> safeHandle(exchange, OperationsReportController::handleOperationsReport));
        server.createContext("/operations-report-export", exchange -> safeHandle(exchange, OperationsReportController::handleOperationsReportExport));
        server.createContext("/operations-report-print", exchange -> safeHandle(exchange, OperationsReportController::handleOperationsReportPrint));

        server.setExecutor(null);
        server.start();

        // ─── CRITICAL SECURITY SCHEDULE: PRUNE EXPIRED SESSIONS EVERY 5 MINUTES ───
        scheduler.scheduleAtFixedRate(SecureSessionManager::pruneExpiredSessions, 1, 5, TimeUnit.MINUTES);

        CentralizedLogger.info(WebServer.class, "TaskRoster Lite enterprise web server successfully started on port 8080!");
    }

    public static String formatDisplayDateTime(LocalDateTime utcTime, User user) {
        if (utcTime == null || user == null) {
            return "";
        }
        return TimezoneUtil.convertUtcToTimezone(utcTime, user.getTimezone());
    }

    public static void handleHome(HttpExchange exchange) throws Exception {
        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
        } else {
            redirect(exchange, "/dashboard");
        }
    }

    public static void handleLogin(HttpExchange exchange) throws Exception {
        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            String html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <title>TaskRoster Lite - Login</title>
                        <style>
                            body {
                                margin: 0;
                                font-family: Arial, sans-serif;
                                background: #f4f6f9;
                                display: flex;
                                align-items: center;
                                justify-content: center;
                                height: 100vh;
                            }
                            .login-box {
                                background: white;
                                padding: 35px;
                                width: 360px;
                                border-radius: 12px;
                                box-shadow: 0 4px 20px rgba(0,0,0,0.1);
                            }
                            h2 {
                                margin-top: 0;
                                text-align: center;
                                color: #222;
                            }
                            input {
                                width: 100%;
                                padding: 12px;
                                margin: 10px 0;
                                border: 1px solid #ccc;
                                border-radius: 8px;
                                box-sizing: border-box;
                            }
                            button {
                                width: 100%;
                                padding: 12px;
                                background: #2563eb;
                                color: white;
                                border: none;
                                border-radius: 8px;
                                font-size: 16px;
                                cursor: pointer;
                            }
                            button:hover {
                                background: #1d4ed8;
                            }
                        </style>
                    </head>
                    <body>
                        <div class="login-box">
                            <h2>TaskRoster Lite Login</h2>
                            <form method="post" action="/login">
                                <input type="email" name="email" placeholder="Email" required>
                                <input type="password" name="password" placeholder="Password" required>
                                <button type="submit">Login</button>
                            </form>
                        </div>
                    </body>
                    </html>""";

            sendHtml(exchange, html);
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> form = parseForm(body);

            String email = form.getOrDefault("email", "").strip();

            String password = form.getOrDefault("password", "").strip();

            User user = userDAO.login(email, password);

            if (user != null) {
                String userAgent = exchange.getRequestHeaders().getFirst("User-Agent");
                if (userAgent == null) {
                    userAgent = "Unknown Browser / Client";
                }

                String sessionId = SecureSessionManager.createSession(user, userAgent);

                // ─── CRITICAL SECURITY UPGRADE: EXPLICITLY SECURE COOKIE TRANSMISSIONS (FLAW-02) ───
                String hostHeader = exchange.getRequestHeaders().getFirst("Host");
                boolean isLocalhost = hostHeader != null && (hostHeader.contains("localhost") || hostHeader.contains("127.0.0.1"));
                String secureAttribute = isLocalhost ? "" : "; Secure";

                String cookieVal = String.format("%s=%s; Path=/; HttpOnly; SameSite=Strict; Max-Age=3600%s",
                        SecureSessionManager.getCookieName(), sessionId, secureAttribute);

                exchange.getResponseHeaders().add("Set-Cookie", cookieVal);

                CentralizedLogger.info(WebServer.class, "Successful login audit: " + email);
                redirect(exchange, "/dashboard");
            } else {
                CentralizedLogger.warn(WebServer.class, "Failed login audit attempt for email: " + email);
                String html = """
                        <html>
                        <body style="font-family:Arial; padding:30px;">
                            <h2>Invalid email or password</h2>
                            <a href="/login">Try again</a>
                        </body>
                        </html>""";
                sendHtml(exchange, html);
            }
        }
    }

    public static void handleCalendar(HttpExchange exchange) throws Exception {
        if (ifNotLoggedInRedirect(exchange)) {
            return;
        }

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        String query = exchange.getRequestURI().getQuery();
        LocalDate fromDate = null;
        LocalDate toDate = null;

        String rangeType = "WEEK";
        String timezone = user.getTimezone();

        if (query != null) {
            Map<String, String> params = parseForm(query);

            if (params.get("range") != null && !params.get("range").isBlank()) {
                rangeType = params.get("range");
            }

            if (params.get("timezone") != null && !params.get("timezone").isBlank()) {
                timezone = params.get("timezone");
            }
            if (params.get("from") != null && !params.get("from").isBlank()) {
                fromDate = LocalDate.parse(params.get("from"));
            }

            if (params.get("to") != null && !params.get("to").isBlank()) {
                toDate = LocalDate.parse(params.get("to"));
            }
        }
        String fromValue = fromDate != null ? fromDate.toString() : "";
        String toValue = toDate != null ? toDate.toString() : "";

        String customDateInputs = "CUSTOM".equalsIgnoreCase(rangeType) ? """
        <label>From:</label>
        <input type="date" name="from" value="%s">

        <label>To:</label>
        <input type="date" name="to" value="%s">""".formatted(fromValue, toValue) : "";

        List<CalendarTask> tasks;

        if ("CUSTOM".equalsIgnoreCase(rangeType) && fromDate != null && toDate != null) {
            tasks = taskDAO.getCalendarTasksByUserAndRange(
                    user.getId(),
                    timezone,
                    fromDate,
                    toDate
            );
        } else {
            tasks = taskDAO.getCalendarTasksByUser(
                    user.getId(),
                    timezone,
                    rangeType
            );
        }

        StringBuilder rows = new StringBuilder();

        for (CalendarTask task : tasks) {
            rows.append("""
                <tr>
                    <td>%d</td>
                    <td>%s</td>
                    <td>%s</td>
                    <td>%s</td>
                    <td>%s</td>
                    <td>%s</td>
                </tr>""".formatted(
                    task.getTaskId(),
                    escape(task.getTaskName()),
                    escape(task.getPriority()),
                    escape(task.getStatus()),
                    escape(task.getStartTimeDisplay()),
                    escape(task.getEndTimeDisplay())
            ));
        }

        if (rows.isEmpty()) {
            rows.append("""
                <tr>
                    <td colspan="6">No tasks found for this calendar view.</td>
                </tr>""");
        }

        String content = """
            <h1>Calendar</h1>

                <div class="toolbar">
                           <form method="get" action="/calendar">
                               <label>View:</label>
                               <select name="range">
                                   <option value="DAY" %s>Day</option>
                                   <option value="WEEK" %s>Week</option>
                                   <option value="MONTH" %s>Month</option>
                                   <option value="CUSTOM" %s>Custom</option>
                               </select>
                               <label>Timezone:</label>
                               <select name="timezone">
                                   <option value="Asia/Kolkata" %s>Asia/Kolkata</option>
                                   <option value="UTC" %s>UTC</option>
                                   <option value="America/New_York" %s>America/New_York</option>
                                   <option value="Europe/London" %s>Europe/London</option>
                               </select>
                               %s
                               <button type="submit">Apply</button>
                           </form>
                       </div>

            <table>
                <thead>
                    <tr>
                        <th>Task ID</th>
                        <th>Task</th>
                        <th>Priority</th>
                        <th>Status</th>
                        <th>Start Time</th>
                        <th>End Time</th>
                    </tr>
                </thead>
                <tbody>
                    %s
                </tbody>
            </table>""".formatted(
                selected(rangeType, "DAY"),
                selected(rangeType, "WEEK"),
                selected(rangeType, "MONTH"),
                selected(rangeType, "CUSTOM"),
                selected(timezone, "Asia/Kolkata"),
                selected(timezone, "UTC"),
                selected(timezone, "America/New_York"),
                selected(timezone, "Europe/London"),
                customDateInputs,
                rows
        );

        sendHtml(exchange, layout("Calendar", content, user));
    }

    public static void handleLogout(HttpExchange exchange) throws Exception {
        SecureSessionManager.terminateSession(exchange);
        redirect(exchange, "/login");
    }

    @FunctionalInterface
    public interface ThrowingHandler {
        void handle(HttpExchange exchange) throws Exception;
    }

    public static void safeHandle(HttpExchange exchange, ThrowingHandler handler) {
        try {
            handler.handle(exchange);
        } catch (Exception e) {
            CentralizedLogger.error(WebServer.class, "Exception during HTTP execution dispatch", e);
            try {
                String html = """
                    <html>
                    <body style="font-family: Arial; padding: 30px;">
                        <h1>Unable to process request</h1>
                            <p>Please try again or contact your administrator.</p>
                            <a href="/dashboard">Return to dashboard</a>
                    </body>
                    </html>""";
                sendHtml(exchange, html);
            } catch (Exception ignored) {
            }
        }
    }

    public static String selected(String actual, String expected) {
        if (actual == null) {
            return "";
        }
        return actual.equalsIgnoreCase(expected) ? "selected" : "";
    }

    public static List<Integer> parseAssigneeIds(String input) {
        List<Integer> ids = new ArrayList<>();
        if (input == null || input.isBlank()) {
            return ids;
        }

        String[] parts = input.split(",");
        for (String part : parts) {
            if (!part.trim().isEmpty()) {
                ids.add(Integer.parseInt(part.trim()));
            }
        }
        return ids;
    }

    public static LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value);
        } catch (Exception ignored) {
            return LocalDate.parse(value, DateTimeFormatter.ofPattern("dd-MM-yyyy"));
        }
    }

    public static LocalDateTime parseDateTime(String value) {
        try {
            return LocalDateTime.parse(value);
        } catch (Exception ignored) {
            return LocalDateTime.parse(value, DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
        }
    }

    public static void handleDashboardRouter(HttpExchange exchange) throws Exception {
        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            AdminController.handleDashboard(exchange);
        } else if ("MANAGER".equalsIgnoreCase(user.getRole())) {
            ManagerDashboardController.handleDashboard(exchange);
        } else {
            EmployeeController.handleDashboard(exchange);
        }
    }

    public static List<Integer> parseRepeatedIds(String body, String fieldName) {
        List<Integer> ids = new ArrayList<>();
        if (body == null || body.isBlank()) {
            return ids;
        }

        String[] pairs = body.split("&");
        for (String pair : pairs) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";

            if (fieldName.equals(key) && !value.isBlank()) {
                ids.add(Integer.parseInt(value));
            }
        }
        return ids;
    }
}
