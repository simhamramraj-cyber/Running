package com.roaster;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Enterprise Centralized System Logger with Excel/CSV Archival.
 */
public class CentralizedLogger {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final String CSV_FILE_PATH = "logs/system_logs.csv";

    static {
        try {
            File logsDir = new File("logs");
            if (!logsDir.exists()) {
                boolean created = logsDir.mkdirs();
                if (created) {
                    System.out.println("[System] Logs directory created successfully.");
                }
            }

            File csvFile = new File(CSV_FILE_PATH);
            if (!csvFile.exists()) {
                try (PrintWriter writer = new PrintWriter(new FileWriter(csvFile))) {
                    writer.println("Timestamp,Level,Thread,Class,Message,ThrowableMessage");
                }
            }
        } catch (IOException e) {
            System.err.println("CRITICAL: Failed to initialize logs/system_logs.csv: " + e.getMessage());
        }
    }

    public static void info(Class<?> clazz, String message) {
        writeLog("INFO", clazz, message, null);
    }

    public static void warn(Class<?> clazz, String message) {
        writeLog("WARN", clazz, message, null);
    }

    public static void error(Class<?> clazz, String message, Throwable throwable) {
        writeLog("ERROR", clazz, message, throwable);
    }

    private static synchronized void writeLog(String level, Class<?> clazz, String message, Throwable t) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        String threadName = Thread.currentThread().getName();
        String className = (clazz != null) ? clazz.getSimpleName() : "System";

        System.out.printf("[%s] [%s] [%s] %s: %s%n",
                timestamp, level, threadName, className, message
        );
        if (t != null) {
            t.printStackTrace(System.err);
        }

        try (PrintWriter writer = new PrintWriter(new FileWriter(CSV_FILE_PATH, true))) {
            String throwableText = (t != null) ? t.toString() : "";
            String csvLine = String.format("%s,%s,%s,%s,%s,%s",
                    escapeCsvField(timestamp),
                    escapeCsvField(level),
                    escapeCsvField(threadName),
                    escapeCsvField(className),
                    escapeCsvField(message),
                    escapeCsvField(throwableText)
            );
            writer.println(csvLine);
        } catch (IOException ioException) {
            System.err.println("ERROR: Could not append entry to system_logs.csv: " + ioException.getMessage());
        }
    }

    private static String escapeCsvField(String field) {
        if (valueIsEmpty(field)) {
            return "";
        }
        if (field.contains(",") || field.contains("\"") || field.contains("\n") || field.contains("\r")) {
            return "\"" + field.replace("\"", "\"\"") + "\"";
        }
        return field;
    }

    private static boolean valueIsEmpty(String val) {
        return val == null || val.trim().isEmpty();
    }
}