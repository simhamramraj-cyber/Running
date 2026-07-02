package com.roaster;

import com.sun.net.httpserver.HttpExchange;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.Map;
import static com.roaster.WebServer.*;

/**
 * Thread-Safe Enterprise Admin Controller.
 * Fully optimized to compile with 0 warnings/problems in IntelliJ IDEA,
 * featuring real-time client-side SaaS directory filtering.
 */
@SuppressWarnings("unused")
public class AdminController extends BaseController {

    public static void handleDashboard(HttpExchange exchange) throws Exception {
        if (ifNotAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        List<Task> tasks = taskDAO.getAllTasks();
        List<User> employees = userDAO.getAllActiveEmployees();

        long totalTasks = tasks.size();
        long completedTasks = 0, pendingTasks = 0, inProgressTasks = 0, criticalTasks = 0;

        for (Task task : tasks) {
            if ("COMPLETED".equalsIgnoreCase(task.getStatus())) completedTasks++;
            else if ("IN_PROGRESS".equalsIgnoreCase(task.getStatus())) inProgressTasks++;
            else pendingTasks++;

            if ("CRITICAL".equalsIgnoreCase(task.getPriority())) criticalTasks++;
        }

        CentralizedLogger.info(AdminController.class, "Admin Dashboard accessed by: " + user.getEmail());

        String content = """
            <div style="margin-bottom: 24px;">
                <span style="font-size: 12px; font-weight: 700; color: var(--accent-blue); text-transform: uppercase; letter-spacing: 1px;">Admin Control Deck</span>
                <h1 style="margin: 4px 0 0 0; font-size: 32px; font-weight: 800;">Enterprise System Overview</h1>
                <p style="color: var(--text-secondary); margin: 6px 0 0 0;">Unified operational oversight of organizational profiles, task states, active sessions, and system metrics.</p>
            </div>

            <!-- KPI Metric Cards Grid -->
            <div class="cards" style="grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));">
                <div class="card" style="border-top: 4px solid var(--accent-blue);">
                    <h3 style="margin:0; font-size: 14px; text-transform: uppercase; letter-spacing: 0.5px;">Global Tasks</h3>
                    <p style="font-size: 36px; font-weight: 800; margin: 10px 0 0 0; color: var(--text-main);">%d</p>
                </div>
                <div class="card" style="border-top: 4px solid #10b981;">
                    <h3 style="margin:0; font-size: 14px; text-transform: uppercase; letter-spacing: 0.5px; color: #10b981;">Completed</h3>
                    <p style="font-size: 36px; font-weight: 800; margin: 10px 0 0 0; color: #10b981;">%d</p>
                </div>
                <div class="card" style="border-top: 4px solid #f59e0b;">
                    <h3 style="margin:0; font-size: 14px; text-transform: uppercase; letter-spacing: 0.5px; color: #f59e0b;">Pending</h3>
                    <p style="font-size: 36px; font-weight: 800; margin: 10px 0 0 0; color: #f59e0b;">%d</p>
                </div>
                <div class="card" style="border-top: 4px solid #3b82f6;">
                    <h3 style="margin:0; font-size: 14px; text-transform: uppercase; letter-spacing: 0.5px; color: #3b82f6;">In Progress</h3>
                    <p style="font-size: 36px; font-weight: 800; margin: 10px 0 0 0; color: #3b82f6;">%d</p>
                </div>
                <div class="card" style="border-top: 4px solid #ef4444;">
                    <h3 style="margin:0; font-size: 14px; text-transform: uppercase; letter-spacing: 0.5px; color: #ef4444;">Critical</h3>
                    <p style="font-size: 36px; font-weight: 800; margin: 10px 0 0 0; color: #ef4444;">%d</p>
                </div>
                <div class="card" style="border-top: 4px solid var(--text-secondary);">
                    <h3 style="margin:0; font-size: 14px; text-transform: uppercase; letter-spacing: 0.5px;">Active Workers</h3>
                    <p style="font-size: 36px; font-weight: 800; margin: 10px 0 0 0;">%d</p>
                </div>
            </div>

            <br>
            <h2 style="font-size: 20px; font-weight: 700; margin-bottom: 20px;">System Settings and Diagnostics Controllers</h2>
            <div class="cards" style="grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));">
                <div class="card">
                    <div style="display: flex; justify-content: space-between; align-items: start; margin-bottom: 12px;">
                        <span style="font-size: 24px;">👤</span>
                        <span style="background: rgba(2, 132, 199, 0.1); color: var(--accent-blue); font-size: 11px; font-weight: 700; padding: 4px 8px; border-radius: 4px;">SYSTEM</span>
                    </div>
                    <h3 style="font-size: 16px; margin: 0 0 8px 0;">User Directory Control</h3>
                    <p style="color: var(--text-secondary); font-size: 13px; line-height: 1.5; margin-bottom: 20px;">Manage permissions, register new users, configure profile elements, or suspend user access.</p>
                    <a href="/admin-users"><button style="width: 100%%;">Open Directory</button></a>
                </div>
                <div class="card">
                    <div style="display: flex; justify-content: space-between; align-items: start; margin-bottom: 12px;">
                        <span style="font-size: 24px;">🔑</span>
                        <span style="background: rgba(16, 185, 129, 0.1); color: #10b981; font-size: 11px; font-weight: 700; padding: 4px 8px; border-radius: 4px;">SECURITY</span>
                    </div>
                    <h3 style="font-size: 16px; margin: 0 0 8px 0;">Active Session Monitor</h3>
                    <p style="color: var(--text-secondary); font-size: 13px; line-height: 1.5; margin-bottom: 20px;">View and track live browser connections and terminate suspicious sessions instantly.</p>
                    <a href="/admin-sessions"><button style="width: 100%%;">Open Sessions</button></a>
                </div>
                <div class="card">
                    <div style="display: flex; justify-content: space-between; align-items: start; margin-bottom: 12px;">
                        <span style="font-size: 24px;">🔧</span>
                        <span style="background: rgba(245, 158, 11, 0.1); color: #f59e0b; font-size: 11px; font-weight: 700; padding: 4px 8px; border-radius: 4px;">CONFIGS</span>
                    </div>
                    <h3 style="font-size: 16px; margin: 0 0 8px 0;">Policies & Core Configs</h3>
                    <p style="color: var(--text-secondary); font-size: 13px; line-height: 1.5; margin-bottom: 20px;">Toggle Maintenance Mode, configure failed login lockout policy limits, and adjust settings.</p>
                    <a href="/admin-settings"><button style="width: 100%%;">Open Configuration</button></a>
                </div>
                <div class="card">
                    <div style="display: flex; justify-content: space-between; align-items: start; margin-bottom: 12px;">
                        <span style="font-size: 24px;">📋</span>
                        <span style="background: rgba(239, 68, 68, 0.1); color: #ef4444; font-size: 11px; font-weight: 700; padding: 4px 8px; border-radius: 4px;">AUDITING</span>
                    </div>
                    <h3 style="font-size: 16px; margin: 0 0 8px 0;">Diagnostics Log Terminal</h3>
                    <p style="color: var(--text-secondary); font-size: 13px; line-height: 1.5; margin-bottom: 20px;">Examine live logs with server-side trace severity filtering.</p>
                    <a href="/admin-view-logs"><button style="width: 100%%;">Open Diagnostics</button></a>
                </div>
            </div>""".formatted(totalTasks, completedTasks, pendingTasks, inProgressTasks, criticalTasks, employees.size());

        sendHtml(exchange, layout("Admin Dashboard", content, user));
    }

    public static void handleUsers(HttpExchange exchange) throws Exception {
        if (ifNotAdminRedirect(exchange)) return;

        User adminUser = SecureSessionManager.getSessionUser(exchange);
        if (adminUser == null) {
            redirect(exchange, "/login");
            return;
        }

        List<User> allUsers = userDAO.getAllUsers();
        StringBuilder rows = new StringBuilder();

        int adminsCount = 0, managersCount = 0, employeesCount = 0, inactiveCount = 0;

        for (User u : allUsers) {
            if (!u.isActive()) inactiveCount++;
            else if ("ADMIN".equalsIgnoreCase(u.getRole())) adminsCount++;
            else if ("MANAGER".equalsIgnoreCase(u.getRole())) managersCount++;
            else if ("EMPLOYEE".equalsIgnoreCase(u.getRole())) employeesCount++;

            String statusBadge = u.isActive()
                    ? "<span style='background: rgba(16, 185, 129, 0.12); color: #10b981; padding: 6px 12px; border-radius: 20px; font-size: 11px; font-weight: 700;'>Active</span>"
                    : "<span style='background: rgba(239, 68, 68, 0.12); color: #ef4444; padding: 6px 12px; border-radius: 20px; font-size: 11px; font-weight: 700;'>Suspended</span>";

            String actions = (u.getId() == adminUser.getId()) ? "<span style='color: var(--text-secondary); font-size: 13px; font-weight: 600;'>Your Profile</span>" : """
                    <div style="display: flex; gap: 8px;">
                        <a href="/admin-edit-user?userId=%d">
                            <button style="padding: 6px 12px; font-size: 13px; background: var(--bg-body); color: var(--text-main); border: 1px solid var(--border-color);">Edit Settings</button>
                        </a>
                        <form method="post" action="/admin-deactivate-user" style="display:inline;">
                            <input type="hidden" name="userId" value="%d">
                            <input type="hidden" name="newStatus" value="%b">
                            <button type="submit" style="background: %s; padding: 6px 12px; font-size: 13px;">
                                %s
                            </button>
                        </form>
                    </div>""".formatted(
                    u.getId(),
                    u.getId(),
                    !u.isActive(),
                    u.isActive() ? "#ef4444" : "#10b981",
                    u.isActive() ? "Suspend" : "Activate"
            );

            rows.append("""
            <tr class="user-row">
                <td style="font-weight: 700; color: var(--accent-blue);">#USR-%d</td>
                <td class="user-name" style="font-weight: 600;">%s</td>
                <td class="user-email">%s</td>
                <td><span class="user-role" style="font-size: 11px; font-weight: 700; background: var(--bg-body); border: 1px solid var(--border-color); padding: 4px 8px; border-radius: 6px; letter-spacing: 0.5px;">%s</span></td>
                <td style="color: var(--text-secondary); font-size: 13px;">%s</td>
                <td>%s</td>
                <td>%s</td>
            </tr>""".formatted(
                    u.getId(),
                    escape(u.getName()),
                    escape(u.getEmail()),
                    escape(u.getRole()),
                    escape(u.getTimezone()),
                    statusBadge,
                    actions
            ));
        }

        if (rows.isEmpty()) {
            rows.append("<tr><td colspan='7'>No users registered.</td></tr>");
        }

        String content = """
        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom: 30px; flex-wrap:wrap; gap:16px;">
            <div>
                <h1>Workspace Users Directory</h1>
                <p style="color: var(--text-secondary); margin: 0;">Add, configure, and monitor workspace security clearance roles.</p>
            </div>
            <div style="display:flex; gap:12px; align-items:center;">
                <!-- ─── CRITICAL UX UPGRADE: DIRECTORY LIVE SEARCH ─── -->
                <input type="text" id="directorySearch" placeholder="🔍 Search by name, email, or role..." style="width:280px; font-size:13px;">
                <a href="/admin-add-user"><button>+ Register New User</button></a>
            </div>
        </div>

        <div class="cards" style="margin-bottom: 30px; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));">
            <div class="card" style="padding: 16px 20px;">
                <h4 style="margin: 0; color: var(--text-secondary); font-size: 12px; text-transform: uppercase;">Total Registrations</h4>
                <p style="font-size: 28px; font-weight: 800; margin: 4px 0 0 0;">%d</p>
            </div>
            <div class="card" style="padding: 16px 20px;">
                <h4 style="margin: 0; color: var(--text-secondary); font-size: 12px; text-transform: uppercase;">Admins</h4>
                <p style="font-size: 28px; font-weight: 800; margin: 4px 0 0 0; color: var(--accent-blue);">%d</p>
            </div>
            <div class="card" style="padding: 16px 20px;">
                <h4 style="margin: 0; color: var(--text-secondary); font-size: 12px; text-transform: uppercase;">Managers</h4>
                <p style="font-size: 28px; font-weight: 800; margin: 4px 0 0 0; color: #3b82f6;">%d</p>
            </div>
            <div class="card" style="padding: 16px 20px;">
                <h4 style="margin: 0; color: var(--text-secondary); font-size: 12px; text-transform: uppercase;">Employees</h4>
                <p style="font-size: 28px; font-weight: 800; margin: 4px 0 0 0; color: #10b981;">%d</p>
            </div>
            <div class="card" style="padding: 16px 20px; border-left: 3px solid #ef4444;">
                <h4 style="margin: 0; color: #ef4444; font-size: 12px; text-transform: uppercase;">Suspended</h4>
                <p style="font-size: 28px; font-weight: 800; margin: 4px 0 0 0; color: #ef4444;">%d</p>
            </div>
        </div>

        <table id="directoryTable">
            <thead>
                <tr>
                    <th>User ID</th>
                    <th>User Name</th>
                    <th>Email Address</th>
                    <th>Clearance Role</th>
                    <th>Timezone Context</th>
                    <th>Access Status</th>
                    <th>Actions Control</th>
                </tr>
            </thead>
            <tbody>
                %s
            </tbody>
        </table>
        
        <script>
            (function() {
                const searchInput = document.getElementById('directorySearch');
                const table = document.getElementById('directoryTable');
                const rows = table.querySelectorAll('.user-row');

                searchInput.addEventListener('input', () => {
                    const query = searchInput.value.toLowerCase();
                    rows.forEach(row => {
                        const name = row.querySelector('.user-name').textContent.toLowerCase();
                        const email = row.querySelector('.user-email').textContent.toLowerCase();
                        const role = row.querySelector('.user-role').textContent.toLowerCase();

                        if (name.includes(query) || email.includes(query) || role.includes(query)) {
                            row.style.display = '';
                        } else {
                            row.style.display = 'none';
                        }
                    });
                });
            })();
        </script>""".formatted(allUsers.size(), adminsCount, managersCount, employeesCount, inactiveCount, rows.toString());

        sendHtml(exchange, layout("Users Directory", content, adminUser));
    }

    public static void handleCreateUser(HttpExchange exchange) throws Exception {
        if (ifNotAdminRedirect(exchange)) return;

        User adminUser = SecureSessionManager.getSessionUser(exchange);
        if (adminUser == null) {
            redirect(exchange, "/login");
            return;
        }

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            String content = """
                <h1>Register New Account</h1>
                <p style="color: var(--text-secondary); margin-bottom:24px;">Configure workspace parameters and register a new employee or manager.</p>

                <div class="card" style="max-width: 600px; padding: 32px;">
                    <form method="post" action="/admin-add-user">
                        <label style="font-weight:600; display:block; margin-bottom: 6px;">Full Name</label>
                        <input type="text" name="name" style="width: 100%%; margin-bottom: 20px;" placeholder="John Doe" required>

                        <label style="font-weight:600; display:block; margin-bottom: 6px;">Email Address</label>
                        <input type="email" name="email" style="width: 100%%; margin-bottom: 20px;" placeholder="john.doe@company.com" required>

                        <label style="font-weight:600; display:block; margin-bottom: 6px;">Temporary Password</label>
                        <input type="password" name="password" style="width: 100%%; margin-bottom: 20px;" required>

                        <label style="font-weight:600; display:block; margin-bottom: 6px;">System Clearance Role</label>
                        <select name="role" style="width: 100%%; margin-bottom: 20px;">
                            <option value="EMPLOYEE">Employee (Rostered Staff)</option>
                            <option value="MANAGER">Manager (Operational Scheduler)</option>
                            <option value="ADMIN">Administrator (Systems Control)</option>
                        </select>

                        <label style="font-weight:600; display:block; margin-bottom: 6px;">User Timezone Context</label>
                        <select name="timezone" style="width: 100%%; margin-bottom: 30px;">
                            <option value="Asia/Kolkata">Asia/Kolkata</option>
                            <option value="UTC">UTC</option>
                            <option value="America/New_York">America/New_York</option>
                            <option value="Europe/London">Europe/London</option>
                        </select>

                        <div style="display:flex; gap: 12px;">
                            <button type="submit">Create Profile</button>
                            <a href="/admin-users">
                                <button type="button" style="background: var(--text-secondary);">Cancel</button>
                            </a>
                        </div>
                    </form>
                </div>""";
            sendHtml(exchange, layout("Add User", content, adminUser));
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> form = parseForm(body);

            String name = form.get("name");
            String email = form.get("email");
            String password = form.get("password");
            String role = form.get("role");
            String timezone = form.get("timezone");
            ValidationResult result;

            result = ValidationUtil.validateName(name);

            if (!result.isValid()) {
                showUserValidationError(
                        exchange,
                        adminUser,
                        result.getMessage(),
                        "/admin-add-user"
                );
                return;
            }

            result = ValidationUtil.validateEmail(email);

            if (!result.isValid()) {
                showUserValidationError(
                        exchange,
                        adminUser,
                        result.getMessage(),
                        "/admin-add-user"
                );
                return;
            }

            result = ValidationUtil.validatePassword(password);

            if (!result.isValid()) {
                showUserValidationError(
                        exchange,
                        adminUser,
                        result.getMessage(),
                        "/admin-add-user"
                );
                return;
            }

            result = ValidationUtil.validateRole(role);

            if (!result.isValid()) {
                showUserValidationError(
                        exchange,
                        adminUser,
                        result.getMessage(),
                        "/admin-add-user"
                );
                return;
            }

            result = ValidationUtil.validateTimezone(timezone);

            if (!result.isValid()) {
                showUserValidationError(
                        exchange,
                        adminUser,
                        result.getMessage(),
                        "/admin-add-user"
                );
                return;
            }
            if (userDAO.isEmailTakenByOther(email, 0)) {

                showUserValidationError(exchange, adminUser, "Email address already exists.", "/admin-add-user");

                return;
            }

            boolean success = userDAO.createUser(name, email, password, role, timezone);

            if (success) {
                CentralizedLogger.info(AdminController.class, "Admin added workspace user profile: " + email);
                redirect(exchange, "/admin-users");
            } else {
                sendHtml(exchange, layout("Error", "<h1>Registration Failed</h1><p>Email address has already been claimed.</p><a href='/admin-add-user'>Retry Profile Registration</a>", adminUser));
            }
        }
    }

