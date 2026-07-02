package com.roaster;

import com.sun.net.httpserver.HttpExchange;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import static com.roaster.WebServer.*;
import com.roaster.manager.ManagerDashboard;
import com.roaster.manager.ManagerDashboardBuilder;
import com.roaster.manager.ManagerDashboardService;

/**
 * Thread-safe Enterprise Manager Controller.
 * Overhauled with a collapsible, SaaS-style staff allocation selector,
 * robust file imports, and automated schedule recurrence generation.
 */
@SuppressWarnings("unused")
public class ManagerController extends BaseController {
    private static final ManagerDashboardService managerDashboardService = new ManagerDashboardService();

    public static void handleCreateTask(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            List<User> employees = userDAO.getAllActiveEmployees();
            List<Task> existingTasks = taskDAO.getAllTasks();

            StringBuilder employeeOptions = new StringBuilder();
            for (User employee : employees) {
                employeeOptions.append("""
                        <label class="staff-item" style="display:flex; align-items:center; gap:10px; margin-bottom:12px; cursor:pointer; padding: 6px 8px; border-radius: 6px; transition: background 0.15s;">
                            <input type="checkbox" name="assigneeIds" value="%d" style="width:18px; height:18px;">
                            <span style="font-weight:600; font-size:14px;">%s</span>
                            <span style="color: var(--text-secondary); font-size:12px;">(%s)</span>
                        </label>""".formatted(employee.getId(), escape(employee.getName()), escape(employee.getEmail())));
            }

            StringBuilder dependencyOptions = new StringBuilder("<option value=''>No Dependency (None)</option>");
            for (Task t : existingTasks) {
                dependencyOptions.append("<option value='%d'>#TSK-%d: %s</option>".formatted(t.getId(), t.getId(), escape(t.getTaskName())));
            }

            String content = """
                    <div style="margin-bottom: 24px;">
                        <span style="font-size: 12px; font-weight: 700; color: var(--accent-blue); text-transform: uppercase; letter-spacing: 1px;">Operations Scheduler</span>
                        <h1 style="margin: 4px 0 0 0; font-size: 32px; font-weight: 800;">Create Operational Task</h1>
                        <p style="color: var(--text-secondary); margin: 6px 0 0 0;">Publish tasks, configure parent dependencies, and allocate rostered staff.</p>
                    </div>
                    
                    <div class="card" style="max-width:1150px; padding:32px;">
                        <form method="post" action="/create-task">
                            <div class="cards" style="grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap:40px; margin-bottom:0;">
                    
                                <!-- SECTION 1 -->
                                <div>
                                    <h3 style="margin-top:0; font-size:16px; font-weight:800; border-bottom:1px solid var(--border-color); padding-bottom:10px; margin-bottom:20px;">Section 1: General Details</h3>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Task Name Summary</label>
                                    <input type="text" name="taskName" placeholder="E.g., End of day cash reconciliation" style="width:100%%; margin-bottom:20px;" required>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Instructions & description</label>
                                    <textarea name="description" rows="5" placeholder="Provide clear, step-by-step instructions for the assigned team..." style="width:100%%; margin-bottom:20px; font-family:inherit; resize:vertical;"></textarea>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Classification Type</label>
                                    <select name="taskType" style="width:100%%; margin-bottom:20px;">
                                        <option value="GENERAL">General Operational Task</option>
                                        <option value="DAILY">Daily Checklist</option>
                                        <option value="AUDIT">Compliance Audit</option>
                                        <option value="CRITICAL">Critical Incident Response</option>
                                    </select>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Priority Level</label>
                                    <select name="priority" style="width:100%%;">
                                        <option value="LOW">Low</option>
                                        <option value="MEDIUM" selected>Medium</option>
                                        <option value="HIGH">High</option>
                                        <option value="CRITICAL">Critical Severity</option>
                                    </select>
                                </div>
                    
                                <!-- SECTION 2 -->
                                <div>
                                    <h3 style="margin-top:0; font-size:16px; font-weight:800; border-bottom:1px solid var(--border-color); padding-bottom:10px; margin-bottom:20px;">Section 2: Timing & Scope</h3>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Start Date Time Context</label>
                                    <input type="datetime-local" name="startDateTime" style="width:100%%; margin-bottom:20px;" required>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">End Date Time Context</label>
                                    <input type="datetime-local" name="endDateTime" style="width:100%%; margin-bottom:20px;" required>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Timezone Scope</label>
                                    <select name="timezone" style="width:100%%; margin-bottom:20px;">
                                        <option value="Asia/Kolkata" selected>Asia/Kolkata (IST)</option>
                                        <option value="UTC">UTC / GMT</option>
                                        <option value="America/New_York">America/New_York (EST)</option>
                                        <option value="Europe/London">Europe/London (BST)</option>
                                    </select>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Parent Task Dependency</label>
                                    <p style="color: var(--text-secondary); font-size:11px; margin:0 0 8px 0;">Requires selected task to be fully completed before this task can be checked off.</p>
                                    <select name="dependsOnTaskId" style="width:100%%;">
                                        %s
                                    </select>
                                </div>
                    
                                <!-- SECTION 3: IMMERSIVE COLLAPSIBLE STAFF ALLOCATION -->
                                <div>
                                    <h3 style="margin-top:0; font-size:16px; font-weight:800; border-bottom:1px solid var(--border-color); padding-bottom:10px; margin-bottom:15px;">Section 3: Staff Allocation</h3>
                    
                                    <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:12px;">
                                        <span id="selectedCount" style="font-size:12px; font-weight:700; color:var(--accent-blue);">Selected: 0 staff</span>
                                        <label style="font-size:11px; font-weight:600; display:flex; align-items:center; gap:4px; margin:0; cursor:pointer;">
                                            <input type="checkbox" id="showSelectedOnly" style="width:14px; height:14px;"> Show Selected Only
                                        </label>
                                    </div>
                    
                                    <input type="text" id="staffSearch" placeholder="🔍 Search employees by name or email..." style="width:100%%; margin-bottom:12px; font-size:13px;">
                    
                                    <div id="staffContainer" style="background: rgba(0,0,0,0.02); border:1px solid var(--border-color); border-radius:12px; padding:12px; max-height:250px; overflow-y:auto; box-sizing:border-box;">
                                        <!-- Dynamic Loader/Placeholder -->
                                        <div id="staffPlaceholder" style="text-align:center; padding: 30px; color: var(--text-secondary); font-size:13px; font-weight:600;">
                                            Type in the search box above to allocate staff...
                                        </div>
                                        %s
                                    </div>
                                </div>
                    
                                <!-- SECTION 4: RECURRENCE SCHEDULE -->
                                <div style="grid-column: 1 / -1; margin-top: 30px; border-top: 1px solid var(--border-color); padding-top: 20px;">
                                    <h3 style="margin-top:0; font-size:16px; font-weight:800; padding-bottom:10px; margin-bottom:15px; border-bottom:1px solid var(--border-color);">Section 4: Optional Recurrence Pattern</h3>
                                    <div style="display:flex; gap:30px; flex-wrap:wrap; align-items:start;">
                                        <div>
                                            <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Recurrence Frequency</label>
                                            <select id="recurrenceType" name="recurrenceType" style="width:240px;">
                                                <option value="NONE" selected>One-time Task (No Recurrence)</option>
                                                <option value="DAILY">Daily Recurrence</option>
                                                <option value="WEEKLY">Weekly Recurrence</option>
                                                <option value="MONTHLY">Monthly Recurrence</option>
                                            </select>
                                        </div>
                    
                                        <div id="intervalGroup" style="display:none;">
                                            <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Repeat Interval</label>
                                            <div style="display:flex; align-items:center; gap:8px;">
                                                <span style="font-size:13px; color:var(--text-secondary);">Every</span>
                                                <input type="number" name="recurrenceInterval" value="1" min="1" style="width:80px;">
                                                <span id="intervalUnit" style="font-size:13px; color:var(--text-secondary);">Day(s)</span>
                                            </div>
                                        </div>
                    
                                        <div id="weeklyDaysGroup" style="display:none; max-width: 420px;">
                                            <label style="font-weight:600; display:block; margin-bottom:8px; font-size:13px;">Repeat on Weekdays</label>
                                            <div style="display:flex; gap:10px; flex-wrap:wrap;">
                                                <label style="display:flex; align-items:center; gap:4px; font-size:13px; cursor:pointer;"><input type="checkbox" name="weeklyDays" value="MON"> Mon</label>
                                                <label style="display:flex; align-items:center; gap:4px; font-size:13px; cursor:pointer;"><input type="checkbox" name="weeklyDays" value="TUE"> Tue</label>
                                                <label style="display:flex; align-items:center; gap:4px; font-size:13px; cursor:pointer;"><input type="checkbox" name="weeklyDays" value="WED"> Wed</label>
                                                <label style="display:flex; align-items:center; gap:4px; font-size:13px; cursor:pointer;"><input type="checkbox" name="weeklyDays" value="THU"> Thu</label>
                                                <label style="display:flex; align-items:center; gap:4px; font-size:13px; cursor:pointer;"><input type="checkbox" name="weeklyDays" value="FRI"> Fri</label>
                                                <label style="display:flex; align-items:center; gap:4px; font-size:13px; cursor:pointer;"><input type="checkbox" name="weeklyDays" value="SAT"> Sat</label>
                                                <label style="display:flex; align-items:center; gap:4px; font-size:13px; cursor:pointer;"><input type="checkbox" name="weeklyDays" value="SUN"> Sun</label>
                                            </div>
                                        </div>
                    
                                        <div id="recurrenceEndGroup" style="display:none;">
                                            <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">End Recurrence Date</label>
                                            <input type="date" name="recurrenceEndDate" style="width:180px;">
                                        </div>
                                    </div>
                                </div>
                    
                            </div>
                    
                            <br><hr style="border:0; border-top:1px solid var(--border-color); margin-bottom:24px;"><br>
                    
                            <div style="display:flex; gap:12px;">
                                <button type="submit">Publish & Schedule Task</button>
                                <a href="/team-tasks">
                                    <button type="button" style="background: var(--text-secondary);">Cancel</button>
                                </a>
                            </div>
                        </form>
                    </div>
                    
                    <!-- Live Client-Side Filter Engine -->
                    <script>
                        (function() {
                            const searchInput = document.getElementById('staffSearch');
                            const showSelectedCheckbox = document.getElementById('showSelectedOnly');
                            const container = document.getElementById('staffContainer');
                            const items = container.querySelectorAll('.staff-item');
                            const countBadge = document.getElementById('selectedCount');
                            const placeholder = document.getElementById('staffPlaceholder');
                    
                            // Hover effect for labels
                            items.forEach(item => {
                                item.addEventListener('mouseenter', () => item.style.background = 'rgba(0,0,0,0.04)');
                                item.addEventListener('mouseleave', () => item.style.background = 'transparent');
                            });
                    
                            function applyFilters() {
                                const query = searchInput.value.toLowerCase().trim();
                                const showSelectedOnly = showSelectedCheckbox.checked;
                    
                                let visibleCount = 0;
                    
                                items.forEach(item => {
                                    const text = item.textContent.toLowerCase();
                                    const isChecked = item.querySelector('input[type="checkbox"]').checked;
                    
                                    // Rule: Show if it matches search OR if it is already checked (keeps selected items visible)
                                    const matchesSearch = query.length > 0 && text.includes(query);
                                    const matchesSelectedOnly = showSelectedOnly && isChecked;
                    
                                    const shouldShow = matchesSearch || matchesSelectedOnly || (query.length === 0 && !showSelectedOnly && isChecked);
                    
                                    if (shouldShow) {
                                        item.style.display = 'flex';
                                        visibleCount++;
                                    } else {
                                        item.style.display = 'none';
                                    }
                                });
                    
                                // Toggle placeholder if no elements are visible
                                if (visibleCount === 0) {
                                    placeholder.style.display = 'block';
                                } else {
                                    placeholder.style.display = 'none';
                                }
                            }
                    
                            searchInput.addEventListener('input', applyFilters);
                            showSelectedCheckbox.addEventListener('change', applyFilters);
                    
                            container.addEventListener('change', () => {
                                const checkedCount = container.querySelectorAll('input[type="checkbox"]:checked').length;
                                countBadge.textContent = "Selected: " + checkedCount + " staff";
                                applyFilters();
                            });
                    
                            // Run on load to hide all unselected employees by default
                            applyFilters();
                    
                            // Dynamic Recurrence Fields Toggles
                            const recType = document.getElementById('recurrenceType');
                            const intervalGroup = document.getElementById('intervalGroup');
                            const intervalUnit = document.getElementById('intervalUnit');
                            const weeklyDaysGroup = document.getElementById('weeklyDaysGroup');
                            const recEndGroup = document.getElementById('recurrenceEndGroup');
                    
                            recType.addEventListener('change', function() {
                                const val = this.value;
                                if (val === 'NONE') {
                                    intervalGroup.style.display = 'none';
                                    weeklyDaysGroup.style.display = 'none';
                                    recEndGroup.style.display = 'none';
                                } else {
                                    intervalGroup.style.display = 'block';
                                    recEndGroup.style.display = 'block';
                                    if (val === 'DAILY') {
                                        intervalUnit.textContent = 'Day(s)';
                                        weeklyDaysGroup.style.display = 'none';
                                    } else if (val === 'WEEKLY') {
                                        intervalUnit.textContent = 'Week(s)';
                                        weeklyDaysGroup.style.display = 'block';
                                    } else if (val === 'MONTHLY') {
                                        intervalUnit.textContent = 'Month(s)';
                                        weeklyDaysGroup.style.display = 'none';
                                    }
                                }
                            });
                        })();
                    </script>""".formatted(dependencyOptions, employeeOptions);

            sendHtml(exchange, layout("Create Task", content, user));
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> form = parseForm(body);

            int teamId = 1;
            String taskName = form.get("taskName");
            String description = form.getOrDefault("description", "");
            String taskType = form.getOrDefault("taskType", "GENERAL");
            String priority = form.getOrDefault("priority", "MEDIUM").toUpperCase();

            LocalDateTime startDateTime = LocalDateTime.parse(form.get("startDateTime"));
            LocalDateTime endDateTime = LocalDateTime.parse(form.get("endDateTime"));

            ValidationResult result;

            result =
                    ValidationUtil.validateTaskName(taskName);

            if (!result.isValid()) {

                showValidationError(exchange, user, "Validation Error", result.getMessage(), "/create-task");
                return;
            }

            result =
                    ValidationUtil.validateDescription(description);

            if (!result.isValid()) {

                showValidationError(exchange, user, "Validation Error", result.getMessage(), "/create-task");

                return;
            }

            result =
                    ValidationUtil.validateDateRange(startDateTime, endDateTime);

            if (!result.isValid()) {

                showValidationError(exchange, user, "Validation Error", result.getMessage(), "/create-task");

                return;
            }

            String timezone = form.getOrDefault("timezone", "Asia/Kolkata");
            List<Integer> assigneeIds = parseRepeatedIds(body, "assigneeIds");
            boolean duplicateTask = taskDAO.taskAlreadyExists(taskName, TimezoneUtil.convertLocalToUtc(startDateTime, timezone));

            result = ValidationUtil.validateDuplicateTask(duplicateTask);

            if (!result.isValid()) {

                showValidationError(exchange, user, "Duplicate Task", result.getMessage(), "/create-task");

                return;
            }
            result = ValidationUtil.validatePriority(priority);

            if (!result.isValid()) {

                showValidationError(exchange, user, "Validation Error", result.getMessage(), "/create-task");

                return;
            }

            result = ValidationUtil.validateAssignees(assigneeIds);

            if (!result.isValid()) {

                showValidationError(exchange, user, "Validation Error", result.getMessage(), "/create-task");

                return;
            }

            // ─── PARSE NEW RECURRENCE SCHEDULE PARAMETERS ───
            String recurrenceType = form.getOrDefault("recurrenceType", "NONE");
            int recurrenceInterval = 1;
            try {
                recurrenceInterval = Integer.parseInt(form.getOrDefault("recurrenceInterval", "1"));
            } catch (Exception ignored) {
            }

            recurrenceInterval = Math.max(1, recurrenceInterval);

            String recEndStr = form.get("recurrenceEndDate");
            LocalDate recurrenceEndDate = null;
            if (recEndStr != null && !recEndStr.isBlank()) {
                try {
                    recurrenceEndDate = LocalDate.parse(recEndStr);
                } catch (Exception ignored) {
                }
            }

            List<String> weeklyDays = parseRepeatedStrings(body, "weeklyDays");

            // Calculate dates sequence
            List<LocalDateTime[]> occurrences = calculateRecurrences(
                    startDateTime,
                    endDateTime,
                    recurrenceType,
                    recurrenceInterval,
                    recurrenceEndDate,
                    weeklyDays
            );

            int lastTaskId = 0;
            int totalCreated = 0;

            // Loop and instantiate each task occurrence separately
            for (LocalDateTime[] occurrence : occurrences) {
                int taskId = taskDAO.createTaskWithAssignments(
                        taskName,
                        description,
                        taskType,
                        priority,
                        occurrence[0], // calculated start datetime
                        occurrence[1], // calculated end datetime
                        timezone,
                        user.getId(),
                        teamId,
                        assigneeIds
                );
                if (taskId > 0) {
                    totalCreated++;
                    lastTaskId = taskId;

                    // Establish parent dependencies for the original first task occurrence
                    if (totalCreated == 1) {
                        String depIdStr = form.get("dependsOnTaskId");
                        if (depIdStr != null && !depIdStr.isBlank()) {
                            try {
                                int dependsOnTaskId = Integer.parseInt(depIdStr);
                                taskDAO.createTaskDependency(taskId, dependsOnTaskId);
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }
            }

            if (totalCreated > 0) {
                CentralizedLogger.info(ManagerController.class,
                        "Successfully created " + totalCreated + " recurring task instances.");
                redirect(exchange, "/team-tasks");
            } else {
                sendHtml(exchange, layout("Error", "<h1>Task Creation Failed</h1><p>DB insert error.</p>", user));
            }
        }
    }

    /**
     * Calculates the series of start and end times for each recurrence occurrence.
     * Maps to standard ISO local timelines up to the specified end date boundary.
     */
    private static List<LocalDateTime[]> calculateRecurrences(
            LocalDateTime start,
            LocalDateTime end,
            String recType,
            int interval,
            LocalDate recEndDate,
            List<String> weeklyDays
    ) {
        List<LocalDateTime[]> occurrences = new ArrayList<>();
        occurrences.add(new LocalDateTime[]{start, end}); // Base/First occurrence is always added
        interval = Math.max(1, interval);

        if ("NONE".equalsIgnoreCase(recType) || recEndDate == null) {
            return occurrences;
        }

        java.time.Duration duration = java.time.Duration.between(start, end);
        LocalDateTime maxEnd = start.plusYears(1); // Enterprise Safety Cap: maximum 1 year of recurrences
        LocalDateTime actualEnd = recEndDate.atTime(23, 59, 59);
        if (actualEnd.isAfter(maxEnd)) {
            actualEnd = maxEnd;
        }

        if ("DAILY".equalsIgnoreCase(recType)) {
            LocalDateTime currentStart = start.plusDays(interval);
            while (!currentStart.isAfter(actualEnd)) {
                occurrences.add(new LocalDateTime[]{currentStart, currentStart.plus(duration)});
                currentStart = currentStart.plusDays(interval);
            }
        } else if ("WEEKLY".equalsIgnoreCase(recType)) {
            List<java.time.DayOfWeek> days = new ArrayList<>();
            if (weeklyDays == null || weeklyDays.isEmpty()) {
                days.add(start.getDayOfWeek()); // Default fallback: repeat on the same weekday as start
            } else {
                for (String d : weeklyDays) {
                    days.add(switch (d.toUpperCase()) {
                        case "MON" -> java.time.DayOfWeek.MONDAY;
                        case "TUE" -> java.time.DayOfWeek.TUESDAY;
                        case "WED" -> java.time.DayOfWeek.WEDNESDAY;
                        case "THU" -> java.time.DayOfWeek.THURSDAY;
                        case "FRI" -> java.time.DayOfWeek.FRIDAY;
                        case "SAT" -> java.time.DayOfWeek.SATURDAY;
                        default -> java.time.DayOfWeek.SUNDAY;
                    });
                }
            }

            LocalDate tempDate = start.toLocalDate().plusDays(1);
            LocalDate endDateLimit = actualEnd.toLocalDate();

            while (!tempDate.isAfter(endDateLimit)) {
                if (days.contains(tempDate.getDayOfWeek())) {
                    // Check if this date falls within the correct interval frequency week
                    long weeksBetween = java.time.temporal.ChronoUnit.DAYS.between(start.toLocalDate(), tempDate) / 7;
                    if (weeksBetween % interval == 0) {
                        LocalDateTime occStart = tempDate.atTime(start.toLocalTime());
                        occurrences.add(new LocalDateTime[]{occStart, occStart.plus(duration)});
                    }
                }
                tempDate = tempDate.plusDays(1);
            }
        } else if ("MONTHLY".equalsIgnoreCase(recType)) {
            int targetDay = start.getDayOfMonth();
            LocalDateTime currentStart = start.plusMonths(interval);
            while (!currentStart.isAfter(actualEnd)) {
                // Safeguard against shorter months (e.g. Feb 30 gets clamped to Feb 28 or 29)
                int lengthOfMonth = currentStart.toLocalDate().lengthOfMonth();
                int dayToUse = Math.min(targetDay, lengthOfMonth);
                LocalDateTime occStart = LocalDateTime.of(
                        currentStart.getYear(),
                        currentStart.getMonthValue(),
                        dayToUse,
                        start.getHour(),
                        start.getMinute()
                );
                if (!occStart.isAfter(actualEnd)) {
                    occurrences.add(new LocalDateTime[]{occStart, occStart.plus(duration)});
                }
                currentStart = currentStart.plusMonths(interval);
            }
        }

        return occurrences;
    }

    public static void handleDashboard(HttpExchange exchange) throws Exception {

        if (ifNotManagerOrAdminRedirect(exchange)) {
            return;
        }

        User user = SecureSessionManager.getSessionUser(exchange);

        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        ManagerDashboard dashboard =
                managerDashboardService.getDashboard();

        String content =
                ManagerDashboardBuilder.build(
                        user,
                        dashboard
                );

        CentralizedLogger.info(
                ManagerController.class,
                "Manager Operations Center opened by: "
                        + user.getEmail()
        );

        sendHtml(
                exchange,
                layout(
                        "Manager Operations Center",
                        content,
                        user
                )
        );

    }

    public static void handleCreateTaskApi(HttpExchange exchange) throws Exception {
        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            String jsonError = "{\"error\": \"Unauthenticated session context. Please log in.\"}";
            byte[] bytes = jsonError.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(401, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
            return;
        }

        if (!"MANAGER".equalsIgnoreCase(user.getRole()) && !"ADMIN".equalsIgnoreCase(user.getRole())) {
            String jsonError = "{\"error\": \"Forbidden - Manager access authorization required.\"}";
            byte[] bytes = jsonError.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(403, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }

        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String taskName = body.split("\"taskName\":\"")[1].split("\"")[0];
        String start = body.split("\"start\":\"")[1].split("\"")[0];
        String end = body.split("\"end\":\"")[1].split("\"")[0];
        String priority = "MEDIUM";

        if (body.contains("\"priority\":\"")) {
            priority = body.split("\"priority\":\"")[1].split("\"")[0];
        }

        if (start.length() == 10) {
            start = start + "T09:00:00";
        }
        if (end.length() == 10) {
            end = end + "T11:00:00";
        }

        LocalDateTime startTime = LocalDateTime.parse(start);
        LocalDateTime endTime = LocalDateTime.parse(end);

        taskDAO.createTaskWithAssignments(taskName, "", "GENERAL", priority, startTime, endTime, user.getTimezone(), user.getId(), 1, List.of(user.getId()));
        exchange.sendResponseHeaders(200, -1);
    }

    public static void handleUpload(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        String content = """
                <h1>Roster & Tasks Management</h1>
                <p style="color: var(--text-secondary); margin-bottom: 30px;">
                     Import bulk task schedules and roster shift availability using standardized CSV templates.
                </p>
                <div class="cards">
                    <!-- Task CSV Card -->
                    <div class="card">
                        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom: 16px;">
                            <h3 style="margin:0;">Import Task CSV</h3>
                            <a href="/download-task-template">
                                <button type="button" style="background: transparent; color: var(--accent-blue); border: 1px solid var(--accent-blue); padding: 6px 12px; font-size:12px;">
                                    📥 Download Template
                                </button>
                            </a>
                        </div>
                        <p style="color: var(--text-secondary); margin-bottom:16px; font-size:14px; line-height: 1.5;">
                            Upload task details and assign them to employees in bulk. Use the template to ensure fields align.
                        </p>
                        <div style="background: var(--bg-body); border:1px solid var(--border-color); border-radius:12px; padding:12px; margin-bottom:16px; font-size:12px; line-height: 1.6;">
                            <strong>Formatting Guidelines:</strong><br>
                            • <strong>StartDateTime / EndDateTime:</strong> Use format <code>yyyy-MM-dd HH:mm</code><br>
                            • <strong>Priority:</strong> LOW, MEDIUM, HIGH, or CRITICAL<br>
                            • <strong>AssigneeIds:</strong> Separate multiple user IDs with a pipe (e.g. <code>1|2</code>)
                        </div>
                
                        <form method="post" action="/import-task-csv" enctype="multipart/form-data">
                            <label style="font-weight:600; font-size:13px; display:block; margin-bottom:6px;">Select Task CSV File</label>
                            <input type="file" name="csvFile" accept=".csv" required style="width:100%%; margin-bottom:16px;"><br>
                            <label style="font-weight:600; font-size:13px; display:block; margin-bottom:6px;">Target Team ID</label>
                            <input type="number" name="teamId" value="1" required style="width:100px; margin-bottom:20px;"><br>
                            <button type="submit" style="width: 100%%;">Upload and Import Tasks</button>
                        </form>
                    </div>
                
                    <!-- Roster CSV Card -->
                    <div class="card">
                        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom: 16px;">
                            <h3 style="margin:0;">Import Roster CSV</h3>
                            <a href="/download-roster-template">
                                <button type="button" style="background: transparent; color: var(--accent-blue); border: 1px solid var(--accent-blue); padding: 6px 12px; font-size:12px;">
                                    📥 Download Template
                                </button>
                            </a>
                        </div>
                        <p style="color: var(--text-secondary); margin-bottom:16px; font-size:14px; line-height: 1.5;">
                            Upload employee shift availability. The system will automatically map shifts to tasks based on timestamps.
                        </p>
                        <div style="background: var(--bg-body); border:1px solid var(--border-color); border-radius:12px; padding:12px; margin-bottom:16px; font-size:12px; line-height: 1.6;">
                            <strong>Formatting Guidelines:</strong><br>
                            • Supports uploading the horizontal monthly team schedule spreadsheet directly.<br>
                            • Relational employee names are mapped directly to system profiles automatically.
                        </div>
                
                        <form method="post" action="/import-roster-csv" enctype="multipart/form-data">
                            <label style="font-weight:600; font-size:13px; display:block; margin-bottom:6px;">Select Roster CSV File</label>
                            <input type="file" name="csvFile" accept=".csv" required style="width:100%%; margin-bottom:44px;"><br>
                            <button type="submit" style="width: 100%%;">Upload and Import Roster</button>
                        </form>
                    </div>
                </div>""";

        sendHtml(exchange, layout("Upload", content, user));
    }

    public static void handleImportTaskCsv(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            redirect(exchange, "/upload");
            return;
        }

        Map<String, String> form = parseMultipartForm(exchange);
        String csvContent = form.get("csvFile");
        int teamId = 1;
        try {
            teamId = Integer.parseInt(form.getOrDefault("teamId", "1"));
        } catch (Exception ignored) {
        }

        int successCount = 0;
        int failedCount = 0;

        List<String> lines = (csvContent != null && !csvContent.isBlank()) ? csvContent.lines().toList() : List.of();
        int totalRows = Math.max(0, lines.size() - 1);

        int uploadId = uploadDAO.createUploadRecord(user.getId(), "tasks_import.csv", "TASK_UPLOAD", "PENDING", totalRows, 0, 0);
        if (lines.isEmpty()) {uploadDAO.updateUploadStatus(uploadId, "TASK_UPLOAD", "FAILED", 0, 1);
            uploadDAO.logRowError(uploadId, "TASK_UPLOAD", 1, "Uploaded task CSV is empty.");
            redirect(exchange, "/admin-upload-logs");
            return;
        }
        String[] headers = lines.getFirst().split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
        ValidationResult headerValidation = ValidationUtil.validateTaskCsvHeader(headers);

        if (!headerValidation.isValid()) {
            uploadDAO.updateUploadStatus(uploadId, "TASK_UPLOAD", "FAILED", 0, 1);
            uploadDAO.logRowError(uploadId, "TASK_UPLOAD", 1, headerValidation.getMessage());
            redirect(exchange, "/admin-upload-logs");
            return;
        }
        if (lines.size() == 1) {
            uploadDAO.updateUploadStatus(uploadId, "TASK_UPLOAD", "FAILED", 0, 1);
            uploadDAO.logRowError(uploadId, "TASK_UPLOAD", 1, "CSV has headers but no task rows.");
            redirect(exchange, "/admin-upload-logs");
            return;
        }
        HashSet<String> importedTaskKeys = new HashSet<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.trim().isBlank()) {
                continue;
            }
            try {
                String[] columns = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
                boolean allColumnsEmpty = true;
                for (String column : columns) {
                    if (!column.replace("\"", "")
                            .trim()
                            .isBlank()) {
                        allColumnsEmpty = false;
                        break;
                    }
                }
                if (allColumnsEmpty) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, "CSV row contains only empty values.");
                    continue;
                }
                ValidationResult result = ValidationUtil.validateCsvColumnCount(columns.length, 8);
                if (!result.isValid()) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, result.getMessage());
                    continue;
                }
                String taskName = columns[0].replace("\"", "").trim();
                String description = columns[1].replace("\"", "").trim();
                String taskType = columns[2].replace("\"", "").trim();
                String priority = columns[3].replace("\"", "").trim().toUpperCase();
                String startText = columns[4].replace("\"", "").trim();
                String endText = columns[5].replace("\"", "").trim();

                result = ValidationUtil.validateCsvDate(startText);

                if (!result.isValid()) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, "Start Date: " + result.getMessage());
                    continue;
                }
                result = ValidationUtil.validateCsvDate(endText);

                if (!result.isValid()) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, "End Date: " + result.getMessage());
                    continue;
                }
                LocalDateTime startDateTime = parseDateTime(startText);
                LocalDateTime endDateTime = parseDateTime(endText);
                result = ValidationUtil.validateDateRange(startDateTime, endDateTime);
                if (!result.isValid()) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, result.getMessage());
                    continue;
                }
                String timezone = columns[6].replace("\"", "").trim();

                List<Integer> assigneeIds = parseAssigneeIds(columns[7].replace("\"", "").trim().replace("|", ","));
                result = ValidationUtil.validateTaskName(taskName);
                if (!result.isValid()) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, result.getMessage());
                    continue;
                }
                result = ValidationUtil.validateTaskType(taskType);
                if (!result.isValid()) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, result.getMessage());
                    continue;
                }

                result = ValidationUtil.validatePriority(priority);

                if (!result.isValid()) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, result.getMessage());
                    continue;
                }

                result = ValidationUtil.validateCsvTimezone(timezone);

                if (!result.isValid()) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, result.getMessage());
                    continue;
                }
                result = ValidationUtil.validateEmployeeIds(assigneeIds);

                if (!result.isValid()) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, result.getMessage());
                    continue;
                }
                String taskKey = taskName.trim().toLowerCase() + "|" + teamId + "|" + TimezoneUtil.convertLocalToUtc(startDateTime, timezone);

                if (importedTaskKeys.contains(taskKey)) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, "Duplicate task found within the uploaded CSV.");
                    continue;
                }
                importedTaskKeys.add(taskKey);
                boolean duplicateTask = taskDAO.taskAlreadyExists(taskName, TimezoneUtil.convertLocalToUtc(startDateTime, timezone));
                if (duplicateTask) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, "Task \"" + taskName + "\" already exists for the selected start time.");
                    continue;
                }
                int taskId = taskDAO.createTaskWithAssignments(taskName, description, taskType, priority, startDateTime, endDateTime, timezone, user.getId(), teamId, assigneeIds);
                if (taskId > 0) {
                    successCount++;
                } else {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, "Database rejected task creation.");
                }
            } catch (Exception e) {
                failedCount++;
                uploadDAO.logRowError(uploadId, "TASK_UPLOAD", i + 1, "Failed: " + e.getMessage());
            }
        }
        String finalStatus = (failedCount == 0) ? "SUCCESS" : (successCount == 0 ? "FAILED" : "PARTIAL_SUCCESS");
        uploadDAO.updateUploadStatus(uploadId, "TASK_UPLOAD", finalStatus, successCount, failedCount);
        redirect(exchange, "/admin-upload-logs");
    }

    public static void handleImportRosterCsv(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            redirect(exchange, "/upload");
            return;
        }

        Map<String, String> form = parseMultipartForm(exchange);
        String csvContent = form.get("csvFile");

        int successCount = 0;
        int failedCount = 0;
        int totalDaysCreated = 0;

        List<String> lines = (csvContent != null && !csvContent.isBlank()) ? csvContent.lines().toList() : List.of();

        int uploadId = uploadDAO.createUploadRecord(user.getId(), "roster_import.csv", "ROSTER_UPLOAD", "PENDING", lines.size() - 1, 0, 0);

        if (lines.size() <= 1) {
            uploadDAO.updateUploadStatus(uploadId, "ROSTER_UPLOAD", "FAILED", 0, 0);
            redirect(exchange, "/admin-upload-logs");
            return;
        }

        try {
            // FIX: Replaced lines.getFirst() with lines.get(0) to enable robust compilation on standard JDK 11 & 17 runtimes
            String headerLine = lines.getFirst();
            String[] headers = headerLine.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");

            List<LocalDate> parsedDates = new ArrayList<>();
            for (int col = 1; col < headers.length; col++) {
                LocalDate date = parseHeaderDate(headers[col]);
                parsedDates.add(date);
            }

            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.trim().isEmpty()) continue;

                String[] columns = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
                if (columns.length < 2) continue;

                String employeeName = columns[0].replace("\"", "").trim();
                if (employeeName.isBlank() || "Morning".equalsIgnoreCase(employeeName) || "General".equalsIgnoreCase(employeeName) || "Evening".equalsIgnoreCase(employeeName)) {
                    continue;
                }

                int targetUserId = getUserIdByName(employeeName);
                if (targetUserId == 0) {
                    failedCount++;
                    uploadDAO.logRowError(uploadId, "ROSTER_UPLOAD", i + 1, "Failed: Employee '" + employeeName + "' is not registered in the system.");
                    continue;
                }

                for (int col = 1; col < columns.length; col++) {
                    int dateIndex = col - 1;
                    if (dateIndex >= parsedDates.size()) break;

                    LocalDate shiftDate = parsedDates.get(dateIndex);
                    if (shiftDate == null) continue;

                    String shiftCode = columns[col].replace("\"", "").trim();
                    if (shiftCode.isBlank() || "N/A".equalsIgnoreCase(shiftCode)) continue;

                    String status = "AVAILABLE";
                    LocalTime startTime;
                    LocalTime endTime;

                    if ("Morning".equalsIgnoreCase(shiftCode)) {
                        startTime = LocalTime.of(6, 0);
                        endTime = LocalTime.of(14, 0);
                    } else if ("Evening".equalsIgnoreCase(shiftCode)) {
                        startTime = LocalTime.of(14, 0);
                        endTime = LocalTime.of(22, 0);
                    } else if ("General".equalsIgnoreCase(shiftCode)) {
                        startTime = LocalTime.of(9, 0);
                        endTime = LocalTime.of(17, 0);
                    } else if ("WO".equalsIgnoreCase(shiftCode) || "CO".equalsIgnoreCase(shiftCode)) {
                        status = "OFF";
                        startTime = LocalTime.of(0, 0);
                        endTime = LocalTime.of(0, 0);
                    } else if ("PTO".equalsIgnoreCase(shiftCode)) {
                        status = "LEAVE";
                        startTime = LocalTime.of(0, 0);
                        endTime = LocalTime.of(0, 0);
                    } else {
                        status = "UNAVAILABLE";
                        startTime = LocalTime.of(0, 0);
                        endTime = LocalTime.of(0, 0);
                    }

                    LocalDateTime shiftStart = LocalDateTime.of(shiftDate, startTime);
                    LocalDateTime shiftEnd = LocalDateTime.of(shiftDate, endTime);

                    if (status.equals("OFF") || status.equals("LEAVE") || status.equals("UNAVAILABLE")) {
                        shiftEnd = shiftEnd.plusDays(1);
                    }

                    int rosterId = rosterDAO.createRosterEntryAndApplyAssignments(
                            targetUserId, shiftDate, shiftStart, shiftEnd, "Asia/Kolkata",
                            status, 1, user.getId()
                    );

                    if (rosterId > 0) {
                        totalDaysCreated++;
                    }
                }
                successCount++;
            }

            String finalStatus = (failedCount == 0) ? "SUCCESS" : (successCount == 0 ? "FAILED" : "PARTIAL_SUCCESS");
            uploadDAO.updateUploadStatus(uploadId, "ROSTER_UPLOAD", finalStatus, totalDaysCreated, failedCount);

        } catch (Exception e) {
            uploadDAO.updateUploadStatus(uploadId, "ROSTER_UPLOAD", "FAILED", 0, 1);
            uploadDAO.logRowError(uploadId, "ROSTER_UPLOAD", 1, "Failed parsing spreadsheet format: " + e.getMessage());
            CentralizedLogger.error(ManagerController.class, "Failed parsing corporate monthly roster sheet", e);
        }

        redirect(exchange, "/admin-upload-logs");
    }

    private static int getMonthNumber(String monthStr) {
        return switch (monthStr.toLowerCase()) {
            case "jan" -> 1;
            case "feb" -> 2;
            case "mar" -> 3;
            case "apr" -> 4;
            case "may" -> 5;
            case "jun" -> 6;
            case "jul" -> 7;
            case "aug" -> 8;
            case "sep" -> 9;
            case "oct" -> 10;
            case "nov" -> 11;
            case "dec" -> 12;
            default -> 1;
        };
    }

    private static LocalDate parseHeaderDate(String header) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)-([A-Za-z]{3})").matcher(header);
            if (m.find()) {
                int day = Integer.parseInt(m.group(1));
                int month = getMonthNumber(m.group(2));
                return LocalDate.of(2026, month, day);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static int getUserIdByName(String name) {
        String sql = "SELECT Id FROM Users WHERE Name = ?";
        try (
                java.sql.Connection conn = DBConnection.getConnection();
                java.sql.PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, name);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("Id");
                }
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    public static void handleReports(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        List<ReportItem> items = reportDAO.getIncompleteTasksForToday();
        StringBuilder rows = new StringBuilder();

        for (ReportItem item : items) {
            rows.append("""
                    <tr>
                        <td>%d</td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>%s</td>
                    </tr>""".formatted(
                    item.getTaskId(),
                    escape(item.getTaskName()),
                    escape(item.getEmployeeName()),
                    escape(item.getEmployeeEmail()),
                    escape(item.getAssignmentStatus()),
                    escape(item.getTaskStatus())
            ));
        }

        if (rows.isEmpty()) {
            rows.append("""
                    <tr>
                        <td colspan="6">All tasks completed. No incomplete items.</td>
                    </tr>""");
        }

        String content = """
                <h1>Reports</h1>
                <div class="card">
                    <h3>End-of-Day Incomplete Task Report</h3>
                    <p style="color: var(--text-secondary); margin-bottom:16px;">
                        Review incomplete assignments for today and generate a saved daily report.
                    </p>
                    <form method="post" action="/generate-report">
                        <button type="submit">Generate Today’s Report</button>
                    </form>
                </div>
                
                <h2>Current Incomplete Items</h2>
                <table>
                    <thead>
                        <tr>
                            <th>Task ID</th>
                            <th>Task</th>
                            <th>Employee</th>
                            <th>Email</th>
                            <th>Assignment</th>
                            <th>Task Status</th>
                        </tr>
                    </thead>
                    <tbody>
                        %s
                    </tbody>
                </table>""".formatted(rows);

        sendHtml(exchange, layout("Reports", content, user));
    }

    public static void handleGenerateReport(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            redirect(exchange, "/reports");
            return;
        }

        reportDAO.saveDailyReport(user.getId());

        String html = layout("Report Generated", """
                <h1>Report Generated</h1>
                <div class="card">
                    <h3>Success</h3>
                    <p>Today’s incomplete task report has been generated successfully.</p>
                    <a href="/reports">Back to Reports</a>
                </div>""", user);

        sendHtml(exchange, html);
    }

    public static void handleTeamTasks(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        String search = "";
        String statusFilter = "";
        String priorityFilter = "";

        String query = exchange.getRequestURI().getQuery();
        if (query != null) {
            Map<String, String> params = parseForm(query);
            search = params.getOrDefault("search", "").trim().toLowerCase();
            statusFilter = params.getOrDefault("status", "").trim();
            priorityFilter = params.getOrDefault("priority", "").trim();
        }

        List<Task> tasks = taskDAO.getAllTasks();
        StringBuilder rows = new StringBuilder();

        for (Task task : tasks) {
            String taskName = task.getTaskName() == null ? "" : task.getTaskName();
            String taskStatus = task.getStatus() == null ? "" : task.getStatus();
            String taskPriority = task.getPriority() == null ? "" : task.getPriority();

            if (!search.isBlank() && !taskName.toLowerCase().contains(search)) {
                continue;
            }
            if (!statusFilter.isBlank() && !taskStatus.equalsIgnoreCase(statusFilter)) {
                continue;
            }
            if (!priorityFilter.isBlank() && !taskPriority.equalsIgnoreCase(priorityFilter)) {
                continue;
            }

            String priorityBadge = switch (taskPriority.toUpperCase()) {
                case "CRITICAL" ->
                        "<span style='background:rgba(239, 68, 68, 0.12); color:#ef4444; padding:4px 8px; border-radius:6px; font-weight:700; font-size:11px;'>CRITICAL</span>";
                case "HIGH" ->
                        "<span style='background:rgba(37, 99, 235, 0.12); color:#2563eb; padding:4px 8px; border-radius:6px; font-weight:700; font-size:11px;'>HIGH</span>";
                case "MEDIUM" ->
                        "<span style='background:rgba(245, 158, 11, 0.12); color:#f59e0b; padding:4px 8px; border-radius:6px; font-weight:700; font-size:11px;'>MEDIUM</span>";
                default ->
                        "<span style='background:rgba(16, 185, 129, 0.12); color:#10b981; padding:4px 8px; border-radius:6px; font-weight:700; font-size:11px;'>LOW</span>";
            };

            String statusBadge = switch (taskStatus.toUpperCase()) {
                case "COMPLETED" -> "<span style='color:#10b981; font-weight:700; font-size:14px;'>🟢 Completed</span>";
                case "IN_PROGRESS" ->
                        "<span style='color:#2563eb; font-weight:700; font-size:14px;'>🔵 In Progress</span>";
                default -> "<span style='color:#f59e0b; font-weight:700; font-size:14px;'>🟡 Pending</span>";
            };

            rows.append("""
                    <tr>
                        <td style="font-weight: 700; color: var(--accent-blue);">#TSK-%d</td>
                        <td style="font-weight: 600;">%s</td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>
                           <div style="display:flex; gap:6px;">
                               <a href="/edit-task?taskId=%d"><button style="padding: 6px 12px; font-size:13px;">Edit</button></a>
                               <a href="/delete-task?taskId=%d"><button style="background:#ef4444; padding: 6px 12px; font-size:13px;">Delete</button></a>
                           </div>
                        </td>
                    </tr>""".formatted(task.getId(), escape(task.getTaskName()), priorityBadge, statusBadge, formatDisplayDateTime(task.getEndDateTimeUtc(), user), task.getId(), task.getId()));
        }

        if (rows.isEmpty()) {
            rows.append("""
                    <tr>
                        <td colspan="6" style="text-align:center; padding:30px; color:var(--text-secondary);">No scheduled tasks matched your active search criteria.</td>
                    </tr>""");
        }

        String content = """
                <h1>Task Control Center</h1>
                <p style="color: var(--text-secondary); margin-bottom: 30px;">Manage, edit, or delete scheduled system-wide tasks and operations.</p>
                
                <div class="card" style="padding: 20px 24px; margin-bottom: 24px;">
                    <form method="get" action="/team-tasks" style="display:flex; gap:16px; align-items:end; flex-wrap:wrap; margin-bottom:0;">
                        <div style="flex-grow:1; min-width: 250px;">
                            <label style="font-weight:600; font-size:13px; display:block; margin-bottom:6px;">Search Task Name</label>
                            <input type="text" name="search" value="%s" placeholder="Type keyword to search..." style="width:100%%;">
                        </div>
                        <div>
                            <label style="font-weight:600; font-size:13px; display:block; margin-bottom:6px;">Status Filter</label>
                            <select name="status" style="width:180px;">
                                <option value="">All Statuses</option>
                                <option value="PENDING" %s>Pending</option>
                                <option value="IN_PROGRESS" %s>In Progress</option>
                                <option value="COMPLETED" %s>Completed</option>
                            </select>
                        </div>
                        <div>
                            <label style="font-weight:600; font-size:13px; display:block; margin-bottom:6px;">Priority Scope</label>
                            <select name="priority" style="width:180px;">
                                <option value="">All Priorities</option>
                                <option value="LOW" %s>Low</option>
                                <option value="MEDIUM" %s>Medium</option>
                                <option value="HIGH" %s>High</option>
                                <option value="CRITICAL" %s>Critical</option>
                            </select>
                        </div>
                        <button type="submit">Filter Tasks</button>
                        <a href="/team-tasks">
                            <button type="button" style="background: var(--text-secondary);">Clear Filters</button>
                        </a>
                    </form>
                </div>
                
                <table>
                    <thead>
                        <tr>
                            <th style="width: 120px;">Task ID</th>
                            <th>Task Name Summary</th>
                            <th style="width: 120px;">Priority</th>
                            <th style="width: 150px;">Status</th>
                            <th style="width: 200px;">Deadline</th>
                            <th style="width: 160px;">Actions Control</th>
                        </tr>
                    </thead>
                    <tbody>
                        %s
                    </tbody>
                </table>""".formatted(escape(search), selected(statusFilter, "PENDING"), selected(statusFilter, "IN_PROGRESS"), selected(statusFilter, "COMPLETED"), selected(priorityFilter, "LOW"), selected(priorityFilter, "MEDIUM"), selected(priorityFilter, "HIGH"), selected(priorityFilter, "CRITICAL"), rows);

        sendHtml(exchange, layout("Team Tasks", content, user));
    }

    public static void handleAvailability(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        String search = "";

        String query = exchange.getRequestURI().getQuery();
        if (query != null) {
            Map<String, String> params = parseForm(query);
            search = params.getOrDefault("search", "").trim().toLowerCase();
        }

        List<RosterAvailability> entries = rosterDAO.getTeamAvailability();
        StringBuilder rows = new StringBuilder();

        for (RosterAvailability entry : entries) {
            if (!search.isBlank()) {
                boolean matchesName = entry.getEmployeeName().toLowerCase().contains(search);
                boolean matchesEmail = entry.getEmployeeEmail().toLowerCase().contains(search);
                if (!matchesName && !matchesEmail) {
                    continue;
                }
            }

            String statusBadge = "AVAILABLE".equalsIgnoreCase(entry.getAvailabilityStatus())
                    ? "<span style='background:rgba(16, 185, 129, 0.12); color:#10b981; padding:6px 12px; border-radius:20px; font-weight:700; font-size:11px;'>🟢 Available</span>"
                    : "<span style='background:rgba(239, 68, 68, 0.12); color:#ef4444; padding:6px 12px; border-radius:20px; font-weight:700; font-size:11px;'>🔴 On Leave</span>";

            rows.append("""
                    <tr>
                        <td style="font-weight: 600;">%s</td>
                        <td style="color: var(--text-secondary);">%s</td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>
                            <a href="/employee-tasks?userId=%d"><button style="padding: 6px 12px; font-size:13px; background:var(--bg-body); border:1px solid var(--border-color); color:var(--text-main);">View Tasks</button></a>
                        </td>
                    </tr>""".formatted(escape(entry.getEmployeeName()), escape(entry.getEmployeeEmail()), formatDisplayDateTime(entry.getShiftStartUtc(), user), formatDisplayDateTime(entry.getShiftEndUtc(), user), statusBadge, entry.getUserId()));
        }

        if (rows.isEmpty()) {
            rows.append("""
                    <tr>
                        <td colspan="6" style="text-align:center; padding:30px; color:var(--text-secondary);">No availability records found matching search.</td>
                    </tr>""");
        }

        String content = """
                <h1>Employee Roster Availabilities</h1>
                <p style="color: var(--text-secondary); margin-bottom:30px;">Verify roster shift bounds and scheduled leaves.</p>
                
                <div class="card" style="padding:20px 24px; margin-bottom: 24px;">
                    <form method="get" action="/availability" style="display:flex; gap:16px; align-items:end; margin-bottom:0;">
                       <div style="flex-grow:1;">
                           <label style="font-weight:600; font-size:13px; display:block; margin-bottom:6px;">Search Personnel Profile</label>
                           <input type="text" name="search" value="%s" placeholder="Type name or email address..." style="width:100%%;">
                       </div>
                       <button type="submit">Search</button>
                       <a href="/availability">
                           <button type="button" style="background: var(--text-secondary);">Reset</button>
                       </a>
                    </form>
                </div>
                
                <table>
                    <thead>
                        <tr>
                            <th>Employee Profile</th>
                            <th>Email Address</th>
                            <th style="width:200px;">Shift Start</th>
                            <th style="width:200px;">Shift End</th>
                            <th style="width:140px;">Status</th>
                            <th style="width:130px;">Actions Control</th>
                        </tr>
                    </thead>
                    <tbody>
                        %s
                    </tbody>
                </table>""".formatted(escape(search), rows);

        sendHtml(exchange, layout("Team Availability", content, user));
    }

    public static void handleEmployeeTasks(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        String query = exchange.getRequestURI().getQuery();
        if (query == null) {
            sendHtml(exchange, layout("Employee Tasks", "<h1>Employee Tasks</h1><div class=\"card\">Missing employee id.</div>", user));
            return;
        }

        Map<String, String> params = parseForm(query);
        int userId = Integer.parseInt(params.getOrDefault("userId", "0"));

        if (userId <= 0) {
            sendHtml(exchange, layout("Employee Tasks", "<h1>Employee Tasks</h1><div class=\"card\">Missing employee id.</div>", user));
            return;
        }

        List<Task> tasks = taskDAO.getTasksByUserId(userId);
        StringBuilder rows = new StringBuilder();

        for (Task task : tasks) {
            rows.append("""
                    <tr>
                        <td>%s</td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>
                            <a href="/reassign-task?taskId=%d"><button>Reassign</button></a>
                        </td>
                    </tr>""".formatted(escape(task.getTaskName()), escape(task.getPriority()), escape(task.getStatus()), formatDisplayDateTime(task.getEndDateTimeUtc(), user), task.getId()));
        }

        if (rows.isEmpty()) {
            rows.append("""
                    <tr>
                        <td colspan="5">No tasks found for this employee.</td>
                    </tr>""");
        }

        String content = """
                <h1>Employee Tasks</h1>
                <table>
                    <thead>
                        <tr>
                            <th>Task</th>
                            <th>Priority</th>
                            <th>Status</th>
                            <th>Due</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        %s
                    </tbody>
                </table>""".formatted(rows);

        sendHtml(exchange, layout("Employee Tasks", content, user));
    }

    public static void handleReassignTask(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        String query = exchange.getRequestURI().getQuery();
        Map<String, String> params = query == null ? Map.of() : parseForm(query);
        int taskId = Integer.parseInt(params.getOrDefault("taskId", "0"));

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            List<User> employees = userDAO.getAllActiveEmployees();
            StringBuilder options = new StringBuilder();

            for (User emp : employees) {
                options.append("<option value=\"%d\">%s</option>".formatted(emp.getId(), escape(emp.getName())));
            }

            String content = """
                    <h1>Reassign Task</h1>
                    <div class="card">
                        <form method="post" action="/reassign-task">
                            <input type="hidden" name="taskId" value="%d">
                            <label>Assign To</label><br><br>
                            <select name="newUserId">%s</select><br><br>
                            <button type="submit">Save</button>
                        </form>
                    </div>""".formatted(taskId, options);

            sendHtml(exchange, layout("Reassign Task", content, user));
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> form = parseForm(body);

            taskId = Integer.parseInt(form.get("taskId"));
            int newUserId = Integer.parseInt(form.get("newUserId"));

            boolean success = taskDAO.reassignTask(taskId, newUserId, user.getId());

            if (success) {
                redirect(exchange, "/team-tasks");
            } else {
                sendHtml(exchange, layout("Error", "<h1>Reassignment Failed</h1>", user));
            }
        }
    }

    public static void handleEditTask(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            String query = exchange.getRequestURI().getQuery();
            Map<String, String> params = query == null ? Map.of() : parseForm(query);
            int taskId = Integer.parseInt(params.getOrDefault("taskId", "0"));

            Task task = taskDAO.getTaskById(taskId);
            if (task == null) {
                sendHtml(exchange, layout("Task Not Found", """
                        <h1>Task Not Found</h1>
                        <div class="card">
                            <p>The selected task does not exist.</p>
                            <a href="/team-tasks"><button>Back to Team Tasks</button></a>
                        </div>""", user));
                return;
            }


            // Retrieve active employees and already checked IDs to represent them correctly in checkboxes
            List<User> employees = userDAO.getAllActiveEmployees();
            List<Integer> currentAssigneeIds = taskDAO.getAssigneeIdsByTaskId(taskId);
            StringBuilder employeeOptions = new StringBuilder();

            for (User employee : employees) {
                boolean isChecked = currentAssigneeIds.contains(employee.getId());
                employeeOptions.append("""
                        <label class="staff-item" style="display:flex; align-items:center; gap:8px; margin-bottom:10px; cursor:pointer; padding: 6px 8px; border-radius: 6px; transition: background 0.15s;">
                            <input type="checkbox" name="assigneeIds" value="%d" %s style="width:16px; height:16px;">
                            <span style="font-weight:600; font-size:14px;">%s</span>
                            <span style="color: var(--text-secondary); font-size:12px;">(%s)</span>
                        </label>""".formatted(employee.getId(), isChecked ? "checked" : "", escape(employee.getName()), escape(employee.getEmail())));
            }

            String content = """
                    <h1>Edit Task Settings</h1>
                    <p style="color: var(--text-secondary); margin-bottom:24px;">Configure details, start times, and modify employee assignments.</p>
                    
                    <div class="card" style="max-width:1100px; padding:32px;">
                        <form method="post" action="/edit-task">
                            <input type="hidden" name="taskId" value="%d">
                    
                            <div class="cards" style="grid-template-columns: repeat(auto-fit, minmax(350px, 1fr)); gap:40px; margin-bottom:0;">
                                <div>
                                    <label style="font-weight:600; display:block; margin-bottom:6px;">Task Name</label>
                                    <input type="text" name="taskName" value="%s" style="width: 100%%; margin-bottom: 20px;" required>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px;">Description & Instructions</label>
                                    <textarea name="description" rows="5" style="width: 100%%; margin-bottom: 20px; font-family:inherit; resize:vertical;">%s</textarea>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px;">Task Classification Type</label>
                                    <input type="text" name="taskType" value="%s" style="width: 100%%; margin-bottom: 20px;">
                    
                                    <label style="font-weight:600; display:block; margin-bottom: 6px;">Priority Level</label>
                                    <select name="priority" style="width:100%%; margin-bottom: 20px;">
                                        <option value="LOW" %s>LOW</option>
                                        <option value="MEDIUM" %s>MEDIUM</option>
                                        <option value="HIGH" %s>HIGH</option>
                                        <option value="CRITICAL" %s>CRITICAL</option>
                                    </select>
                    
                                    <label style="font-weight:600; display:block; margin-bottom: 6px;">Roster Status</label>
                                    <select name="status" style="width:100%%;">
                                        <option value="PENDING" %s>PENDING</option>
                                        <option value="IN_PROGRESS" %s>IN_PROGRESS</option>
                                        <option value="COMPLETED" %s>COMPLETED</option>
                                    </select>
                                </div>
                    
                                <div>
                                    <label style="font-weight:600; display:block; margin-bottom:6px;">Start Date Time Context (UTC)</label>
                                    <input type="datetime-local" name="startDateTime" value="%s" style="width:100%%; margin-bottom:20px;" required>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px;">End Date Time Context (UTC)</label>
                                    <input type="datetime-local" name="endDateTime" value="%s" style="width:100%%; margin-bottom:20px;" required>
                    
                                    <label style="font-weight:600; display:block; margin-bottom:6px;">Modify Roster Assignments</label>
                    
                                    <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:12px;">
                                        <span id="selectedCount" style="font-size:12px; font-weight:700; color:var(--accent-blue);">Selected: %d staff</span>
                                        <label style="font-size:11px; font-weight:600; display:flex; align-items:center; gap:4px; margin:0; cursor:pointer;">
                                            <input type="checkbox" id="showSelectedOnly" style="width:14px; height:14px;"> Show Selected Only
                                        </label>
                                    </div>
                    
                                    <input type="text" id="staffSearch" placeholder="🔍 Search employees by name or email..." style="width:100%%; margin-bottom:12px; font-size:13px;">
                    
                                    <div id="staffContainer" style="background: rgba(0,0,0,0.02); border:1px solid var(--border-color); border-radius:12px; padding:16px; max-height:220px; overflow-y:auto; box-sizing:border-box;">
                                        <!-- Dynamic Loader/Placeholder -->
                                        <div id="staffPlaceholder" style="text-align:center; padding: 30px; color: var(--text-secondary); font-size:13px; font-weight:600;">
                                            Type in the search box above to allocate staff...
                                        </div>
                                        %s
                                    </div>
                                </div>
                            </div>
                    
                            <br><hr style="border:0; border-top:1px solid var(--border-color); margin-bottom:24px;"><br>
                    
                            <div style="display:flex; gap: 12px;">
                                <button type="submit">Commit Changes</button>
                                <a href="/team-tasks">
                                    <button type="button" style="background: var(--text-secondary);">Cancel</button>
                                </a>
                            </div>
                        </form>
                    </div>
                    
                    <script>
                        (function() {
                            const searchInput = document.getElementById('staffSearch');
                            const showSelectedCheckbox = document.getElementById('showSelectedOnly');
                            const container = document.getElementById('staffContainer');
                            const items = container.querySelectorAll('.staff-item');
                            const countBadge = document.getElementById('selectedCount');
                            const placeholder = document.getElementById('staffPlaceholder');
                    
                            // Hover effect for labels
                            items.forEach(item => {
                                item.addEventListener('mouseenter', () => item.style.background = 'rgba(0,0,0,0.04)');
                                item.addEventListener('mouseleave', () => item.style.background = 'transparent');
                            });
                    
                            function applyFilters() {
                                const query = searchInput.value.toLowerCase().trim();
                                const showSelectedOnly = showSelectedCheckbox.checked;
                    
                                let visibleCount = 0;
                    
                                items.forEach(item => {
                                    const text = item.textContent.toLowerCase();
                                    const isChecked = item.querySelector('input[type="checkbox"]').checked;
                    
                                    const matchesSearch = query.length > 0 && text.includes(query);
                                    const matchesSelectedOnly = showSelectedOnly && isChecked;
                    
                                    const shouldShow = matchesSearch || matchesSelectedOnly || (query.length === 0 && !showSelectedOnly && isChecked);
                    
                                    if (shouldShow) {
                                        item.style.display = 'flex';
                                        visibleCount++;
                                    } else {
                                        item.style.display = 'none';
                                    }
                                });
                    
                                if (visibleCount === 0) {
                                    placeholder.style.display = 'block';
                                } else {
                                    placeholder.style.display = 'none';
                                }
                            }
                    
                            searchInput.addEventListener('input', applyFilters);
                            showSelectedCheckbox.addEventListener('change', applyFilters);
                    
                            container.addEventListener('change', () => {
                                const checkedCount = container.querySelectorAll('input[type="checkbox"]:checked').length;
                                countBadge.textContent = "Selected: " + checkedCount + " staff";
                                applyFilters();
                            });
                    
                            // Run on load to hide all unselected employees by default
                            applyFilters();
                        })();
                    </script>""".formatted(
                    task.getId(),
                    escape(task.getTaskName()),
                    escape(task.getDescription()),
                    escape(task.getTaskType()),
                    selected(task.getPriority(), "LOW"),
                    selected(task.getPriority(), "MEDIUM"),
                    selected(task.getPriority(), "HIGH"),
                    selected(task.getPriority(), "CRITICAL"),
                    selected(task.getStatus(), "PENDING"),
                    selected(task.getStatus(), "IN_PROGRESS"),
                    selected(task.getStatus(), "COMPLETED"),
                    task.getStartDateTimeUtc().toString(),
                    task.getEndDateTimeUtc().toString(),
                    currentAssigneeIds.size(),
                    employeeOptions
            );

            sendHtml(exchange, layout("Edit Task", content, user));
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> form = parseForm(body);

            int taskId = Integer.parseInt(form.get("taskId"));
            String taskName = form.get("taskName");
            String description = form.getOrDefault("description", "");
            String taskType = form.getOrDefault("taskType", "GENERAL");
            String priority = form.getOrDefault("priority", "MEDIUM");
            String status = form.getOrDefault("status", "PENDING");

            LocalDateTime startDateTime = LocalDateTime.parse(form.get("startDateTime"));
            LocalDateTime endDateTime = LocalDateTime.parse(form.get("endDateTime"));

            List<Integer> newAssigneeIds = parseRepeatedIds(body, "assigneeIds");
            ValidationResult result;

            result = ValidationUtil.validateTaskName(taskName);

            if (!result.isValid()) {
                showValidationError(exchange, user, "Validation Error", result.getMessage(), "/edit-task?taskId=" + taskId);
                return;
            }

            result = ValidationUtil.validateDescription(description);

            if (!result.isValid()) {
                showValidationError(exchange, user, "Validation Error", result.getMessage(), "/edit-task?taskId=" + taskId);
                return;
            }

            result = ValidationUtil.validatePriority(priority);

            if (!result.isValid()) {
                showValidationError(exchange, user, "Validation Error", result.getMessage(), "/edit-task?taskId=" + taskId);
                return;
            }

            result = ValidationUtil.validateDateRange(startDateTime, endDateTime);

            if (!result.isValid()) {
                showValidationError(exchange, user, "Validation Error", result.getMessage(), "/edit-task?taskId=" + taskId);
                return;
            }

            result = ValidationUtil.validateAssignees(newAssigneeIds);

            if (!result.isValid()) {
                showValidationError(exchange, user, "Validation Error", result.getMessage(), "/edit-task?taskId=" + taskId);
                return;
            }
            result = ValidationUtil.validateStatus(status);

            if (!result.isValid()) {
                showValidationError(
                        exchange,
                        user,
                        "Validation Error",
                        result.getMessage(),
                        "/edit-task?taskId=" + taskId
                );
                return;
            }

            boolean updated = taskDAO.updateTask(
                    taskId, taskName, description, taskType, priority,
                    startDateTime, endDateTime, status, newAssigneeIds, user.getId()
            );

            if (updated) {
                CentralizedLogger.info(ManagerController.class, "Manager " + user.getEmail() + " updated Task #" + taskId + " and its assignments.");
                redirect(exchange, "/team-tasks");
            } else {
                sendHtml(exchange, layout("Error", """
                        <h1>Task update failed</h1>
                        <div class="card">
                            <p>Please check the input values and try again.</p>
                            <a href="/team-tasks"><button>Back to Team Tasks</button></a>
                        </div>""", user));
            }
        }
    }

    public static void handleDeleteTask(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            String query = exchange.getRequestURI().getQuery();
            Map<String, String> params = query == null ? Map.of() : parseForm(query);
            int taskId = Integer.parseInt(params.getOrDefault("taskId", "0"));

            Task task = taskDAO.getTaskById(taskId);
            if (task == null) {
                sendHtml(exchange, layout("Task Not Found", """
                        <h1>Task Not Found</h1>
                        <div class="card">
                            <p>The selected task does not exist.</p>
                            <a href="/team-tasks"><button>Back to Team Tasks</button></a>
                        </div>""", user));
                return;
            }

            String content = """
                    <h1>Delete Task</h1>
                    <div class="card">
                        <h3>Are you sure?</h3>
                        <p>You are about to delete: <strong>%s</strong></p>
                        <p style="color:#dc2626;">This will also remove task assignments.</p>
                        <form method="post" action="/delete-task">
                            <input type="hidden" name="taskId" value="%d">
                            <button type="submit" style="background:#dc2626;">Yes, Delete</button>
                            <a href="/team-tasks">
                                <button type="button" style="background:#6b7280;">Cancel</button>
                            </a>
                        </form>
                    </div>""".formatted(escape(task.getTaskName()), task.getId());

            sendHtml(exchange, layout("Delete Task", content, user));
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> form = parseForm(body);

            int taskId = Integer.parseInt(form.get("taskId"));
            boolean deleted = taskDAO.deleteTask(taskId);

            if (deleted) {
                redirect(exchange, "/team-tasks");
            } else {
                sendHtml(exchange, layout("Error", """
                        <h1>Task delete failed</h1>
                        <div class="card">
                            <p>Please try again.</p>
                            <a href="/team-tasks"><button>Back to Team Tasks</button></a>
                        </div>""", user));
            }
        }
    }

    public static void handleViewUploadHistory(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }
        List<UploadDAO.UploadHistoryItem> history = uploadDAO.getAllUploadHistory();
        StringBuilder rows = new StringBuilder();

        for (UploadDAO.UploadHistoryItem item : history) {
            String statusBadge = switch (item.status.toUpperCase()) {
                case "SUCCESS" ->
                        "<span style='background: rgba(16, 185, 129, 0.15); color: #10b981; padding: 4px 10px; border-radius: 20px; font-weight: 700; font-size:12px;'>SUCCESS</span>";
                case "PARTIAL_SUCCESS" ->
                        "<span style='background: rgba(245, 158, 11, 0.15); color: #f59e0b; padding: 4px 10px; border-radius: 20px; font-weight: 700; font-size:12px;'>PARTIAL SUCCESS</span>";
                default ->
                        "<span style='background: rgba(239, 68, 68, 0.15); color: #ef4444; padding: 4px 10px; border-radius: 20px; font-weight: 700; font-size:12px;'>FAILED</span>";
            };

            String errorAction = item.failed > 0 ? """
                    <a href="/admin-upload-errors?uploadId=%d&type=%s">
                        <button style="background: var(--text-secondary); padding: 6px 12px; font-size:13px;">View %d Errors</button>
                    </a>""".formatted(item.id, item.type, item.failed) : "<span style='color: var(--text-secondary); font-size:13px;'>No Errors</span>";

            String progressBar = renderProgressBar(item);

            rows.append("""
                    <tr>
                        <td style="font-weight: 700; color: var(--accent-blue);">#IMP-%d</td>
                        <td style="font-weight: 600;">%s</td>
                        <td><span style="font-size: 11px; font-weight: 700; background: var(--bg-body); padding: 4px 8px; border-radius: 6px;">%s</span></td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>%s</td>
                        <td>%s</td>
                    </tr>""".formatted(
                    item.id,
                    escape(item.fileName),
                    item.type.replace("_", " "),
                    statusBadge,
                    progressBar,
                    item.timestamp,
                    errorAction
            ));
        }

        if (rows.isEmpty()) {
            rows.append("<tr><td colspan='7'>No import transactions registered yet.</td></tr>");
        }

        String content = """
                <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom: 30px;">
                    <div>
                        <h1>Import Logs & Audits</h1>
                        <p style="color: var(--text-secondary); margin: 0;">Trace bulk file imports, success indicators, and audit row failures.</p>
                    </div>
                    <a href="/upload"><button>+ Import CSV File</button></a>
                </div>
                
                <table>
                    <thead>
                        <tr>
                            <th>Import ID</th>
                            <th>Uploaded File</th>
                            <th>Import Type</th>
                            <th>Access Status</th>
                            <th>Completeness Ratio</th>
                            <th>Uploaded At</th>
                            <th>Failure Logs</th>
                        </tr>
                    </thead>
                    <tbody>
                        %s
                    </tbody>
                </table>""".formatted(rows);

        sendHtml(exchange, layout("Import History", content, user));
    }

    public static void handleViewUploadErrors(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        String query = exchange.getRequestURI().getQuery();
        Map<String, String> params = (query != null) ? parseForm(query) : Map.of();

        int uploadId = Integer.parseInt(params.getOrDefault("uploadId", "0"));
        String type = params.getOrDefault("type", "");

        List<UploadDAO.RowErrorItem> errors = uploadDAO.getErrorsForUpload(uploadId, type);
        StringBuilder rows = new StringBuilder();

        for (UploadDAO.RowErrorItem err : errors) {
            rows.append("""
                    <tr>
                        <td style="font-weight: 700; color: #ef4444;">Row %d</td>
                        <td style="font-family: monospace; font-size: 13px; color: #ef4444;">%s</td>
                        <td style="color: var(--text-secondary); font-size: 13px;">%s</td>
                    </tr>""".formatted(err.rowNumber, escape(err.errorMessage), err.timestamp));
        }

        if (rows.isEmpty()) {
            rows.append("<tr><td colspan='3'>No recorded row errors.</td></tr>");
        }

        String content = """
                <div style="margin-bottom: 30px;">
                    <a href="/admin-upload-logs" style="text-decoration: none; color: var(--accent-blue); font-weight:600;">&larr; Back to History</a>
                    <h1 style="margin: 10px 0 4px 0;">Row-Level Errors Directory</h1>
                    <p style="color: var(--text-secondary); margin: 0;">Detailed error parsing traces for Bulk Upload #IMP-%d (%s)</p>
                </div>
                
                <table>
                    <thead>
                        <tr>
                            <th style="width: 120px;">Row Number</th>
                            <th>Detailed Reason for Failure</th>
                            <th style="width: 200px;">Logged At</th>
                        </tr>
                    </thead>
                    <tbody>
                        %s
                    </tbody>
                </table>""".formatted(uploadId, type.replace("_", " "), rows);

        sendHtml(exchange, layout("Parsing Errors", content, user));
    }

    public static void handleDownloadTaskTemplate(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        CentralizedLogger.info(ManagerController.class, "Task CSV Template downloaded by: " + user.getEmail());

        String csvContent = """
                TaskName,Description,TaskType,Priority,StartDateTime,EndDateTime,Timezone,AssigneeIds
                Daily Operation Audit,Verify checklist and cash drawers,DAILY,HIGH,2026-06-12 09:00,2026-06-12 11:00,Asia/Kolkata,1|2
                Inventory Audit,Reconcile stock registers and warehouse,AUDIT,MEDIUM,2026-06-12 14:00,2026-06-12 16:30,Asia/Kolkata,1
                Payroll Validation,Submit validated sheets for signoff,CRITICAL,CRITICAL,2026-06-13 10:00,2026-06-13 11:30,Asia/Kolkata,2
                """.stripIndent();

        byte[] bytes = csvContent.getBytes(StandardCharsets.UTF_8);
        streamFileBytes(exchange, bytes, "task_import_template.csv");
    }

    public static void handleDownloadRosterTemplate(HttpExchange exchange) throws Exception {
        if (ifNotManagerOrAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        CentralizedLogger.info(ManagerController.class, "Roster CSV Template downloaded by: " + user.getEmail());

        // Standardized corporate horizontal monthly template header and sample row matching the client's spreadsheet structure
        String csvContent = """
                Name \\ Date,01-Jul (Wed),02-Jul (Thu),03-Jul (Fri),04-Jul (Sat),05-Jul (Sun),06-Jul (Mon),07-Jul (Tue),08-Jul (Wed),09-Jul (Thu),10-Jul (Fri),11-Jul (Sat),12-Jul (Sun),13-Jul (Mon),14-Jul (Tue),15-Jul (Wed),16-Jul (Thu),17-Jul (Fri),18-Jul (Sat),19-Jul (Sun),20-Jul (Mon),21-Jul (Tue),22-Jul (Wed),23-Jul (Thu),24-Jul (Fri),25-Jul (Sat),26-Jul (Sun),27-Jul (Mon),28-Jul (Tue),29-Jul (Wed),30-Jul (Thu),31-Jul (Fri)
                Aastha,Morning,Morning,WO,WO,Morning,Morning,Evening,Evening,WO,Evening,Evening,WO,WO,Evening,Evening,Evening,Evening,Evening,WO,WO,Morning,Morning,Morning,Morning,WO,Morning,Morning,Morning,Morning,Morning,WO
                Sneha,Morning,Morning,Morning,Morning,WO,WO,Morning,Morning,Morning,Morning,Morning,WO,WO,Morning,Morning,Morning,Morning,Morning,WO,WO,Morning,Morning,Morning,Morning,Morning,WO,WO,Morning,Morning,Morning,Morning
                Chhavi,Evening,Evening,Evening,Evening,WO,WO,Morning,Morning,Morning,WO,WO,Morning,Morning,Morning,Morning,Morning,WO,WO,Morning,Morning,Morning,Morning,Morning,WO,WO,Morning,Morning,Morning,Morning,Morning,WO
                """.stripIndent();

        byte[] bytes = csvContent.getBytes(StandardCharsets.UTF_8);
        streamFileBytes(exchange, bytes, "roster_import_template.csv");
    }

    private static String renderProgressBar(UploadDAO.UploadHistoryItem item) {
        double successPct = item.total > 0 ? ((double) item.success / item.total) * 100 : 0;
        return """
                <div style="width: 120px; background: rgba(0,0,0,0.06); height: 8px; border-radius: 4px; overflow: hidden; display: inline-block; vertical-align: middle; margin-right: 8px;">
                    <div style="background: #10b981; width: %.1f%%; height: 100%%;"></div>
                </div>
                <span style="font-size:12px; font-weight:600;">%d / %d</span>""".formatted(successPct, item.success, item.total);
    }

    private static void streamFileBytes(HttpExchange exchange, byte[] bytes, String fileName) throws Exception {
        exchange.getResponseHeaders().set("Content-Type", "text/csv; charset=UTF-8");
        exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
        exchange.sendResponseHeaders(200, bytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    /**
     * Helper to parse lists of strings from URL encoded post bodies.
     */
    public static List<String> parseRepeatedStrings(String body, String fieldName) {
        List<String> list = new ArrayList<>();
        if (body == null || body.isBlank()) {
            return list;
        }
        String[] pairs = body.split("&");
        for (String pair : pairs) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";

            if (fieldName.equals(key) && !value.isBlank()) {
                list.add(value);
            }
        }
        return list;
    }

    private static void showValidationError(HttpExchange exchange, User user, String title, String message, String backUrl
    ) throws Exception {

        sendHtml(exchange, layout(
                        title,
                        """
                                <h1>%s</h1>
                                
                                <div class="card"
                                     style="border-left:4px solid #ef4444;">
                                
                                    <p>%s</p>
                                
                                    <a href="%s">
                                        <button>Back</button>
                                    </a>
                                
                                </div>
                                """.formatted(escape(title), escape(message), escape(backUrl)), user));
    }
}
