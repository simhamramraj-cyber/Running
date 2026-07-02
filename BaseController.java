package com.roaster;

import com.sun.net.httpserver.HttpExchange;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Enterprise Base Controller.
 * Fully optimized to compile with 0 warnings/problems and premium SaaS styling.
 */
@SuppressWarnings("unused")
public class BaseController {

    /**
     * Renders the master shell layout with responsive design, sidebar navigation links,
     * user meta tags, and a fully persistent Light/Dark theme toggle.
     */
    public static String layout(String title, String content, User user) {
        String navLinks = "";

        if (user != null) {
            String role = user.getRole();
            if ("EMPLOYEE".equalsIgnoreCase(role)) {
                navLinks = """
                    <a href="/dashboard">Dashboard</a>
                    <a href="/my-tasks">My Tasks</a>
                    <a href="/calendar-ui">Calendar</a>
                    <a href="/notifications">Notifications</a>
                """;
            } else if ("MANAGER".equalsIgnoreCase(role)) {
                navLinks = """
                    <a href="/dashboard">Dashboard</a>
                    <a href="/team-tasks">Team Tasks</a>
                    <a href="/availability">Availability</a>
                    <a href="/create-task">Create Task</a>
                    <a href="/upload">Imports Console</a>
                    <a href="/admin-upload-logs">Import History</a>
                    <a href="/reports">Reports</a>
                    <a href="/operations-report">Operations Report</a>
                    <a href="/calendar-ui">Calendar</a>
    """;
            } else if ("ADMIN".equalsIgnoreCase(role)) {
                navLinks = """
                    <a href="/dashboard">Admin Overview</a>
                    <a href="/admin-users">Users Directory</a>
                    <a href="/admin-sessions">Active Sessions</a>
                    <a href="/team-tasks">Task Control</a>
                    <a href="/availability">Roster Availability</a>
                    <a href="/create-task">Create Task</a>
                    <a href="/upload">Imports Console</a>
                    <a href="/admin-upload-logs">Import History</a>
                    <a href="/admin-view-logs">Live System Events</a>
                    <a href="/admin-settings">Security & Configs</a>
                """;
            }
        }

        // Return modern responsive HTML template with CSS variables
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <title>%s - TaskRoster Enterprise</title>
                    <style>
                        /* Enterprise Theme Variables */
                        :root {
                            --bg-body: #f8fafc;
                            --bg-sidebar: linear-gradient(180deg, #0f172a, #1e293b);
                            --bg-card: #ffffff;
                            --text-main: #0f172a;
                            --text-secondary: #64748b;
                            --accent-blue: #2563eb;
                            --accent-hover: #1d4ed8;
                            --border-color: #e2e8f0;
                            --sidebar-width: 260px;
                        }

                        [data-theme="dark"] {
                            --bg-body: #0b0f19;
                            --bg-sidebar: linear-gradient(180deg, #020617, #0f172a);
                            --bg-card: #1e293b;
                            --text-main: #f8fafc;
                            --text-secondary: #94a3b8;
                            --border-color: #334155;
                        }

                        body {
                            margin: 0;
                            font-family: 'Segoe UI', Tahoma, sans-serif;
                            background: var(--bg-body);
                            color: var(--text-main);
                            transition: background 0.25s, color 0.25s;
                        }
                        .wrapper {
                            display: flex;
                            min-height: 100vh;
                        }

                        .sidebar {
                            width: var(--sidebar-width);
                            background: var(--bg-sidebar);
                            color: #f8fafc;
                            padding: 24px;
                            box-sizing: border-box;
                            display: flex;
                            flex-direction: column;
                            justify-content: space-between;
                            position: fixed;
                            height: 100vh;
                        }

                        .brand {
                            display: flex;
                            align-items: center;
                            gap: 12px;
                            margin-bottom: 34px;
                        }

                        .brand-logo {
                            width: 44px;
                            height: 44px;
                            border-radius: 12px;
                            background: var(--accent-blue);
                            display: flex;
                            align-items: center;
                            justify-content: center;
                            font-weight: 800;
                            color: white;
                            font-size: 18px;
                        }

                        .brand-text h2 {
                            margin: 0;
                            font-size: 18px;
                            color: #ffffff;
                        }

                        .brand-text p {
                            margin: 2px 0 0;
                            color: #94a3b8;
                            font-size: 11px;
                        }

                        .nav-section {
                            display: flex;
                            flex-direction: column;
                            gap: 6px;
                        }

                        .nav-section a {
                            display: block;
                            padding: 12px 14px;
                            color: #94a3b8;
                            text-decoration: none;
                            border-radius: 10px;
                            font-weight: 500;
                            transition: all 0.2s ease-in-out;
                            border-left: 3px solid transparent;
                        }

                        .nav-section a:hover, .nav-section a.active {
                            background: rgba(255, 255, 255, 0.06);
                            color: white;
                            transform: translateX(4px);
                            border-left-color: var(--accent-blue);
                        }

                        .sidebar-footer {
                            font-size: 12px;
                            color: #64748b;
                            text-align: center;
                            padding-top: 10px;
                            border-top: 1px solid rgba(255, 255, 255, 0.06);
                        }

                        .main {
                            margin-left: var(--sidebar-width);
                            padding: 40px;
                            flex-grow: 1;
                            box-sizing: border-box;
                        }

                        .topbar {
                            background: var(--bg-card);
                            padding: 18px 24px;
                            border-radius: 16px;
                            margin-bottom: 32px;
                            box-shadow: 0 4px 6px -1px rgba(0,0,0,0.02);
                            border: 1px solid var(--border-color);
                            display: flex;
                            justify-content: space-between;
                            align-items: center;
                        }

                        .card {
                            background: var(--bg-card);
                            border-radius: 16px;
                            padding: 24px;
                            margin-bottom: 24px;
                            box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.02);
                            border: 1px solid var(--border-color);
                            transition: transform 0.2s ease-in-out, box-shadow 0.2s ease-in-out;
                        }

                        .card:hover {
                            transform: translateY(-3px);
                            box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.05);
                        }

                        .cards {
                            display: grid;
                            grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
                            gap: 24px;
                            margin-bottom: 24px;
                        }

                        .toolbar {
                            background: var(--bg-card);
                            padding: 16px 20px;
                            border-radius: 12px;
                            border: 1px solid var(--border-color);
                            display: flex;
                            gap: 16px;
                            align-items: center;
                            flex-wrap: wrap;
                            margin-bottom: 24px;
                        }

                        table {
                            width: 100%%;
                            border-collapse: collapse;
                            background: var(--bg-card);
                            border-radius: 16px;
                            overflow: hidden;
                            border: 1px solid var(--border-color);
                            box-shadow: 0 4px 6px -1px rgba(0,0,0,0.02);
                            margin-bottom: 24px;
                        }

                        th, td {
                            padding: 16px 20px;
                            border-bottom: 1px solid var(--border-color);
                            text-align: left;
                        }

                        th {
                            background: rgba(0, 0, 0, 0.01);
                            font-weight: 600;
                            color: var(--text-secondary);
                        }

                        input, select, textarea {
                            padding: 10px 14px;
                            border-radius: 10px;
                            border: 1px solid var(--border-color);
                            background: var(--bg-card);
                            color: var(--text-main);
                            box-sizing: border-box;
                            transition: border-color 0.2s, box-shadow 0.2s;
                        }

                        input:focus, select:focus, textarea:focus {
                            border-color: var(--accent-blue);
                            outline: none;
                            box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.15);
                        }