    public static void handleEditUser(HttpExchange exchange) throws Exception {
        if (ifNotAdminRedirect(exchange)) return;

        User adminUser = SecureSessionManager.getSessionUser(exchange);
        if (adminUser == null) {
            redirect(exchange, "/login");
            return;
        }

        String query = exchange.getRequestURI().getQuery();
        Map<String, String> params = (query != null) ? parseForm(query) : java.util.Collections.emptyMap();
        int targetId = Integer.parseInt(params.getOrDefault("userId", "0"));

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            User targetUser = userDAO.getUserById(targetId);

            if (targetUser == null) {
                sendHtml(exchange, layout("Error", "<h1>User Not Found</h1><p>No system accounts map to the requested ID.</p><a href='/admin-users'><button>Return to Directory</button></a>", adminUser));
                return;
            }

            String content = """
                <h1>Configure User Settings</h1>
                <p style="color: var(--text-secondary); margin-bottom:24px;">Edit workspace variables, clearances, and operational contexts.</p>

                <div class="card" style="max-width: 600px; padding: 32px;">
                    <form method="post" action="/admin-edit-user">
                        <input type="hidden" name="userId" value="%d">

                        <label style="font-weight:600; display:block; margin-bottom: 6px;">Profile Display Name</label>
                        <input type="text" name="name" value="%s" style="width: 100%%; margin-bottom: 20px;" required>

                        <label style="font-weight:600; display:block; margin-bottom: 6px;">Primary Email Address</label>
                        <input type="email" name="email" value="%s" style="width: 100%%; margin-bottom: 20px;" required>

                        <label style="font-weight:600; display:block; margin-bottom: 6px;">System clearance Role</label>
                        <select name="role" style="width: 100%%; margin-bottom: 20px;">
                            <option value="EMPLOYEE" %s>Employee (Rostered Staff)</option>
                            <option value="MANAGER" %s>Manager (Operational Scheduler)</option>
                            <option value="ADMIN" %s>Administrator (Systems Control)</option>
                        </select>

                        <label style="font-weight:600; display:block; margin-bottom: 6px;">Personal Timezone Context</label>
                        <select name="timezone" style="width: 100%%; margin-bottom: 20px;">
                            <option value="Asia/Kolkata" %s>Asia/Kolkata</option>
                            <option value="UTC" %s>UTC</option>
                            <option value="America/New_York" %s>America/New_York</option>
                            <option value="Europe/London" %s>Europe/London</option>
                        </select>

                        <label style="font-weight:600; display:block; margin-bottom: 12px;">Security Clearance Status</label>
                        <label style="display: flex; align-items: center; gap: 8px; margin-bottom: 30px; font-weight: 500;">
                            <input type="checkbox" name="active" value="true" %s>
                            Authorize login access (If unchecked, user is suspended)
                        </label>

                        <div style="display:flex; gap: 12px;">
                            <button type="submit">Commit Changes</button>
                            <a href="/admin-users">
                                <button type="button" style="background: var(--text-secondary);">Cancel</button>
                            </a>
                        </div>
                    </form>
                </div>""".formatted(
                    targetUser.getId(),
                    escape(targetUser.getName()),
                    escape(targetUser.getEmail()),
                    selected(targetUser.getRole(), "EMPLOYEE"),
                    selected(targetUser.getRole(), "MANAGER"),
                    selected(targetUser.getRole(), "ADMIN"),
                    selected(targetUser.getTimezone(), "Asia/Kolkata"),
                    selected(targetUser.getTimezone(), "UTC"),
                    selected(targetUser.getTimezone(), "America/New_York"),
                    selected(targetUser.getTimezone(), "Europe/London"),
                    targetUser.isActive() ? "checked" : ""
            );
            sendHtml(exchange, layout("Configure User", content, adminUser));
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> form = parseForm(body);

            int id = Integer.parseInt(form.get("userId"));
            String name = form.get("name");
            String email = form.get("email");
            String role = form.get("role");
            String timezone = form.get("timezone");
            boolean active = form.containsKey("active");
            ValidationResult result;

            result = ValidationUtil.validateName(name);

            if (!result.isValid()) {
                showUserValidationError(exchange, adminUser, result.getMessage(), "/admin-edit-user?userId=" + id);
                return;
            }

            result = ValidationUtil.validateEmail(email);

            if (!result.isValid()) {
                showUserValidationError(exchange, adminUser, result.getMessage(), "/admin-edit-user?userId=" + id);
                return;
            }

            result = ValidationUtil.validateRole(role);

            if (!result.isValid()) {
                showUserValidationError(exchange, adminUser, result.getMessage(), "/admin-edit-user?userId=" + id);
                return;
            }

            result = ValidationUtil.validateTimezone(timezone);

            if (!result.isValid()) {
                showUserValidationError(exchange, adminUser, result.getMessage(), "/admin-edit-user?userId=" + id);
                return;
            }

            if (id == adminUser.getId()) {

                if (!"ADMIN".equalsIgnoreCase(role)) {

                    showUserValidationError(exchange, adminUser, "You cannot remove your own ADMIN role.", "/admin-edit-user?userId=" + id);
                    return;
                }
                active = true;
            }
            if (userDAO.isEmailTakenByOther(email, id)) {

                showUserValidationError(exchange, adminUser, "Another user already uses this email address.", "/admin-edit-user?userId=" + id);
                return;
            }

            boolean success = userDAO.updateUser(id, name, email, role, timezone, active);

            if (success) {
                CentralizedLogger.info(AdminController.class, "Admin edited user profile record for ID: " + id);
                redirect(exchange, "/admin-users");
            } else {
                sendHtml(exchange, layout("Error", "<h1>Modification Rejected</h1><p>Check if email belongs to another active system user.</p><a href='/admin-users'><button>Return</button></a>", adminUser));
            }
        }
    }

    public static void handleDeactivateUser(HttpExchange exchange) throws Exception {
        if (ifNotAdminRedirect(exchange)) return;

        User adminUser = SecureSessionManager.getSessionUser(exchange);
        if (adminUser == null) {
            redirect(exchange, "/login");
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            redirect(exchange, "/admin-users");
            return;
        }

        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> form = parseForm(body);

        int targetUserId = Integer.parseInt(form.get("userId"));
        boolean newStatus = Boolean.parseBoolean(form.get("newStatus"));

        if (targetUserId == adminUser.getId()) {
            redirect(exchange, "/admin-users");
            return;
        }

        boolean success = userDAO.setUserActiveStatus(targetUserId, newStatus);

        if (success) {
            if (!newStatus) {
                // ─── CRITICAL SECURITY CHECK: TERMINATE SESSIONS IMMEDIATELY ON SUSPENSION ───
                SecureSessionManager.revokeAllSessionsForUser(targetUserId);

                // ─── CRITICAL BUSINESS INTEGRITY TRIGGER: CLEAN UP ON DEACTIVATION (FLAW-04) ───
                // Set all incomplete assignments to UNASSIGNED to prevent task blocks
                try (Connection conn = DBConnection.getConnection()) {
                    String cleanAssignmentsSql = """
                        UPDATE TaskAssignments
                        SET AssignmentStatus = 'UNASSIGNED', CompletedAt = NULL, UpdatedAt = SYSDATETIME()
                        WHERE UserId = ? AND AssignmentStatus <> 'COMPLETED'
                        """;
                    try (PreparedStatement ps = conn.prepareStatement(cleanAssignmentsSql)) {
                        ps.setInt(1, targetUserId);
                        ps.executeUpdate();
                    }
                } catch (Exception e) {
                    CentralizedLogger.error(AdminController.class, "Failed to clean task assignments for deactivated user", e);
                }
            }
            CentralizedLogger.info(AdminController.class, "Admin suspended/reactivated User ID: " + targetUserId + " | IsActive: " + newStatus);
            redirect(exchange, "/admin-users");
        } else {
            sendHtml(exchange, layout("Error", "<h1>Status Update Refused</h1><p>DB transaction error.</p><a href='/admin-users'>Return</a>", adminUser));
        }
    }


    public static void handleSessions(HttpExchange exchange) throws Exception {
        if (ifNotAdminRedirect(exchange)) return;

        User adminUser = SecureSessionManager.getSessionUser(exchange);
        if (adminUser == null) {
            redirect(exchange, "/login");
            return;
        }
        List<SecureSessionManager.SessionMetadata> sessions = SecureSessionManager.getActiveSessions();
        StringBuilder rows = new StringBuilder();

        for (SecureSessionManager.SessionMetadata session : sessions) {
            String actionBtn = (session.user.getId() == adminUser.getId()) ? "<span style='color: var(--text-secondary); font-size:13px; font-weight:600;'>Your Session</span>" : """
                    <form method="post" action="/admin-kill-session">
                        <input type="hidden" name="sessionId" value="%s">
                        <button type="submit" style="background:#ef4444; padding: 6px 12px; font-size:13px;">Terminate</button>
                    </form>""".formatted(session.sessionId);

            rows.append("""
            <tr class="session-row">
                <td style="font-family: monospace; font-size: 13px; color: var(--text-secondary);">%s</td>
                <td class="session-user" style="font-weight: 600;">%s</td>
                <td class="session-email">%s</td>
                <td><span style="font-size: 11px; font-weight:700; background:rgba(0,0,0,0.04); padding:4px 8px; border-radius:4px;">%s</span></td>
                <td>%s</td>
                <td style="font-size: 13px; color: var(--text-secondary); max-width: 250px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;" title="%s">%s</td>
                <td>%s</td>
            </tr>""".formatted(
                    session.sessionId,
                    escape(session.user.getName()),
                    escape(session.user.getEmail()),
                    escape(session.user.getRole()),
                    session.loginTime,
                    escape(session.userAgent), escape(session.userAgent),
                    actionBtn
            ));
        }

        String content = """
            <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom: 30px; flex-wrap:wrap; gap:16px;">
                <div>
                    <h1>Concurrent User Sessions</h1>
                    <p style="color: var(--text-secondary); margin: 0;">Monitor active browser connections and forcibly terminate sessions.</p>
                </div>
                <input type="text" id="sessionSearch" placeholder="🔍 Search sessions by name or email..." style="width:280px; font-size:13px;">
            </div>

            <table id="sessionsTable">
                <thead>
                    <tr>
                        <th>Session ID</th>
                        <th>User Name</th>
                        <th>Email Address</th>
                        <th>Role</th>
                        <th>Established At</th>
                        <th>Device User-Agent</th>
                        <th>Access Control</th>
                    </tr>
                </thead>
                <tbody>
                    %s
                </tbody>
            </table>
            
            <script>
                (function() {
                    const searchInput = document.getElementById('sessionSearch');
                    const table = document.getElementById('sessionsTable');
                    const rows = table.querySelectorAll('.session-row');

                    searchInput.addEventListener('input', () => {
                        const query = searchInput.value.toLowerCase();
                        rows.forEach(row => {
                            const name = row.querySelector('.session-user').textContent.toLowerCase();
                            const email = row.querySelector('.session-email').textContent.toLowerCase();

                            if (name.includes(query) || email.includes(query)) {
                                row.style.display = '';
                            } else {
                                row.style.display = 'none';
                            }
                        });
                    });
                })();
            </script>""".formatted(rows.toString());

        sendHtml(exchange, layout("Active Sessions", content, adminUser));
    }

    public static void handleKillSession(HttpExchange exchange) throws Exception {
        if (ifNotAdminRedirect(exchange)) return;

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            redirect(exchange, "/admin-sessions");
            return;
        }

        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> form = parseForm(body);
        String targetSessionId = form.get("sessionId");

        SecureSessionManager.revokeSession(targetSessionId);
        redirect(exchange, "/admin-sessions");
    }

    public static void handleSettings(HttpExchange exchange) throws Exception {
        if (ifNotAdminRedirect(exchange)) return;

        User adminUser = SecureSessionManager.getSessionUser(exchange);
        if (adminUser == null) {
            redirect(exchange, "/login");
            return;
        }

        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            boolean isMaint = SettingsDAO.isMaintenanceMode();

            String maxAttempts = SettingsDAO.getSetting("MAX_FAILED_LOGINS");

            if (maxAttempts == null || maxAttempts.isBlank()) {
                maxAttempts = "5";
            }

            String defaultTimezone = SettingsDAO.getSetting("DEFAULT_TIMEZONE");

            if (defaultTimezone == null || defaultTimezone.isBlank()) {
                defaultTimezone = "UTC";
            }

            String content = """
                    <h1>System Security & Configurations</h1>
                    <p style="color: var(--text-secondary); margin-bottom:30px;">Modify global server defaults, toggle lockouts, and trigger system-wide scheduled maintenance.</p>
                    
                    <div class="card" style="max-width: 600px; padding:32px; border-left: 4px solid var(--accent-blue);">
                        <form method="post" action="/admin-settings">
                            <h3 style="margin-top:0;">🚧 Scheduled Maintenance Mode</h3>
                            <p style="color: var(--text-secondary); font-size:14px; margin-bottom:12px;">
                                If enabled, all non-administrator users will be gracefully locked out of their active sessions and logged out with a friendly explanation page.
                            </p>
                            <label style="display:flex; align-items:center; gap:8px; font-weight:600; margin-bottom:24px;">
                                <input type="checkbox" name="maintMode" value="true" %s>
                                Enable System Maintenance Mode
                            </label>
                    
                            <h3>🔒 Account Lockout Policy</h3>
                            <p style="color: var(--text-secondary); font-size:14px; margin-bottom:8px;">
                                Define how many consecutive invalid login attempts are allowed before locking out an employee account.
                            </p>
                            <input type="number" name="maxAttempts" value="%s" style="width:100px; margin-bottom:24px;" min="3" max="20" required><br>
                    
                            <h3>🌍 Regional Settings</h3>
                            <p style="color: var(--text-secondary); font-size:14px; margin-bottom:8px;">Defines the default workspace timezone.</p>
                            <select name="defaultTz" style="width: 100%%; margin-bottom:30px;">
                                <option value="Asia/Kolkata" %s>Asia/Kolkata</option>
                                <option value="UTC" %s>UTC</option>
                                <option value="America/New_York" %s>America/New_York</option>
                                <option value="Europe/London" %s>Europe/London</option>
                            </select>
                    
                            <button type="submit">Save Configurations</button>
                        </form>
                    </div>""".formatted(
                    isMaint ? "checked" : "",
                    escape(maxAttempts),
                    "Asia/Kolkata".equals(defaultTimezone) ? "selected" : "",
                    "UTC".equals(defaultTimezone) ? "selected" : "",
                    "America/New_York".equals(defaultTimezone) ? "selected" : "",
                    "Europe/London".equals(defaultTimezone) ? "selected" : ""
            );

            sendHtml(exchange, layout("Security Settings", content, adminUser));
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> form = parseForm(body);

            boolean maint = form.containsKey("maintMode");

            String maxAttempts = form.getOrDefault("maxAttempts", "5");

            String defaultTz = form.getOrDefault("defaultTz", "UTC");

            int parsedMaxAttempts;

            try {

                parsedMaxAttempts = Integer.parseInt(maxAttempts);

            } catch (Exception exception) {

                showUserValidationError(exchange, adminUser, "Max failed login attempts must be a valid number.", "/admin-settings");

                return;

            }

            if (parsedMaxAttempts < 3 || parsedMaxAttempts > 20) {

                showUserValidationError(exchange, adminUser, "Max failed login attempts must be between 3 and 20.", "/admin-settings");

                return;

            }

            ValidationResult timezoneValidation = ValidationUtil.validateTimezone(defaultTz);

            if (!timezoneValidation.isValid()) {

                showUserValidationError(exchange, adminUser, timezoneValidation.getMessage(), "/admin-settings");

                return;

            }

            boolean settingsUpdated = true;

            settingsUpdated &= SettingsDAO.updateSetting("MAINTENANCE_MODE", maint ? "true" : "false");

            settingsUpdated &= SettingsDAO.updateSetting("MAX_FAILED_LOGINS", String.valueOf(parsedMaxAttempts));

            settingsUpdated &= SettingsDAO.updateSetting("DEFAULT_TIMEZONE", defaultTz);

            if (!settingsUpdated) {

                showUserValidationError(exchange, adminUser, "One or more settings could not be saved. Please check AppSettings table records.", "/admin-settings");

                return;

            }

            CentralizedLogger.warn(
                    AdminController.class,
                    "Admin ID "
                            + adminUser.getId()
                            + " updated configurations. Maint Mode: "
                            + maint);

            redirect(exchange, "/admin-settings");
        }
    }

    public static void handleViewAuditLogs(HttpExchange exchange) throws Exception {
        if (ifNotAdminRedirect(exchange)) return;

        User adminUser = SecureSessionManager.getSessionUser(exchange);
        if (adminUser == null) {
            redirect(exchange, "/login");
            return;
        }
        File logFile = new File("logs/system_logs.csv");
        StringBuilder rows = new StringBuilder();

        if (logFile.exists() && logFile.length() > 0) {
            try (BufferedReader br = new BufferedReader(new FileReader(logFile))) {
                String line;
                boolean isHeader = true;

                while ((line = br.readLine()) != null) {
                    if (isHeader) {
                        isHeader = false;
                        continue;
                    }

                    String[] cols = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
                    if (cols.length < 5) continue;

                    String timestamp = cols[0].replace("\"", "");
                    String level = cols[1].replace("\"", "");
                    String thread = cols[2].replace("\"", "");
                    String clazzName = cols[3].replace("\"", "");
                    String message = cols[4].replace("\"", "");

                    String levelBadge = switch (level.toUpperCase()) {
                        case "ERROR" -> "<span class='log-level badge-err' style='color: #ef4444; background: rgba(239, 68, 68, 0.1); padding: 4px 8px; border-radius: 4px; font-weight:700; font-size:11px;'>ERROR</span>";
                        case "WARN" -> "<span class='log-level badge-warn' style='color: #f59e0b; background: rgba(245, 158, 11, 0.1); padding: 4px 8px; border-radius: 4px; font-weight:700; font-size:11px;'>WARN</span>";
                        default -> "<span class='log-level badge-info' style='color: #10b981; background: rgba(16, 185, 129, 0.1); padding: 4px 8px; border-radius: 4px; font-weight:700; font-size:11px;'>INFO</span>";
                    };

                    rows.insert(0, """
                    <tr class="log-row" data-level="%s">
                        <td style="font-family: monospace; font-size: 13px; color: var(--text-secondary);">%s</td>
                        <td>%s</td>
                        <td style="color: var(--text-secondary); font-size: 13px;">%s</td>
                        <td style="font-weight: 600;">%s</td>
                        <td class="log-message" style="font-size: 13px; font-family: monospace;">%s</td>
                    </tr>""".formatted(level, timestamp, levelBadge, thread, clazzName, escape(message)));
                }
            } catch (Exception e) {
                CentralizedLogger.error(AdminController.class, "Failed parsing system CSV logs", e);
            }
        }

        if (rows.isEmpty()) {
            rows.append("<tr><td colspan='5'>No live records registered in logs yet.</td></tr>");
        }

        String content = """
        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom: 30px;">
            <div>
                <h1>Live System Diagnostics Console</h1>
                <p style="color: var(--text-secondary); margin: 0;">Monitor active background threads, logins, actions, and security handshakes.</p>
            </div>
            <a href="/admin/logs"><button style="background: var(--accent-blue);">Download Excel CSV Sheet</button></a>
        </div>

        <div class="card" style="display:flex; gap:16px; align-items:center; flex-wrap:wrap; margin-bottom:20px; padding: 18px 24px;">
            <div style="flex-grow:1;">
                <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Search Log Messages</label>
                <input type="text" id="logSearch" placeholder="Type keyword to filter diagnostics..." style="width:100%%;">
            </div>
            <div>
                <label style="font-weight:600; display:block; margin-bottom:6px; font-size:13px;">Severity Filter</label>
                <select id="levelFilter" style="width:180px;">
                    <option value="ALL">All Server Logs</option>
                    <option value="INFO">INFO Level Only</option>
                    <option value="WARN">WARN Level Only</option>
                    <option value="ERROR">ERROR Level Only</option>
                </select>
            </div>
        </div>

        <div class="card" style="padding: 0; overflow: hidden; border: 1px solid var(--border-color);">
            <div style="max-height: 550px; overflow-y: auto;">
                <table style="margin: 0; border: none; border-radius: 0;" id="logsTable">
                    <thead style="position: sticky; top: 0; z-index: 10; background: var(--bg-card); box-shadow: 0 1px 0 var(--border-color);">
                        <tr>
                            <th style="width: 200px;">System Timestamp</th>
                            <th style="width: 100px;">Level</th>
                            <th style="width: 180px;">Active Thread</th>
                            <th style="width: 200px;">Source Class</th>
                            <th>Diagnostic Message Summary</th>
                        </tr>
                    </thead>
                    <tbody>
                        %s
                    </tbody>
                </table>
            </div>
        </div>

        <script>
            (function() {
                const searchInput = document.getElementById('logSearch');
                const levelFilter = document.getElementById('levelFilter');
                const rows = document.querySelectorAll('.log-row');

                function applyFilter() {
                    const searchVal = searchInput.value.toLowerCase();
                    const selectedLevel = levelFilter.value;

                    rows.forEach(row => {
                        const messageText = row.querySelector('.log-message').textContent.toLowerCase();
                        const rowLevel = row.getAttribute('data-level').toUpperCase();

                        const matchesSearch = messageText.includes(searchVal);
                        const matchesLevel = (selectedLevel === 'ALL') || (rowLevel === selectedLevel);

                        if (matchesSearch && matchesLevel) {
                            row.style.display = '';
                        } else {
                            row.style.display = 'none';
                        }
                    });
                }

                searchInput.addEventListener('input', applyFilter);
                levelFilter.addEventListener('change', applyFilter);
            })();
        </script>""".formatted(rows.toString());

        sendHtml(exchange, layout("Live System Events", content, adminUser));
    }

    public static void handleDownloadLogs(HttpExchange exchange) throws Exception {
        if (ifNotAdminRedirect(exchange)) return;

        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return;
        }
        File logFile = new File("logs/system_logs.csv");

        if (!logFile.exists() || logFile.length() == 0) {
            CentralizedLogger.warn(AdminController.class, "Admin ID " + user.getId() + " attempted downloading logs, but system_logs.csv does not exist yet.");
            String errorMsg = """
                <h1>Log File Not Ready</h1>
                <div class="card">
                    <p>No transactions or errors have been recorded in the database audit log yet.</p>
                    <a href="/dashboard"><button>Back to Dashboard</button></a>
                </div>""";
            sendHtml(exchange, layout("Logs Error", errorMsg, user));
            return;
        }

        CentralizedLogger.info(AdminController.class, "Streaming audit logs to Admin ID: " + user.getId() + " (" + user.getEmail() + ")");

        String timestampLabel = java.time.LocalDate.now().toString();
        exchange.getResponseHeaders().set("Content-Type", "text/csv; charset=UTF-8");
        exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"taskroster_logs_" + timestampLabel + ".csv\"");
        exchange.sendResponseHeaders(200, logFile.length());

        try (
                InputStream fileInputStream = new java.io.FileInputStream(logFile);
                OutputStream responseOutputStream = exchange.getResponseBody()
        ) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fileInputStream.read(buffer)) != -1) {
                responseOutputStream.write(buffer, 0, bytesRead);
            }
        }
    }
    private static void showUserValidationError(HttpExchange exchange, User adminUser, String message, String backUrl
    ) throws Exception {

        sendHtml(exchange, layout(
                        "Validation Error",
                        """
                        <h1>Validation Error</h1>
    
                        <div class="card"
                             style="border-left:4px solid #ef4444;">
    
                            <p>%s</p>
    
                            <a href="%s">
                                <button>
                                    Back
                                </button>
                            </a>
    
                        </div>
                        """.formatted(escape(message), escape(backUrl)), adminUser));
    }
}