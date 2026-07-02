package com.roaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;  // Corrected: added missing statement import
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Rosters.
 * Refactored to feature robust transactional database rollback structures.
 */
public class RosterDAO {

    public int createRosterEntryAndApplyAssignments(
            int userId,
            LocalDate shiftDate,
            LocalDateTime localShiftStart,
            LocalDateTime localShiftEnd,
            String timezone,
            String availabilityStatus,
            int teamId,
            int uploadedBy
    ) {
        int rosterEntryId = 0;

        LocalDateTime shiftStartUtc = TimezoneUtil.convertLocalToUtc(localShiftStart, timezone);
        LocalDateTime shiftEndUtc = TimezoneUtil.convertLocalToUtc(localShiftEnd, timezone);

        String insertRosterSql = """
                INSERT INTO RosterEntries (
                    UserId,
                    ShiftDate,
                    ShiftStartUtc,
                    ShiftEndUtc,
                    OriginalTimezone,
                    AvailabilityStatus,
                    TeamId
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        Connection connection = null;
        try {
            connection = DBConnection.getConnection();
            // 1. Manually start transactional session (FLAW-04)
            connection.setAutoCommit(false);

            try (
                    PreparedStatement statement = connection.prepareStatement(
                            insertRosterSql,
                            Statement.RETURN_GENERATED_KEYS
                    )
            ) {
                statement.setInt(1, userId);
                statement.setObject(2, shiftDate);
                statement.setObject(3, shiftStartUtc);
                statement.setObject(4, shiftEndUtc);
                statement.setString(5, timezone);
                statement.setString(6, availabilityStatus);
                statement.setInt(7, teamId);

                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        rosterEntryId = keys.getInt(1);
                    }
                }
            }

            if ("AVAILABLE".equalsIgnoreCase(availabilityStatus)) {
                assignMatchingTasks(connection, userId, shiftStartUtc, shiftEndUtc, teamId, uploadedBy);
            } else {
                unassignMatchingTasks(connection, userId, shiftStartUtc, shiftEndUtc, teamId, uploadedBy, availabilityStatus);
            }

            insertAuditLog(
                    connection,
                    uploadedBy,
                    "ROSTER_UPLOAD",
                    "ROSTER_ENTRY",
                    rosterEntryId,
                    "Roster entry created for user id " + userId + " with status " + availabilityStatus
            );

            // 2. Commit transaction only if all previous steps succeeded
            connection.commit();

        } catch (Exception e) {
            CentralizedLogger.error(RosterDAO.class, "Failed to apply roster assignments. Transaction rolled back.", e);
            if (connection != null) {
                try {
                    connection.rollback();
                    CentralizedLogger.info(RosterDAO.class, "Explicit connection rollback completed successfully.");
                } catch (Exception rollbackEx) {
                    CentralizedLogger.error(RosterDAO.class, "CRITICAL: Connection rollback failed!", rollbackEx);
                }
            }
        } finally {
            if (connection != null) {
                try {
                    connection.setAutoCommit(true);
                    connection.close();
                } catch (Exception closeEx) {
                    CentralizedLogger.error(RosterDAO.class, "Failed to close database connection safely.", closeEx);
                }
            }
        }

        return rosterEntryId;
    }

    private void assignMatchingTasks(Connection connection, int userId, LocalDateTime shiftStartUtc, LocalDateTime shiftEndUtc, int teamId, int assignedBy) throws Exception {

        String findTasksSql = """
            SELECT Id, TaskName
            FROM Tasks
            WHERE TeamId = ?
              AND StartDateTimeUtc >= ?
              AND EndDateTimeUtc <= ?
              AND Status <> 'CANCELLED'
              AND Status <> 'COMPLETED'
            """;

        String checkAssignmentSql = """
            SELECT
                COUNT(*) AS CountValue,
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
            VALUES (?, ?, 'ASSIGNED', ?, 'ROSTER_UPLOAD')
            """;

        String reactivateAssignmentSql = """
            UPDATE TaskAssignments
            SET AssignmentStatus = 'ASSIGNED',
                UpdatedAt = SYSDATETIME(),
                AssignmentSource = 'ROSTER_UPLOAD'
            WHERE TaskId = ?
              AND UserId = ?
              AND AssignmentStatus <> 'COMPLETED'
            """;

        try (
                PreparedStatement findTasksStatement = connection.prepareStatement(findTasksSql)
        ) {

            findTasksStatement.setInt(1, teamId);
            findTasksStatement.setObject(2, shiftStartUtc);
            findTasksStatement.setObject(3, shiftEndUtc);

            try (
                    ResultSet tasks = findTasksStatement.executeQuery()
            ) {

                while (tasks.next()) {

                    int taskId = tasks.getInt("Id");

                    String taskName = tasks.getString("TaskName");

                    int existingCount = 0;
                    boolean hasCompletedAssignment = false;

                    try (
                            PreparedStatement checkStatement = connection.prepareStatement(checkAssignmentSql)
                    ) {

                        checkStatement.setInt(1, taskId);
                        checkStatement.setInt(2, userId);

                        try (
                                ResultSet checkResult = checkStatement.executeQuery()
                        ) {

                            if (checkResult.next()) {

                                existingCount = checkResult.getInt("CountValue");

                                hasCompletedAssignment = checkResult.getInt("HasCompletedAssignment") > 0;

                            }

                        }

                    }

                    boolean changed = false;
                    String auditDescription = null;

                    if (existingCount == 0) {

                        try (
                                PreparedStatement insertStatement = connection.prepareStatement(insertAssignmentSql)
                        ) {

                            insertStatement.setInt(1, taskId);
                            insertStatement.setInt(2, userId);
                            insertStatement.setInt(3, assignedBy);
                            insertStatement.executeUpdate();

                            changed = true;

                            auditDescription = "Roster auto-assigned user id " + userId + " to task " + taskName;

                        }

                    } else if (!hasCompletedAssignment) {

                        try (
                                PreparedStatement updateStatement = connection.prepareStatement(reactivateAssignmentSql)
                        ) {

                            updateStatement.setInt(1, taskId);
                            updateStatement.setInt(2, userId);

                            int updatedRows = updateStatement.executeUpdate();

                            if (updatedRows > 0) {

                                changed = true;

                                auditDescription = "Roster reactivated assignment for user id " + userId + " on task " + taskName;

                            }

                        }

                    }

                    if (changed) {

                        insertAuditLog(connection, assignedBy, "AUTO_ASSIGN_TASK", "TASK", taskId, auditDescription);

                    }

                }

            }

        }

    }
    private void unassignMatchingTasks(
            Connection connection,
            int userId,
            LocalDateTime shiftStartUtc,
            LocalDateTime shiftEndUtc,
            int teamId,
            int updatedBy,
            String reason
    ) throws Exception {

        String updateSql = """
                UPDATE ta
                SET ta.AssignmentStatus = 'UNASSIGNED',
                    ta.UpdatedAt = SYSDATETIME()
                FROM TaskAssignments ta
                INNER JOIN Tasks t ON ta.TaskId = t.Id
                WHERE ta.UserId = ?
                  AND t.TeamId = ?
                  AND t.StartDateTimeUtc >= ?
                  AND t.EndDateTimeUtc <= ?
                  AND ta.AssignmentStatus <> 'COMPLETED'
                """;

        try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
            statement.setInt(1, userId);
            statement.setInt(2, teamId);
            statement.setObject(3, shiftStartUtc);
            statement.setObject(4, shiftEndUtc);

            int rows = statement.executeUpdate();

            insertAuditLog(
                    connection,
                    updatedBy,
                    "AUTO_UNASSIGN_TASK",
                    "TASK_ASSIGNMENT",
                    userId,
                    "Roster auto-unassigned user id " + userId + ". Reason: " + reason + ". Rows updated: " + rows
            );
        }
    }

    private void insertAuditLog(
            Connection connection,
            int userId,
            String actionType,
            String entityType,
            int entityId,
            String description
    ) throws Exception {

        String sql = """
                INSERT INTO AuditLogs (
                    UserId,
                    ActionType,
                    EntityType,
                    EntityId,
                    Description
                )
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, actionType);
            statement.setString(3, entityType);
            statement.setInt(4, entityId);
            statement.setString(5, description);
            statement.executeUpdate();
        }
    }

    public List<RosterEntry> getAllRosterEntries() {
        List<RosterEntry> entries = new ArrayList<>();
        String sql = """
        SELECT Id, UserId, ShiftStartUtc, ShiftEndUtc, AvailabilityStatus, TeamId
        FROM RosterEntries
        ORDER BY ShiftStartUtc DESC
        """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql);
                ResultSet resultSet = preparedStatement.executeQuery()
        ) {
            while (resultSet.next()) {
                entries.add(
                        new RosterEntry(
                                resultSet.getInt("Id"),
                                resultSet.getInt("UserId"),
                                resultSet.getTimestamp("ShiftStartUtc").toLocalDateTime(),
                                resultSet.getTimestamp("ShiftEndUtc").toLocalDateTime(),
                                resultSet.getString("AvailabilityStatus"),
                                resultSet.getInt("TeamId")
                        )
                );
            }
        } catch (Exception e) {
            CentralizedLogger.error(RosterDAO.class, "Failed to fetch roster list", e);
        }

        return entries;
    }

    public List<RosterAvailability> getTeamAvailability() {
        List<RosterAvailability> entries = new ArrayList<>();
        String sql = """
           WITH LatestRoster AS (
               SELECT
                   r.UserId,
                   u.Name,
                   u.Email,
                   r.ShiftStartUtc,
                   r.ShiftEndUtc,
                   r.AvailabilityStatus,
                   ROW_NUMBER() OVER (
                       PARTITION BY r.UserId
                       ORDER BY r.ShiftStartUtc DESC, r.Id DESC
                   ) AS rn
               FROM RosterEntries r
               INNER JOIN Users u
                   ON r.UserId = u.Id
           )
           SELECT
               UserId,
               Name,
               Email,
               ShiftStartUtc,
               ShiftEndUtc,
               AvailabilityStatus
           FROM LatestRoster
           WHERE rn = 1
           ORDER BY Name
           """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql);
                ResultSet resultSet = preparedStatement.executeQuery()
        ) {
            while (resultSet.next()) {
                entries.add(
                        new RosterAvailability(
                                resultSet.getInt("UserId"),
                                resultSet.getString("Name"),
                                resultSet.getString("Email"),
                                resultSet.getTimestamp("ShiftStartUtc").toLocalDateTime(),
                                resultSet.getTimestamp("ShiftEndUtc").toLocalDateTime(),
                                resultSet.getString("AvailabilityStatus")
                        )
                );
            }
        } catch (Exception e) {
            CentralizedLogger.error(RosterDAO.class, "Failed to retrieve team availability metrics", e);
        }

        return entries;
    }
    public List<RosterAvailability> getTeamAvailabilityForDate(LocalDate targetDate) {

        List<RosterAvailability> entries = new ArrayList<>();

        if (targetDate == null) {
            return entries;
        }

        String sql = """
       WITH DayRoster AS (
           SELECT
               r.UserId,
               u.Name,
               u.Email,
               r.ShiftStartUtc,
               r.ShiftEndUtc,
               r.AvailabilityStatus,
               ROW_NUMBER() OVER (
                   PARTITION BY r.UserId
                   ORDER BY r.ShiftStartUtc DESC, r.Id DESC
               ) AS rn
           FROM RosterEntries r
           INNER JOIN Users u
               ON r.UserId = u.Id
           WHERE
               r.ShiftDate = ?
               AND u.IsActive = 1
       )
       SELECT
           UserId,
           Name,
           Email,
           ShiftStartUtc,
           ShiftEndUtc,
           AvailabilityStatus
       FROM DayRoster
       WHERE rn = 1
       ORDER BY Name
       """;

        try (
                Connection connection = DBConnection.getConnection();

                PreparedStatement preparedStatement = connection.prepareStatement(sql)
        ) {

            preparedStatement.setObject(1, targetDate);

            try (
                    ResultSet resultSet = preparedStatement.executeQuery()
            ) {

                while (resultSet.next()) {

                    entries.add(
                            new RosterAvailability(
                                    resultSet.getInt("UserId"),
                                    resultSet.getString("Name"),
                                    resultSet.getString("Email"),
                                    resultSet
                                            .getTimestamp("ShiftStartUtc")
                                            .toLocalDateTime(),
                                    resultSet
                                            .getTimestamp("ShiftEndUtc")
                                            .toLocalDateTime(),
                                    resultSet.getString("AvailabilityStatus")
                            )
                    );

                }

            }

        } catch (Exception e) {

            CentralizedLogger.error(RosterDAO.class, "Failed to retrieve team availability for date: " + targetDate, e);

        }

        return entries;

    }
}