                        button {
                            background: var(--accent-blue);
                            color: white;
                            border: none;
                            border-radius: 10px;
                            padding: 10px 18px;
                            font-weight: 600;
                            cursor: pointer;
                            transition: all 0.2s ease-in-out;
                        }

                        button:hover {
                            background: var(--accent-hover);
                            transform: translateY(-2px);
                            box-shadow: 0 4px 6px -1px rgba(37, 99, 235, 0.2);
                        }

                        .theme-btn {
                            background: transparent;
                            border: 1px solid var(--border-color);
                            color: var(--text-main);
                            padding: 8px 14px;
                            font-size: 13px;
                            border-radius: 10px;
                            cursor: pointer;
                            transition: all 0.2s;
                        }

                        .theme-btn:hover {
                            border-color: var(--accent-blue);
                            background: transparent;
                        }

                        .user-icon {
                            width: 42px;
                            height: 42px;
                            border-radius: 50%%;
                            background: var(--accent-blue);
                            color: white;
                            display: flex;
                            align-items: center;
                            justify-content: center;
                            font-weight: 700;
                            user-select: none;
                        }

                        /* Profile Dropdown Styling */
                        .profile-container {
                            position: relative;
                            display: inline-block;
                        }
                        .profile-dropdown {
                            display: none;
                            position: absolute;
                            right: 0;
                            top: 50px;
                            background: var(--bg-card);
                            border: 1px solid var(--border-color);
                            border-radius: 12px;
                            box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1), 0 4px 6px -2px rgba(0, 0, 0, 0.05);
                            z-index: 1000;
                            width: 220px;
                            padding: 16px;
                            box-sizing: border-box;
                        }
                        .profile-dropdown a {
                            display: block;
                            padding: 8px 12px;
                            color: #ef4444;
                            text-decoration: none;
                            font-weight: 600;
                            border-radius: 8px;
                            transition: background 0.2s;
                        }
                        .profile-dropdown a:hover {
                            background: rgba(239, 68, 68, 0.08);
                        }

                        @media(max-width: 900px) {
                            .sidebar {
                                width: 100%%;
                                height: auto;
                                position: relative;
                            }
                            .wrapper {
                                flex-direction: column;
                            }
                            .main {
                                margin-left: 0;
                            }
                        }
                    </style>
                </head>
                <body>
                    <div class="wrapper">
                        <!-- Sidebar Navigation -->
                        <div class="sidebar">
                            <div>
                                <!-- ─── CRITICAL BRANDING OVERHAUL: CLICK LOGO TAKES HOME ─── -->
                                <a href="/" style="text-decoration: none; display: flex; align-items: center; gap: 12px;">
                                    <div class="brand">
                                        <div class="brand-logo">TR</div>
                                        <div class="brand-text">
                                            <h2>TaskRoster</h2>
                                            <p>Enterprise Systems</p>
                                        </div>
                                    </div>
                                </a>
                                <div class="nav-section" id="navSection">
                                    %s
                                </div>
                            </div>
                            <div class="sidebar-footer">
                                &copy; 2026 TaskRoster Inc.
                            </div>
                        </div>

                        <!-- Main workspace panel -->
                        <div class="main">
                            <div class="topbar">
                                <div>
                                    <strong>%s</strong>
                                    <div style="color: var(--text-secondary); font-size:12px; margin-top:4px;">
                                        %s &bull; Workspace Zone: %s
                                    </div>
                                </div>
                                <div style="display:flex; align-items:center; gap:16px;">
                                    <button class="theme-btn" id="themeToggler">Theme Mode</button>
                                    <!-- ─── CRITICAL UI OVERHAUL: PROFILE DROPDOWN MENU ─── -->
                                    <div class="profile-container">
                                        <div class="user-icon" id="profileBadge" style="cursor:pointer;">
                                            %s
                                        </div>
                                        <div class="profile-dropdown" id="profileMenu">
                                            <strong style="display: block; font-size: 14px; color: var(--text-main); margin-bottom: 4px;">%s</strong>
                                            <span style="display: block; font-size: 11px; font-weight: 700; color: var(--text-secondary); text-transform: uppercase; margin-bottom: 12px;">%s Clearance</span>
                                            <hr style="border:0; border-top: 1px solid var(--border-color); margin-bottom: 12px;">
                                            <a href="/logout">Sign Out</a>
                                        </div>
                                    </div>
                                </div>
                            </div>
                            %s
                        </div>
                    </div>

                    <!-- Client-Side Persistent Theme & Active Link Engine -->
                    <script>
                        (function() {
                            const toggler = document.getElementById('themeToggler');
                            const savedTheme = localStorage.getItem('tr_theme') || 'light';
                            if (savedTheme === 'dark') {
                                document.documentElement.setAttribute('data-theme', 'dark');
                            }
                            toggler.addEventListener('click', () => {
                                let currentTheme = document.documentElement.getAttribute('data-theme');
                                if (currentTheme === 'dark') {
                                    document.documentElement.removeAttribute('data-theme');
                                    localStorage.setItem('tr_theme', 'light');
                                } else {
                                    document.documentElement.setAttribute('data-theme', 'dark');
                                    localStorage.setItem('tr_theme', 'dark');
                                }
                            });

                            // Highlight active sidebar navigation link dynamically
                            const currentPath = window.location.pathname;
                            const links = document.querySelectorAll('#navSection a');
                            links.forEach(link => {
                                if (link.getAttribute('href') === currentPath) {
                                    link.classList.add('active');
                                }
                            });

                            // Toggle profile dropdown menu safely
                            const badge = document.getElementById('profileBadge');
                            const menu = document.getElementById('profileMenu');
                            badge.addEventListener('click', (e) => {
                                e.stopPropagation();
                                menu.style.display = menu.style.display === 'block' ? 'none' : 'block';
                            });
                            document.addEventListener('click', () => {
                                menu.style.display = 'none';
                            });
                        })();
                    </script>
                </body>
                </html>
                """.formatted(
                title,
                navLinks,
                user == null ? "Workspace" : user.getName(),
                user == null ? "" : user.getRole(),
                user == null ? "UTC" : user.getTimezone(),
                user == null ? "U" : user.getName().substring(0, 1).toUpperCase(),
                user == null ? "Guest" : user.getName(),
                user == null ? "NONE" : user.getRole(),
                content
        );
    }

    public static void sendHtml(HttpExchange exchange, String html) throws Exception {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
        exchange.getResponseHeaders().set("Pragma", "no-cache");
        exchange.getResponseHeaders().set("Expires", "0");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(bytes);
        }
    }

    public static void redirect(HttpExchange exchange, String location) throws Exception {
        exchange.getResponseHeaders().add("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
    public static String escapeJson(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    public static Map<String, String> parseForm(String body) {
        Map<String, String> map = new HashMap<>();

        if (body == null || body.isBlank()) {
            return map;
        }

        String[] pairs = body.split("&");

        for (String pair : pairs) {
            if (pair == null || pair.isBlank()) {
                continue;
            }

            String[] parts = pair.split("=", 2);

            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);

            String value = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";

            map.put(key, value);
        }

        return map;
    }

    public static Map<String, String> parseMultipartForm(HttpExchange exchange) throws Exception {
        Map<String, String> form = new HashMap<>();
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");

        if (contentType == null || !contentType.contains("multipart/form-data")) {
            return form;
        }

        String boundary = null;
        String[] contentTypeParts = contentType.split(";");
        for (String part : contentTypeParts) {
            part = part.trim();
            if (part.startsWith("boundary=")) {
                boundary = part.substring("boundary=".length());
                break;
            }
        }

        if (boundary == null) {
            return form;
        }

        byte[] bodyBytes = exchange.getRequestBody().readAllBytes();
        String body = new String(bodyBytes, StandardCharsets.ISO_8859_1);

        String delimiter = "--" + boundary;
        String[] bodyParts = body.split(delimiter);

        for (String bodyPart : bodyParts) {
            if (bodyPart.isBlank() || bodyPart.equals("--") || bodyPart.equals("--\r\n")) {
                continue;
            }

            int headerEndIndex = bodyPart.indexOf("\r\n\r\n");
            if (headerEndIndex == -1) {
                continue;
            }

            String headers = bodyPart.substring(0, headerEndIndex);
            String value = bodyPart.substring(headerEndIndex + 4);

            if (value.endsWith("\r\n")) {
                value = value.substring(0, value.length() - 2);
            }
            if (value.endsWith("--")) {
                value = value.substring(0, value.length() - 2);
            }

            String name = null;
            for (String headerLine : headers.split("\r\n")) {
                if (headerLine.toLowerCase().startsWith("content-disposition")) {
                    String[] headerParts = headerLine.split(";");
                    for (String headerPart : headerParts) {
                        headerPart = headerPart.trim();
                        if (headerPart.startsWith("name=")) {
                            name = headerPart.substring(5).replace("\"", "");
                        }
                    }
                }
            }

            if (name != null) {
                form.put(name, value);
            }
        }

        return form;
    }

    public static boolean ifNotLoggedInRedirect(HttpExchange exchange) throws Exception {
        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return true;
        }
        return false;
    }

    public static boolean ifNotManagerOrAdminRedirect(HttpExchange exchange) throws Exception {
        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return true;
        }

        if (!RolePermissions.canCreateTask(user)) {
            sendHtml(exchange, layout("Access Denied", """
            <div class="card">
                <h1>Access Denied</h1>
                <p>You do not have permission to access this page.</p>
                <a href="/dashboard">
                    <button>Back to Dashboard</button>
                </a>
            </div>""", user));
            return true;
        }
        return false;
    }

    public static boolean ifNotAdminRedirect(HttpExchange exchange) throws Exception {
        User user = SecureSessionManager.getSessionUser(exchange);
        if (user == null) {
            redirect(exchange, "/login");
            return true;
        }

        if (!"ADMIN".equalsIgnoreCase(user.getRole())) {
            sendHtml(exchange, layout("Access Denied", """
            <div class="card">
                <h1>Access Denied</h1>
                <p>Only admins can access this page.</p>
                <a href="/dashboard">
                    <button>Back to Dashboard</button>
                </a>
            </div>""", user));
            return true;
        }
        return false;
    }
}