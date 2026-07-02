package com.roaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

/**
 * Enterprise Data Access Object for Tasks.
 * Upgraded with active assignee availability validations and task dependencies.
 */
public class TaskDAO {

    /**
     * Verifies if an assignee is rostered and marked 'AVAILABLE' on the task's start date.
     * Prevents managers from manually assigning tasks to workers on Week Off (WO) or Leave (PTO).
     */
    public boolean isUserAvailableForTask(int userId, LocalDateTime startUtc) {
        String sql = """
            SELECT AvailabilityStatus FROM RosterEntries
            WHERE UserId = ? AND ShiftDate = CAST(? AS DATE)
            """;
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, userId);
            ps.setObject(2, startUtc);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String status = rs.getString("AvailabilityStatus");
                    return "AVAILABLE".equalsIgnoreCase(status);
                }
            }
        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to verify assignee availability: " + userId, e);
        }
        return true; // Flexible fallback: If no shift is logged yet, allow assignment.
    }

    public int createTaskWithAssignments(String taskName, String description, String taskType, String priority, LocalDateTime localStartDateTime, LocalDateTime localEndDateTime, String timezone, int createdBy, int teamId, List<Integer> assigneeIds) {

      LocalDateTime startUtc = TimezoneUtil.convertLocalToUtc(localStartDateTime, timezone);

        LocalDateTime endUtc = TimezoneUtil.convertLocalToUtc(localEndDateTime, timezone);

        // ─── CRITICAL SECURITY CHECK: PREVENT MANUAL ASSIGNMENTS TO UNAVAILABLE EMPLOYEES ───
        for (Integer userId : assigneeIds) {
            if (!isUserAvailableForTask(userId, startUtc)) {
                CentralizedLogger.warn(TaskDAO.class, "Assignment Blocked: User ID #" + userId + " is on leave or week off during this shift.");
                return 0; // Abort creation cleanly
            }
        }

        String insertTaskSql = """
            INSERT INTO Tasks (
                TaskName, Description, TaskType, Priority,
                StartDateTimeUtc, EndDateTimeUtc, Status, CreatedBy, TeamId
            )
            VALUES (?, ?, ?, ?, ?, ?, 'PENDING', ?, ?)
            """;

        String insertAssignmentSql = """
            INSERT INTO TaskAssignments (
                TaskId, UserId, AssignmentStatus, AssignedBy, AssignmentSource
            )
            VALUES (?, ?, 'ASSIGNED', ?, 'MANUAL')
            """;

        int createdTaskId = 0;

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);

            try (
                    PreparedStatement taskStatement = connection.prepareStatement(
                            insertTaskSql,
                            Statement.RETURN_GENERATED_KEYS
                    )
            ) {
                taskStatement.setString(1, taskName);
                taskStatement.setString(2, description);
                taskStatement.setString(3, taskType);
                taskStatement.setString(4, priority);
                taskStatement.setObject(5, startUtc);
                taskStatement.setObject(6, endUtc);
                taskStatement.setInt(7, createdBy);
                taskStatement.setInt(8, teamId);

                taskStatement.executeUpdate();

                try (ResultSet generatedKeys = taskStatement.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        createdTaskId = generatedKeys.getInt(1);
                    }
                }
            }

            if (createdTaskId == 0) {
                connection.rollback();
                return 0;
            }

            for (Integer assigneeId : assigneeIds) {
                try (PreparedStatement assignmentStatement = connection.prepareStatement(insertAssignmentSql)) {
                    assignmentStatement.setInt(1, createdTaskId);
                    assignmentStatement.setInt(2, assigneeId);
                    assignmentStatement.setInt(3, createdBy);
                    assignmentStatement.executeUpdate();
                }
            }

            connection.commit();

        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to create task with assignments", e);
        }

        return createdTaskId;
    }

    public List<CalendarTask> getCalendarTasksByUserAndRange(
            int userId,
            String selectedTimezone,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        List<CalendarTask> calendarTasks = new ArrayList<>();

        String sql = """
            SELECT
                t.Id,
                t.TaskName,
                t.Priority,
                t.Status,
                t.StartDateTimeUtc,
                t.EndDateTimeUtc
            FROM Tasks t
            INNER JOIN TaskAssignments ta ON t.Id = ta.TaskId
            WHERE ta.UserId = ?
              AND ta.AssignmentStatus <> 'UNASSIGNED'
              AND CAST(t.StartDateTimeUtc AS DATE) BETWEEN ? AND ?
            ORDER BY t.StartDateTimeUtc
            """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql)
        ) {
            preparedStatement.setInt(1, userId);
            preparedStatement.setObject(2, fromDate);
            preparedStatement.setObject(3, toDate);

            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                LocalDateTime startUtc = resultSet.getTimestamp("StartDateTimeUtc").toLocalDateTime();
                LocalDateTime endUtc = resultSet.getTimestamp("EndDateTimeUtc").toLocalDateTime();

                String startDisplay = TimezoneUtil.convertUtcToTimezone(startUtc, selectedTimezone);
                String endDisplay = TimezoneUtil.convertUtcToTimezone(endUtc, selectedTimezone);

                String startIso = TimezoneUtil.convertUtcToIso(startUtc, selectedTimezone);
                String endIso = TimezoneUtil.convertUtcToIso(endUtc, selectedTimezone);

                calendarTasks.add(
                        new CalendarTask(
                                resultSet.getInt("Id"),
                                resultSet.getString("TaskName"),
                                resultSet.getString("Priority"),
                                resultSet.getString("Status"),
                                startDisplay,
                                endDisplay,
                                startIso,
                                endIso
                        )
                );
            }

        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to fetch calendar tasks by range", e);
        }

        return calendarTasks;
    }

    public List<Task> getTasksByUserId(int userId) {
        List<Task> tasks = new ArrayList<>();

        String sql = """
                SELECT
                    t.Id,
                    t.TaskName,
                    t.Description,
                    t.TaskType,
                    t.Priority,
                    t.StartDateTimeUtc,
                    t.EndDateTimeUtc,
                    t.Status
                FROM Tasks t
                INNER JOIN TaskAssignments ta ON t.Id = ta.TaskId
                WHERE ta.UserId = ?
                  AND ta.AssignmentStatus <> 'UNASSIGNED'
                ORDER BY t.StartDateTimeUtc
                """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql)
        ) {
            preparedStatement.setInt(1, userId);

            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                Task task = new Task(
                        resultSet.getInt("Id"),
                        resultSet.getString("TaskName"),
                        resultSet.getString("Description"),
                        resultSet.getString("TaskType"),
                        resultSet.getString("Priority"),
                        resultSet.getTimestamp("StartDateTimeUtc").toLocalDateTime(),
                        resultSet.getTimestamp("EndDateTimeUtc").toLocalDateTime(),
                        resultSet.getString("Status")
                );

                tasks.add(task);
            }

            resultSet.close();

        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to retrieve tasks by user ID: " + userId, e);
        }

        return tasks;
    }

    public boolean markAssignmentCompleted(int taskId, int userId) {
        String sql = """
                UPDATE TaskAssignments
                SET AssignmentStatus = 'COMPLETED',
                    CompletedAt = SYSDATETIME(),
                    UpdatedAt = SYSDATETIME()
                WHERE TaskId = ?
                  AND UserId = ?
                  AND AssignmentStatus <> 'UNASSIGNED'
                """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql)
        ) {
            preparedStatement.setInt(1, taskId);
            preparedStatement.setInt(2, userId);

            int rowsUpdated = preparedStatement.executeUpdate();

            if (rowsUpdated > 0) {
                updateMainTaskStatusIfAllCompleted(taskId);
                return true;
            }

        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to complete task assignment", e);
        }

        return false;
    }

    public List<CalendarTask> getCalendarTasksByUser(
            int userId,
            String selectedTimezone,
            String rangeType
    ) {
        List<CalendarTask> calendarTasks = new ArrayList<>();
        String dateFilter = "";

        if ("DAY".equalsIgnoreCase(rangeType)) {
            dateFilter = "AND CAST(t.StartDateTimeUtc AS DATE) = CAST(GETUTCDATE() AS DATE)";
        } else if ("WEEK".equalsIgnoreCase(rangeType)) {
            dateFilter = """
                AND t.StartDateTimeUtc >= DATEADD(DAY, -7, GETUTCDATE())
                AND t.StartDateTimeUtc <= DATEADD(DAY, 7, GETUTCDATE())
                """;
        } else if ("MONTH".equalsIgnoreCase(rangeType)) {
            dateFilter = """
                AND MONTH(t.StartDateTimeUtc) = MONTH(GETUTCDATE())
                AND YEAR(t.StartDateTimeUtc) = YEAR(GETUTCDATE())
                """;
        }

        String sql = """
            SELECT
                t.Id,
                t.TaskName,
                t.Priority,
                t.Status,
                t.StartDateTimeUtc,
                t.EndDateTimeUtc
            FROM Tasks t
            INNER JOIN TaskAssignments ta ON t.Id = ta.TaskId
            WHERE ta.UserId = ?
              AND ta.AssignmentStatus <> 'UNASSIGNED'
            """ + dateFilter + """
            ORDER BY t.StartDateTimeUtc
            """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql)
        ) {
            preparedStatement.setInt(1, userId);
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                LocalDateTime startUtc = resultSet.getTimestamp("StartDateTimeUtc").toLocalDateTime();
                LocalDateTime endUtc = resultSet.getTimestamp("EndDateTimeUtc").toLocalDateTime();

                String startDisplay = TimezoneUtil.convertUtcToTimezone(startUtc, selectedTimezone);
                String endDisplay = TimezoneUtil.convertUtcToTimezone(endUtc, selectedTimezone);

                String startIso = TimezoneUtil.convertUtcToIso(startUtc, selectedTimezone);
                String endIso = TimezoneUtil.convertUtcToIso(endUtc, selectedTimezone);

                calendarTasks.add(
                        new CalendarTask(
                                resultSet.getInt("Id"),
                                resultSet.getString("TaskName"),
                                resultSet.getString("Priority"),
                                resultSet.getString("Status"),
                                startDisplay,
                                endDisplay,
                                startIso,
                                endIso
                        )
                );
            }
        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to fetch calendar tasks", e);
        }

        return calendarTasks;
    }

    /**
     * ─── CRITICAL CONCURRENCY AND AUDITING UPGRADE: TASK STATUS CALCULATOR (FLAW-03) ───
     * Evaluates child assignments. If an assignee is marked UNASSIGNED, the main task status
     * correctly falls back to PENDING instead of ghost completing.
     */
    private void updateMainTaskStatusIfAllCompleted(int taskId) {
        String assigneesCountSql = """
                SELECT COUNT(*) AS TotalCount,
                       SUM(CASE WHEN AssignmentStatus = 'COMPLETED' THEN 1 ELSE 0 END) AS CompletedCount,
                       SUM(CASE WHEN AssignmentStatus = 'UNASSIGNED' THEN 1 ELSE 0 END) AS UnassignedCount
                FROM TaskAssignments
                WHERE TaskId = ?
                """;

        String updateSql = """
                UPDATE Tasks
                SET Status = ?, UpdatedAt = SYSDATETIME()
                WHERE Id = ?
                """;

        try (Connection connection = DBConnection.getConnection()) {
            int total = 0, completed = 0, unassigned = 0;

            try (PreparedStatement countStatement = connection.prepareStatement(assigneesCountSql)) {
                countStatement.setInt(1, taskId);
                try (ResultSet resultSet = countStatement.executeQuery()) {
                    if (resultSet.next()) {
                        total = resultSet.getInt("TotalCount");
                        completed = resultSet.getInt("CompletedCount");
                        unassigned = resultSet.getInt("UnassignedCount");
                    }
                }
            }

            String targetStatus = "PENDING";
            if (total > 0) {
                if (unassigned == total) {
                    targetStatus = "PENDING";
                } else if (completed + unassigned == total) {
                    targetStatus = "COMPLETED";
                } else {
                    targetStatus = "IN_PROGRESS";
                }
            }

            try (PreparedStatement updateStatement = connection.prepareStatement(updateSql)) {
                updateStatement.setString(1, targetStatus);
                updateStatement.setInt(2, taskId);
                updateStatement.executeUpdate();
            }

        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to evaluate task update completeness", e);
        }
    }

    public List<Task> getAllTasks() {
        List<Task> tasks = new ArrayList<>();

        String sql = """
        SELECT
            Id,
            TaskName,
            Description,
            TaskType,
            Priority,
            StartDateTimeUtc,
            EndDateTimeUtc,
            Status
        FROM Tasks
        ORDER BY StartDateTimeUtc DESC
        """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql)
        ) {
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                tasks.add(
                        new Task(
                                resultSet.getInt("Id"),
                                resultSet.getString("TaskName"),
                                resultSet.getString("Description"),
                                resultSet.getString("TaskType"),
                                resultSet.getString("Priority"),
                                resultSet.getTimestamp("StartDateTimeUtc").toLocalDateTime(),
                                resultSet.getTimestamp("EndDateTimeUtc").toLocalDateTime(),
                                resultSet.getString("Status")
                        )
                );
            }
        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to retrieve master list of tasks", e);
        }

        return tasks;
    }

    public boolean reassignTask(
            int taskId,
            int newUserId,
            int managerId
    ) {
        String unassignSql = """
        UPDATE TaskAssignments
        SET AssignmentStatus = 'UNASSIGNED',
            UpdatedAt = SYSDATETIME()
        WHERE TaskId = ?
          AND AssignmentStatus <> 'COMPLETED'
        """;

        String assignSql = """
        INSERT INTO TaskAssignments (
            TaskId,
            UserId,
            AssignmentStatus,
            AssignedBy,
            AssignmentSource
        )
        VALUES (
            ?, ?, 'ASSIGNED', ?, 'MANAGER_REASSIGN'
        )
        """;

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement unassign = connection.prepareStatement(unassignSql)) {
                unassign.setInt(1, taskId);
                unassign.executeUpdate();
            }

            try (PreparedStatement assign = connection.prepareStatement(assignSql)) {
                assign.setInt(1, taskId);
                assign.setInt(2, newUserId);
                assign.setInt(3, managerId);
                assign.executeUpdate();
            }

            connection.commit();
            return true;

        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed task reassignment operation", e);
        }

        return false;
    }

    public Task getTaskById(int taskId) {
        String sql = """
        SELECT
            Id,
            TaskName,
            Description,
            TaskType,
            Priority,
            StartDateTimeUtc,
            EndDateTimeUtc,
            Status
        FROM Tasks
        WHERE Id = ?
        """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql)
        ) {
            preparedStatement.setInt(1, taskId);
            ResultSet resultSet = preparedStatement.executeQuery();

            if (resultSet.next()) {
                return new Task(
                        resultSet.getInt("Id"),
                        resultSet.getString("TaskName"),
                        resultSet.getString("Description"),
                        resultSet.getString("TaskType"),
                        resultSet.getString("Priority"),
                        resultSet.getTimestamp("StartDateTimeUtc").toLocalDateTime(),
                        resultSet.getTimestamp("EndDateTimeUtc").toLocalDateTime(),
                        resultSet.getString("Status")
                );
            }
        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to retrieve task by ID: " + taskId, e);
        }

        return null;
    }
    public boolean taskAlreadyExists(
            String taskName,
            LocalDateTime startUtc
    ) {

        String sql = """
        SELECT COUNT(*)
        FROM Tasks
        WHERE LOWER(TaskName) = LOWER(?)
          AND StartDateTimeUtc = ?
        """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement ps =
                        connection.prepareStatement(sql)
        ) {

            ps.setString(1, taskName.trim());
            ps.setObject(2, startUtc);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }

            }

        } catch (Exception e) {
            CentralizedLogger.error(
                    TaskDAO.class,
                    "Failed checking duplicate task.",
                    e
            );
        }

        return false;
    }

    public boolean updateTask(
            int taskId,
            String taskName,
            String description,
            String taskType,
            String priority,
            LocalDateTime startDateTimeUtc,
            LocalDateTime endDateTimeUtc,
            String status,
            List<Integer> newAssigneeIds,
            int updatedBy
    ) {

        if (newAssigneeIds == null || newAssigneeIds.isEmpty()) {

            CentralizedLogger.warn(
                    TaskDAO.class,
                    "Task update blocked because no assignees were supplied for task id: "
                            + taskId
            );

            return false;

        }

        List<Integer> uniqueAssigneeIds =
                new ArrayList<>();

        for (Integer assigneeId : newAssigneeIds) {

            if (assigneeId == null || assigneeId <= 0) {
                continue;
            }

            if (!uniqueAssigneeIds.contains(assigneeId)) {
                uniqueAssigneeIds.add(assigneeId);
            }

        }

        if (uniqueAssigneeIds.isEmpty()) {

            CentralizedLogger.warn(
                    TaskDAO.class,
                    "Task update blocked because assignee ids were invalid for task id: "
                            + taskId
            );

            return false;

        }

        for (Integer assigneeId : uniqueAssigneeIds) {

            if (!isUserAvailableForTask(assigneeId, startDateTimeUtc)) {

                CentralizedLogger.warn(
                        TaskDAO.class,
                        "Task update blocked. User ID #"
                                + assigneeId
                                + " is unavailable for task id: "
                                + taskId
                );

                return false;

            }

        }

        String updateTaskSql = """
        UPDATE Tasks
        SET
            TaskName = ?,
            Description = ?,
            TaskType = ?,
            Priority = ?,
            StartDateTimeUtc = ?,
            EndDateTimeUtc = ?,
            Status = ?,
            UpdatedAt = SYSDATETIME()
        WHERE Id = ?
        """;

        String checkAssignmentSql = """
        SELECT
            COUNT(*) AS AssignmentCount,
            MAX(
                CASE
                    WHEN AssignmentStatus = 'COMPLETED'
                    THEN 1
                    ELSE 0
                END
            ) AS HasCompletedAssignment
        FROM TaskAssignments
        WHERE TaskId = ?
          AND UserId = ?
        """;

        String insertAssignmentSql = """
        INSERT INTO TaskAssignments (
            TaskId,
            UserId,
            AssignmentStatus,
            AssignedBy,
            AssignmentSource
        )
        VALUES (?, ?, 'ASSIGNED', ?, 'MANUAL')
        """;

        String reactivateAssignmentSql = """
        UPDATE TaskAssignments
        SET
            AssignmentStatus = 'ASSIGNED',
            AssignedBy = ?,
            AssignmentSource = 'MANUAL',
            UpdatedAt = SYSDATETIME()
        WHERE TaskId = ?
          AND UserId = ?
          AND AssignmentStatus <> 'COMPLETED'
        """;

        String currentAssigneesSql = """
        SELECT DISTINCT UserId
        FROM TaskAssignments
        WHERE TaskId = ?
        """;

        String unassignRemovedSql = """
        UPDATE TaskAssignments
        SET
            AssignmentStatus = 'UNASSIGNED',
            UpdatedAt = SYSDATETIME()
        WHERE TaskId = ?
          AND UserId = ?
          AND AssignmentStatus <> 'COMPLETED'
        """;

        try (
                Connection connection =
                        DBConnection.getConnection()
        ) {

            connection.setAutoCommit(false);

            try {

                try (
                        PreparedStatement taskStatement =
                                connection.prepareStatement(updateTaskSql)
                ) {

                    taskStatement.setString(1, taskName);
                    taskStatement.setString(2, description);
                    taskStatement.setString(3, taskType);
                    taskStatement.setString(4, priority);
                    taskStatement.setObject(5, startDateTimeUtc);
                    taskStatement.setObject(6, endDateTimeUtc);
                    taskStatement.setString(7, status);
                    taskStatement.setInt(8, taskId);

                    int updatedRows =
                            taskStatement.executeUpdate();

                    if (updatedRows == 0) {

                        connection.rollback();

                        CentralizedLogger.warn(
                                TaskDAO.class,
                                "Task update failed because task was not found. Task id: "
                                        + taskId
                        );

                        return false;

                    }

                }

                for (Integer assigneeId : uniqueAssigneeIds) {

                    int assignmentCount = 0;
                    boolean hasCompletedAssignment = false;

                    try (
                            PreparedStatement checkStatement =
                                    connection.prepareStatement(checkAssignmentSql)
                    ) {

                        checkStatement.setInt(1, taskId);
                        checkStatement.setInt(2, assigneeId);

                        try (
                                ResultSet resultSet =
                                        checkStatement.executeQuery()
                        ) {

                            if (resultSet.next()) {

                                assignmentCount =
                                        resultSet.getInt("AssignmentCount");

                                hasCompletedAssignment =
                                        resultSet.getInt("HasCompletedAssignment") > 0;

                            }

                        }

                    }

                    if (assignmentCount == 0) {

                        try (
                                PreparedStatement insertStatement =
                                        connection.prepareStatement(insertAssignmentSql)
                        ) {

                            insertStatement.setInt(1, taskId);
                            insertStatement.setInt(2, assigneeId);
                            insertStatement.setInt(3, updatedBy);
                            insertStatement.executeUpdate();

                        }

                    } else if (!hasCompletedAssignment) {

                        try (
                                PreparedStatement reactivateStatement =
                                        connection.prepareStatement(reactivateAssignmentSql)
                        ) {

                            reactivateStatement.setInt(1, updatedBy);
                            reactivateStatement.setInt(2, taskId);
                            reactivateStatement.setInt(3, assigneeId);
                            reactivateStatement.executeUpdate();

                        }

                    }

                }

                List<Integer> existingAssigneeIds =
                        new ArrayList<>();

                try (
                        PreparedStatement currentStatement =
                                connection.prepareStatement(currentAssigneesSql)
                ) {

                    currentStatement.setInt(1, taskId);

                    try (
                            ResultSet resultSet =
                                    currentStatement.executeQuery()
                    ) {

                        while (resultSet.next()) {
                            existingAssigneeIds.add(
                                    resultSet.getInt("UserId")
                            );
                        }

                    }

                }

                for (Integer existingAssigneeId : existingAssigneeIds) {

                    if (uniqueAssigneeIds.contains(existingAssigneeId)) {
                        continue;
                    }

                    try (
                            PreparedStatement unassignStatement =
                                    connection.prepareStatement(unassignRemovedSql)
                    ) {

                        unassignStatement.setInt(1, taskId);
                        unassignStatement.setInt(2, existingAssigneeId);
                        unassignStatement.executeUpdate();

                    }

                }

                connection.commit();

                CentralizedLogger.info(
                        TaskDAO.class,
                        "Task updated without deleting assignment history. Task id: "
                                + taskId
                );

                return true;

            } catch (Exception transactionException) {

                connection.rollback();
                throw transactionException;

            }

        } catch (Exception e) {

            CentralizedLogger.error(
                    TaskDAO.class,
                    "Failed to update task while preserving assignment history.",
                    e
            );

        }

        return false;

    }


    public boolean deleteTask(int taskId) {
        String nullifyNotificationsSql = """
            UPDATE Notifications
            SET RelatedTaskId = NULL
            WHERE RelatedTaskId = ?
            """;

        String deleteDependenciesSql = """
            DELETE FROM TaskDependencies
            WHERE TaskId = ? OR DependsOnTaskId = ?
            """;

        String deleteCommentsSql = """
            DELETE FROM TaskComments
            WHERE TaskId = ?
            """;

        String deleteAttachmentsSql = """
            DELETE FROM TaskAttachments
            WHERE TaskId = ?
            """;

        String deleteRecurrenceSql = """
            DELETE FROM TaskRecurrence
            WHERE TaskId = ?
            """;

        String deleteReportItemsSql = """
            DELETE FROM DailyReportItems
            WHERE TaskId = ?
            """;

        String deleteAssignmentsSql = """
            DELETE FROM TaskAssignments
            WHERE TaskId = ?
            """;

        String deleteTaskSql = """
            DELETE FROM Tasks
            WHERE Id = ?
            """;

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                try (PreparedStatement ps = connection.prepareStatement(nullifyNotificationsSql)) {
                    ps.setInt(1, taskId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = connection.prepareStatement(deleteDependenciesSql)) {
                    ps.setInt(1, taskId);
                    ps.setInt(2, taskId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = connection.prepareStatement(deleteCommentsSql)) {
                    ps.setInt(1, taskId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = connection.prepareStatement(deleteAttachmentsSql)) {
                    ps.setInt(1, taskId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = connection.prepareStatement(deleteRecurrenceSql)) {
                    ps.setInt(1, taskId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = connection.prepareStatement(deleteReportItemsSql)) {
                    ps.setInt(1, taskId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = connection.prepareStatement(deleteAssignmentsSql)) {
                    ps.setInt(1, taskId);
                    ps.executeUpdate();
                }

                int rowsDeleted;
                try (PreparedStatement ps = connection.prepareStatement(deleteTaskSql)) {
                    ps.setInt(1, taskId);
                    rowsDeleted = ps.executeUpdate();
                }

                connection.commit();
                return rowsDeleted > 0;

            } catch (Exception transactionException) {
                connection.rollback();
                throw transactionException;
            }

        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to delete task ID: " + taskId, e);
        }

        return false;
    }

    public List<CalendarTask> getAllCalendarTasks(String timezone) {
        List<CalendarTask> tasks = new ArrayList<>();
        String sql = """
        SELECT Id, TaskName, Priority, Status, StartDateTimeUtc, EndDateTimeUtc
        FROM Tasks
        ORDER BY StartDateTimeUtc
        """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql);
                ResultSet resultSet = preparedStatement.executeQuery()
        ) {
            while (resultSet.next()) {
                LocalDateTime startUtc = resultSet.getTimestamp("StartDateTimeUtc").toLocalDateTime();
                LocalDateTime endUtc = resultSet.getTimestamp("EndDateTimeUtc").toLocalDateTime();

                String startDisplay = TimezoneUtil.convertUtcToTimezone(startUtc, timezone);
                String endDisplay = TimezoneUtil.convertUtcToTimezone(endUtc, timezone);

                String startIso = TimezoneUtil.convertUtcToIso(startUtc, timezone);
                String endIso = TimezoneUtil.convertUtcToIso(endUtc, timezone);

                tasks.add(
                        new CalendarTask(
                                resultSet.getInt("Id"),
                                resultSet.getString("TaskName"),
                                resultSet.getString("Priority"),
                                resultSet.getString("Status"),
                                startDisplay,
                                endDisplay,
                                startIso,
                                endIso
                        )
                );
            }
        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to fetch all calendar tasks", e);
        }

        return tasks;
    }

    public void createTaskDependency(int taskId, int dependsOnTaskId) {
        String sql = "INSERT INTO TaskDependencies (TaskId, DependsOnTaskId, DependencyType) VALUES (?, ?, 'FINISH_TO_START')";
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, taskId);
            ps.setInt(2, dependsOnTaskId);
            ps.executeUpdate();
        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to create task dependency mapping", e);
        }
    }

    public List<Integer> getAssigneeIdsByTaskId(int taskId) {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT UserId FROM TaskAssignments WHERE TaskId = ? AND AssignmentStatus <> 'UNASSIGNED'";
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, taskId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("UserId"));
                }
            }
        } catch (Exception e) {
            CentralizedLogger.error(TaskDAO.class, "Failed to retrieve assignee IDs for Task ID: " + taskId, e);
        }
        return ids;
    }
}
