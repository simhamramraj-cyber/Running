package com.roaster;

import com.sun.net.httpserver.HttpExchange;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Enterprise Thread-Safe Session Engine.
 * Fully optimized to bypass standard Java cookie parsing limitations (Semicolon Split Bug).
 */
public class SecureSessionManager {

    private static final String COOKIE_NAME = "TaskRosterSession";
    private static final Map<String, SessionMetadata> sessionStore = new ConcurrentHashMap<>();

    public static class SessionMetadata {
        public final String sessionId;
        public final User user;
        public final String loginTime;
        public final String userAgent;

        public SessionMetadata(String sessionId, User user, String userAgent) {
            this.sessionId = sessionId;
            this.user = user;
            this.loginTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            this.userAgent = userAgent != null ? userAgent : "Unknown Client Device";
        }
    }

    public static String createSession(User user, String userAgent) {
        if (user == null) return null;
        String sessionId = UUID.randomUUID().toString();
        sessionStore.put(sessionId, new SessionMetadata(sessionId, user, userAgent));

        CentralizedLogger.info(SecureSessionManager.class,
                "Created active session for user: " + user.getEmail() + " | Session ID: " + sessionId);
        return sessionId;
    }

    /**
     * Resolves the active User from cookies.
     * Upgraded to manually parse browser cookie headers (bypassing java.net.HttpCookie.parse semicolon bug).
     */
    public static User getSessionUser(HttpExchange exchange) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader == null || cookieHeader.isBlank()) {
            return null;
        }

        try {
            // Split multiple browser cookies by semicolon safely (RFC-6265)
            String[] pairs = cookieHeader.split(";");
            for (String pair : pairs) {
                String[] parts = pair.split("=", 2);
                if (parts.length == 2) {
                    String key = parts[0].trim();
                    String val = parts[1].trim();
                    if (COOKIE_NAME.equalsIgnoreCase(key)) {
                        SessionMetadata meta = sessionStore.get(val);
                        return meta != null ? meta.user : null;
                    }
                }
            }
        } catch (Exception e) {
            CentralizedLogger.error(SecureSessionManager.class, "Failed parsing session cookies", e);
        }
        return null;
    }

    /**
     * Safely terminates the user's browser session.
     */
    public static void terminateSession(HttpExchange exchange) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader != null && !cookieHeader.isBlank()) {
            try {
                String[] pairs = cookieHeader.split(";");
                for (String pair : pairs) {
                    String[] parts = pair.split("=", 2);
                    if (parts.length == 2) {
                        String key = parts[0].trim();
                        String val = parts[1].trim();
                        if (COOKIE_NAME.equalsIgnoreCase(key)) {
                            sessionStore.remove(val);
                        }
                    }
                }
            } catch (Exception e) {
                CentralizedLogger.error(SecureSessionManager.class, "Failed to terminate session", e);
            }
        }
        String clearCookie = String.format("%s=deleted; Path=/; HttpOnly; SameSite=Strict; Max-Age=0", COOKIE_NAME);
        exchange.getResponseHeaders().add("Set-Cookie", clearCookie);
    }

    public static void revokeSession(String sessionId) {
        SessionMetadata meta = sessionStore.remove(sessionId);
        if (meta != null) {
            CentralizedLogger.warn(SecureSessionManager.class,
                    "Session " + sessionId + " for user " + meta.user.getEmail() + " was FORCIBLY TERMINATED by an administrator.");
        }
    }

    public static void revokeAllSessionsForUser(int userId) {
        sessionStore.entrySet().removeIf(entry -> entry.getValue().user.getId() == userId);
        CentralizedLogger.info(SecureSessionManager.class, "Forcibly cleared all active memory sessions for User ID: " + userId);
    }

    public static void pruneExpiredSessions() {
        LocalDateTime threshold = LocalDateTime.now().minusHours(1);
        sessionStore.entrySet().removeIf(entry -> {
            LocalDateTime loginTime = LocalDateTime.parse(
                    entry.getValue().loginTime,
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            );
            boolean expired = loginTime.isBefore(threshold);
            if (expired) {
                CentralizedLogger.info(SecureSessionManager.class, "Session swept due to age limit: " + entry.getKey());
            }
            return expired;
        });
    }

    public static List<SessionMetadata> getActiveSessions() {
        return new ArrayList<>(sessionStore.values());
    }

    public static String getCookieName() {
        return COOKIE_NAME;
    }
}