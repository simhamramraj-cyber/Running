package com.roaster;

import com.roaster.manager.LiveOperation;
import com.roaster.manager.TimelineEvent;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class OperationsDAO {

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm");

    /**
     * Returns today's active live operations
     * displayed inside the Manager Operations Center.
     */
    public List<LiveOperation> getLiveOperations() {

        List<LiveOperation> operations =
                new ArrayList<>();

        String sql = """
                SELECT
                    u.Name AS EmployeeName,
                    t.TaskName,
                    ta.AssignmentStatus,
                    t.Status AS TaskStatus
                FROM TaskAssignments ta
                INNER JOIN Users u
                    ON ta.UserId = u.Id
                INNER JOIN Tasks t
                    ON ta.TaskId = t.Id
                WHERE
                    ta.AssignmentStatus <> 'UNASSIGNED'
                    AND CAST(t.StartDateTimeUtc AS DATE)
                        = CAST(SYSUTCDATETIME() AS DATE)
                    AND t.Status <> 'COMPLETED'
                ORDER BY
                    t.StartDateTimeUtc,
                    u.Name
                """;

        try (
                Connection connection =
                        DBConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet resultSet =
                        statement.executeQuery()
        ) {

            while (resultSet.next()) {

                operations.add(
                        new LiveOperation(
                                resultSet.getString("EmployeeName"),
                                resultSet.getString("TaskName"),
                                resultSet.getString("AssignmentStatus"),
                                resultSet.getString("TaskStatus")
                        )
                );

            }

        } catch (Exception ex) {

            CentralizedLogger.error(
                    OperationsDAO.class,
                    "Failed to retrieve live operations.",
                    ex
            );

        }

        return operations;

    }

    /**
     * Returns today's full timeline.
     */
    public List<TimelineEvent> getTodayTimeline() {

        List<TimelineEvent> events =
                new ArrayList<>();

        String sql = """
                SELECT
                    t.StartDateTimeUtc,
                    t.TaskName,
                    u.Name AS EmployeeName,
                    t.Status AS TaskStatus
                FROM Tasks t
                INNER JOIN TaskAssignments ta
                    ON ta.TaskId = t.Id
                INNER JOIN Users u
                    ON u.Id = ta.UserId
                WHERE
                    CAST(t.StartDateTimeUtc AS DATE)
                        = CAST(SYSUTCDATETIME() AS DATE)
                    AND ta.AssignmentStatus <> 'UNASSIGNED'
                ORDER BY
                    t.StartDateTimeUtc,
                    u.Name
                """;

        try (
                Connection connection =
                        DBConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet resultSet =
                        statement.executeQuery()
        ) {

            while (resultSet.next()) {

                Timestamp timestamp =
                        resultSet.getTimestamp("StartDateTimeUtc");

                String time =
                        timestamp == null
                                ? ""
                                : timestamp
                                .toLocalDateTime()
                                .toLocalTime()
                                .format(TIME_FORMATTER);

                events.add(
                        new TimelineEvent(
                                time,
                                resultSet.getString("TaskName"),
                                resultSet.getString("EmployeeName"),
                                resultSet.getString("TaskStatus")
                        )
                );

            }

        } catch (Exception ex) {

            CentralizedLogger.error(
                    OperationsDAO.class,
                    "Failed to retrieve today's timeline.",
                    ex
            );

        }

        return events;

    }

}