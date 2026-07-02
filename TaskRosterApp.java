package com.roaster;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * CLI Entry point for TaskRoster.
 */
public class TaskRosterApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final UserDAO userDAO = new UserDAO();
    private static final TaskDAO taskDAO = new TaskDAO();
    private static final RosterDAO rosterDAO = new RosterDAO();
    private static final ReportDAO reportDAO = new ReportDAO();

    public static void main(String[] args) {
        System.out.println("================================");
        System.out.println("Welcome to TaskRoster Lite");
        System.out.println("================================");

        User loggedInUser = login();
        if (loggedInUser == null) {
            System.out.println("Invalid login. Exiting app.");
            return;
        }

        System.out.println("\nLogin successful!");
        System.out.println("Welcome, " + loggedInUser.getName());
        System.out.println("Role: " + loggedInUser.getRole());

        if ("EMPLOYEE".equalsIgnoreCase(loggedInUser.getRole())) {
            showEmployeeMenu(loggedInUser);
        } else if ("MANAGER".equalsIgnoreCase(loggedInUser.getRole()) || "ADMIN".equalsIgnoreCase(loggedInUser.getRole())) {
            showManagerMenu(loggedInUser);
        } else {
            System.out.println("Unknown role. Exiting app.");
        }
    }

    private static User login() {
        System.out.print("\nEnter email: ");
        String email = scanner.nextLine();
        System.out.print("Enter password: ");
        String password = scanner.nextLine();
        return userDAO.login(email, password);
    }

    private static void showEmployeeMenu(User user) {
        while (true) {
            System.out.println("\n========= Employee Menu =========");
            System.out.println("1. View My Tasks");
            System.out.println("2. Mark Task Completed");
            System.out.println("3. View Calendar");
            System.out.println("0. Exit");
            System.out.print("Choose option: ");

            String option = scanner.nextLine();
            switch (option) {
                case "1" -> viewMyTasks(user.getId());
                case "2" -> markTaskCompleted(user.getId());
                case "3" -> viewCalendar(user.getId());
                case "0" -> {
                    System.out.println("Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private static void showManagerMenu(User user) {
        while (true) {
            System.out.println("\n========= Manager/Admin Menu =========");
            System.out.println("1. View My Tasks");
            System.out.println("2. Mark Task Completed");
            System.out.println("3. View Calendar");
            System.out.println("4. Create Task Manually");
            System.out.println("5. Import Task CSV");
            System.out.println("6. Import Roster CSV");
            System.out.println("7. View Incomplete Report");
            System.out.println("8. Save Daily Report");
            System.out.println("0. Exit");
            System.out.print("Choose option: ");

            String option = scanner.nextLine();
            switch (option) {
                case "1" -> viewMyTasks(user.getId());
                case "2" -> markTaskCompleted(user.getId());
                case "3" -> viewCalendar(user.getId());
                case "4" -> createTaskManually(user.getId());
                case "5" -> importTaskCsv(user.getId());
                case "6" -> importRosterCsv(user.getId());
                case "7" -> viewIncompleteReport();
                case "8" -> reportDAO.saveDailyReport(user.getId());
                case "0" -> {
                    System.out.println("Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private static void viewMyTasks(int userId) {
        List<Task> tasks = taskDAO.getTasksByUserId(userId);
        System.out.println("\nMy Tasks\n--------------------------------");

        if (tasks.isEmpty()) {
            System.out.println("No tasks assigned.");
            return;
        }

        for (Task task : tasks) {
            System.out.println(task.getId() + " | " + task.getTaskName() + " | " + task.getPriority() + " | " + task.getStatus() + " | " + task.getStartDateTimeUtc() + " UTC");
        }
    }

    private static void markTaskCompleted(int userId) {
        System.out.print("Enter task id to mark completed: ");
        int taskId = Integer.parseInt(scanner.nextLine());
        boolean completed = taskDAO.markAssignmentCompleted(taskId, userId);

        if (completed) {
            System.out.println("Your assignment was marked completed.");
        } else {
            System.out.println("Could not complete task. Check task id/user id.");
        }
    }

    private static void viewCalendar(int userId) {
        System.out.println("Choose calendar view:");
        System.out.println("1. DAY\n2. WEEK\n3. MONTH");
        System.out.print("Enter option: ");
        String option = scanner.nextLine();

        String rangeType = switch (option) {
            case "1" -> "DAY";
            case "3" -> "MONTH";
            default -> "WEEK";
        };

        System.out.println("Choose timezone:");
        System.out.println("1. Asia/Kolkata\n2. UTC\n3. America/New_York\n4. Europe/London");
        System.out.print("Enter option: ");
        String timezoneOption = scanner.nextLine();

        String selectedTimezone = switch (timezoneOption) {
            case "2" -> "UTC";
            case "3" -> "America/New_York";
            case "4" -> "Europe/London";
            default -> "Asia/Kolkata";
        };

        List<CalendarTask> tasks = taskDAO.getCalendarTasksByUser(userId, selectedTimezone, rangeType);
        System.out.println("\nCalendar View: " + rangeType + "\nTimezone: " + selectedTimezone + "\n--------------------------------");

        if (tasks.isEmpty()) {
            System.out.println("No tasks found.");
            return;
        }

        for (CalendarTask task : tasks) {
            System.out.println(task.getTaskId() + " | " + task.getTaskName() + " | " + task.getPriority() + " | " + task.getStatus());
            System.out.println("Start: " + task.getStartTimeDisplay() + "\nEnd  : " + task.getEndTimeDisplay() + "\n--------------------------------");
        }
    }

    private static void createTaskManually(int managerId) {
        System.out.println("\nCreate New Task\n--------------------------------");
        System.out.print("Enter team id: ");
        int teamId = Integer.parseInt(scanner.nextLine());
        System.out.print("Enter task name: ");
        String taskName = scanner.nextLine();
        System.out.print("Enter description: ");
        String description = scanner.nextLine();
        System.out.print("Enter task type, example DAILY/CRITICAL/GENERAL: ");
        String taskType = scanner.nextLine();
        System.out.print("Enter priority LOW/MEDIUM/HIGH/CRITICAL: ");
        String priority = scanner.nextLine().toUpperCase();
        System.out.print("Enter start date time, format yyyy-MM-ddTHH:mm or dd-MM-yyyy HH:mm: ");
        LocalDateTime startDateTime = parseDateTime(scanner.nextLine());
        System.out.print("Enter end date time, format yyyy-MM-ddTHH:mm or dd-MM-yyyy HH:mm: ");
        LocalDateTime endDateTime = parseDateTime(scanner.nextLine());
        System.out.print("Enter timezone, example Asia/Kolkata: ");
        String timezone = scanner.nextLine();
        System.out.print("Enter assignee user ids comma separated, example 1,2: ");
        String assigneeInput = scanner.nextLine();

        List<Integer> assigneeIds = parseAssigneeIds(assigneeInput);
        int taskId = taskDAO.createTaskWithAssignments(taskName, description, taskType, priority, startDateTime, endDateTime, timezone, managerId, teamId, assigneeIds);

        if (taskId > 0) {
            System.out.println("Task created successfully!\nNew Task Id: " + taskId);
        } else {
            System.out.println("Task creation failed.");
        }
    }

    private static void importTaskCsv(int managerId) {
        System.out.println("\nTask CSV Import\n--------------------------------");
        System.out.print("Enter CSV file path: ");
        String filePath = scanner.nextLine();
        System.out.print("Enter team id: ");
        int teamId = Integer.parseInt(scanner.nextLine());

        int successCount = 0;
        int failedCount = 0;

        try {
            List<String> lines = Files.readAllLines(Path.of(filePath));
            if (lines.size() <= 1) {
                System.out.println("CSV has no data rows.");
                return;
            }

            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);
                try {
                    String[] columns = line.split(",", -1);
                    if (columns.length < 8) {
                        failedCount++;
                        System.out.println("Row " + (i + 1) + " failed: Missing columns");
                        continue;
                    }

                    String taskName = columns[0].trim();
                    String description = columns[1].trim();
                    String taskType = columns[2].trim();
                    String priority = columns[3].trim().toUpperCase();
                    LocalDateTime startDateTime = parseDateTime(columns[4].trim());
                    LocalDateTime endDateTime = parseDateTime(columns[5].trim());
                    String timezone = columns[6].trim();
                    List<Integer> assigneeIds = parseAssigneeIds(columns[7].trim().replace("|", ","));

                    int taskId = taskDAO.createTaskWithAssignments(taskName, description, taskType, priority, startDateTime, endDateTime, timezone, managerId, teamId, assigneeIds);
                    if (taskId > 0) {
                        successCount++;
                        System.out.println("Row " + (i + 1) + " imported. Task Id: " + taskId);
                    } else {
                        failedCount++;
                        System.out.println("Row " + (i + 1) + " failed: Task not created");
                    }
                } catch (Exception rowException) {
                    failedCount++;
                    System.out.println("Row " + (i + 1) + " failed: " + rowException.getMessage());
                }
            }
        } catch (Exception e) {
            CentralizedLogger.error(TaskRosterApp.class, "Failed during task CSV import", e);
        }

        System.out.println("\nTask import completed.\nSuccess: " + successCount + "\nFailed : " + failedCount);
    }

    private static void importRosterCsv(int managerId) {
        System.out.println("\nRoster CSV Import\n--------------------------------");
        System.out.print("Enter CSV file path: ");
        String filePath = scanner.nextLine();

        int successCount = 0;
        int failedCount = 0;

        try {
            List<String> lines = Files.readAllLines(Path.of(filePath));
            if (lines.size() <= 1) {
                System.out.println("CSV has no data rows.");
                return;
            }

            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);
                try {
                    String[] columns = line.split(",", -1);
                    if (columns.length < 7) {
                        failedCount++;
                        System.out.println("Row " + (i + 1) + " failed: Missing columns");
                        continue;
                    }

                    int userId = Integer.parseInt(columns[0].trim());
                    LocalDate shiftDate = parseDate(columns[1].trim());
                    LocalDateTime shiftStart = parseDateTime(columns[2].trim());
                    LocalDateTime shiftEnd = parseDateTime(columns[3].trim());
                    String timezone = columns[4].trim();
                    String availabilityStatus = columns[5].trim().toUpperCase();
                    int teamId = Integer.parseInt(columns[6].trim());

                    int rosterId = rosterDAO.createRosterEntryAndApplyAssignments(userId, shiftDate, shiftStart, shiftEnd, timezone, availabilityStatus, teamId, managerId);
                    if (rosterId > 0) {
                        successCount++;
                        System.out.println("Row " + (i + 1) + " imported. Roster Id: " + rosterId);
                    } else {
                        failedCount++;
                        System.out.println("Row " + (i + 1) + " failed: Roster not created");
                    }
                } catch (Exception rowException) {
                    failedCount++;
                    System.out.println("Row " + (i + 1) + " failed: " + rowException.getMessage());
                }
            }
        } catch (Exception e) {
            CentralizedLogger.error(TaskRosterApp.class, "Failed during roster CSV import", e);
        }

        System.out.println("\nRoster import completed.\nSuccess: " + successCount + "\nFailed : " + failedCount);
    }

    private static void viewIncompleteReport() {
        List<ReportItem> incompleteItems = reportDAO.getIncompleteTasksForToday();
        System.out.println("\nEnd-of-Day Incomplete Task Report\n--------------------------------");

        if (incompleteItems.isEmpty()) {
            System.out.println("All tasks are completed. No pending items.");
            return;
        }

        for (ReportItem item : incompleteItems) {
            System.out.println("Task ID: " + item.getTaskId() + " | Task: " + item.getTaskName() + " | Employee: " + item.getEmployeeName() + " | Email: " + item.getEmployeeEmail() + " | Assignment: " + item.getAssignmentStatus() + " | Task Status: " + item.getTaskStatus());
        }
    }

    private static List<Integer> parseAssigneeIds(String input) {
        List<Integer> ids = new ArrayList<>();
        String[] parts = input.split(",");
        for (String part : parts) {
            if (!part.trim().isEmpty()) {
                ids.add(Integer.parseInt(part.trim()));
            }
        }
        return ids;
    }

    private static LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value);
        } catch (Exception ignored) {
            return LocalDate.parse(value, DateTimeFormatter.ofPattern("dd-MM-yyyy"));
        }
    }

    private static LocalDateTime parseDateTime(String value) {
        try {
            return LocalDateTime.parse(value);
        } catch (Exception ignored) {
            return LocalDateTime.parse(value, DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
        }
    }
}
