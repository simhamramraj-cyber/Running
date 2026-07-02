package com.roaster;
import java.time.LocalDateTime;
import java.util.*;
public class ValidationUtil {
    public static ValidationResult validateTaskName(String taskName) {
        if (taskName == null || taskName.isBlank()) {
            return ValidationResult.error("Task name is required.");
        }
        taskName = taskName.trim();
        if (taskName.length() < 3) {
            return ValidationResult.error("Task name must contain at least 3 characters.");
        }
        if (taskName.length() > 120) {
            return ValidationResult.error("Task name cannot exceed 120 characters.");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validateDescription(String description) {
        if (description == null) {
            return ValidationResult.ok();
        }
        if (description.length() > 1000) {
            return ValidationResult.error("Description cannot exceed 1000 characters.");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validateDateRange(
            LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            return ValidationResult.error("Start and end date are required.");
        }
        if (!end.isAfter(start)) {
            return ValidationResult.error("End time must be after start time.");
        }
        if (start.isAfter(LocalDateTime.now().plusYears(1))) {
            return ValidationResult.error("Start date is too far in the future.");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validatePriority(String priority) {
        if (priority == null) {
            return ValidationResult.error("Priority is required.");
        }
        return switch (priority.toUpperCase()) {
            case "LOW", "MEDIUM", "HIGH", "CRITICAL" -> ValidationResult.ok();
            default -> ValidationResult.error("Invalid priority selected.");
        };
    }
    public static ValidationResult validateAssignees(List<Integer> assigneeIds) {
        if (assigneeIds == null || assigneeIds.isEmpty()) {
            return ValidationResult.error("Please select at least one employee.");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validateDuplicateTask(boolean alreadyExists) {
        if (alreadyExists) {
            return ValidationResult.error("A task with the same name and start time already exists.");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validateStatus(String status) {
        if (status == null) {
            return ValidationResult.error("Status is required.");
        }
        return switch (status.toUpperCase()) {
            case "PENDING", "IN_PROGRESS", "COMPLETED" -> ValidationResult.ok();
            default -> ValidationResult.error("Invalid task status.");
        };
    }
    public static ValidationResult validateName(String name) {
        if (name == null || name.isBlank()) {
            return ValidationResult.error("Name is required.");
        }
        name = name.trim();
        if (name.length() < 3) {
            return ValidationResult.error("Name must contain at least 3 characters.");
        }
        if (name.length() > 80) {
            return ValidationResult.error("Name cannot exceed 80 characters.");
        }
        if (!name.matches("[A-Za-z ]+")) {
            return ValidationResult.error("Name may contain only letters and spaces.");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validateEmail(String email) {
        if (email == null || email.isBlank()) {
            return ValidationResult.error("Email is required.");
        }
        email = email.trim().toLowerCase();
        String regex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$";
        if (!email.matches(regex)) {
            return ValidationResult.error("Invalid email address.");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validatePassword(String password) {
        if (password == null || password.isBlank()) {
            return ValidationResult.error("Password is required.");
        }
        if (password.length() < 8) {
            return ValidationResult.error("Password must contain at least 8 characters.");
        }
        boolean hasLetter = password.matches(".*[A-Za-z].*");
        boolean hasDigit = password.matches(".*\\d.*");
        if (!hasLetter || !hasDigit) {
            return ValidationResult.error("Password must contain at least one letter and one number.");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validateRole(String role) {
        if (role == null) {
            return ValidationResult.error("Role is required.");
        }
        return switch (role.toUpperCase()) {
            case "EMPLOYEE", "MANAGER", "ADMIN" -> ValidationResult.ok();
            default -> ValidationResult.error("Invalid role selected.");
        };
    }
    public static ValidationResult validateTimezone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return ValidationResult.error("Timezone is required.");
        }
        try {
            java.time.ZoneId.of(timezone);
            return ValidationResult.ok();
        } catch (Exception ex) {
            return ValidationResult.error("Invalid timezone.");
        }
    }
    public static ValidationResult validateDependency(int taskId, int dependsOnTaskId) {
        if (dependsOnTaskId <= 0) {
            return ValidationResult.ok();
        }
        if (taskId == dependsOnTaskId) {
            return ValidationResult.error("A task cannot depend on itself.");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validateCsvColumnCount(int actualColumns, int expectedColumns) {
        if (actualColumns != expectedColumns) {
            return ValidationResult.error("Expected " + expectedColumns + " columns but found " + actualColumns + ".");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validateCsvDate(String value) {
        if (value == null || value.isBlank()) {
            return ValidationResult.error("Date is required.");
        }
        try {
            java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            LocalDateTime.parse(value, formatter);
            return ValidationResult.ok();
        } catch (Exception ex) {
            return ValidationResult.error("Invalid date format. Expected yyyy-MM-dd HH:mm");
        }
    }
    public static ValidationResult validateTaskType(String type) {
        if (type == null) {
            return ValidationResult.error("Task type is required.");
        }
        return switch (type.toUpperCase()) {
            case "GENERAL", "DAILY", "AUDIT", "CRITICAL" -> ValidationResult.ok();
            default -> ValidationResult.error("Invalid task type.");
        };
    }
    public static ValidationResult validateCsvTimezone(String timezone) {
        return validateTimezone(timezone);
    }
    public static ValidationResult validateEmployeeIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return ValidationResult.error("At least one employee ID is required.");
        }
        return ValidationResult.ok();
    }
    public static ValidationResult validateTaskCsvHeader(String[] headers) {

        String[] expected = {
                "TaskName",
                "Description",
                "TaskType",
                "Priority",
                "StartDateTime",
                "EndDateTime",
                "Timezone",
                "AssigneeIds"
        };

        if (headers.length != expected.length) {

            return ValidationResult.error("Invalid CSV header. Expected " + expected.length + " columns.");
        }

        for (int i = 0; i < expected.length; i++) {

            String actual = headers[i].replace("\"", "").trim();

            if (!expected[i].equalsIgnoreCase(actual)) {
                return ValidationResult.error("Invalid column '" + actual + "' at position " + (i + 1) + ". Expected '" + expected[i] + "'.");
            }
        }
        return ValidationResult.ok();
    }
}