package com.roaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.*;
import java.sql.Statement;

public class ReportDAO {

    public List<ReportItem> getIncompleteTasksForToday() {
        List<ReportItem> reportItems = new ArrayList<>();

        String sql = """
                SELECT
                    t.Id AS TaskId,
                    t.TaskName,
                    u.Name AS EmployeeName,
                    u.Email AS EmployeeEmail,
                    ta.AssignmentStatus,
                    t.Status AS TaskStatus
                FROM TaskAssignments ta
                INNER JOIN Tasks t ON ta.TaskId = t.Id
                INNER JOIN Users u ON ta.UserId = u.Id
                WHERE CAST(t.StartDateTimeUtc AS DATE) = CAST(SYSUTCDATETIME() AS DATE)
                  AND ta.AssignmentStatus <> 'COMPLETED'
                  AND ta.AssignmentStatus <> 'UNASSIGNED'
                ORDER BY t.StartDateTimeUtc, t.TaskName, u.Name
                """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql)
        ) {
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                ReportItem item = new ReportItem(
                        resultSet.getInt("TaskId"),
                        resultSet.getString("TaskName"),
                        resultSet.getString("EmployeeName"),
                        resultSet.getString("EmployeeEmail"),
                        resultSet.getString("AssignmentStatus"),
                        resultSet.getString("TaskStatus")
                );

                reportItems.add(item);
            }

            resultSet.close();

        } catch (Exception e) {
            CentralizedLogger.error(ReportDAO.class, "Failed to retrieve incomplete tasks for today", e);
        }

        return reportItems;
    }

    public void saveDailyReport(int generatedByUserId) {

        String insertReportSql = """
            INSERT INTO DailyReports (
                ReportDate,
                TotalTasks,
                CompletedTasks,
                IncompleteTasks,
                OverdueTasks,
                EmailSent,
                GeneratedBy
            )
            VALUES (
                CAST(SYSUTCDATETIME() AS DATE),
                (SELECT COUNT(*) FROM Tasks WHERE CAST(StartDateTimeUtc AS DATE) = CAST(SYSUTCDATETIME() AS DATE)),
                (SELECT COUNT(*) FROM Tasks WHERE CAST(StartDateTimeUtc AS DATE) = CAST(SYSUTCDATETIME() AS DATE) AND Status = 'COMPLETED'),
                (SELECT COUNT(*) FROM Tasks WHERE CAST(StartDateTimeUtc AS DATE) = CAST(SYSUTCDATETIME() AS DATE) AND Status <> 'COMPLETED'),
                (SELECT COUNT(*) FROM Tasks WHERE CAST(EndDateTimeUtc AS DATE) = CAST(SYSUTCDATETIME() AS DATE) AND Status <> 'COMPLETED' AND EndDateTimeUtc < SYSUTCDATETIME()),
                0,
                ?
            )
            """;

        String insertItemsSql = """
            INSERT INTO DailyReportItems (
                ReportId,
                TaskId,
                UserId,
                AssignmentStatus,
                Remarks
            )
            SELECT
                ?,
                t.Id,
                u.Id,
                ta.AssignmentStatus,
                CONCAT('Incomplete task for ', u.Email)
            FROM TaskAssignments ta
            INNER JOIN Tasks t
                ON ta.TaskId = t.Id
            INNER JOIN Users u
                ON ta.UserId = u.Id
            WHERE CAST(t.StartDateTimeUtc AS DATE) = CAST(SYSUTCDATETIME() AS DATE)
              AND ta.AssignmentStatus <> 'COMPLETED'
              AND ta.AssignmentStatus <> 'UNASSIGNED'
            """;

        Connection connection = null;

        try {

            connection = DBConnection.getConnection();

            connection.setAutoCommit(false);

            int reportId = 0;

            try (
                    PreparedStatement reportStatement = connection.prepareStatement(insertReportSql, Statement.RETURN_GENERATED_KEYS)
            ) {

                reportStatement.setInt(1, generatedByUserId);

                reportStatement.executeUpdate();

                try (
                        ResultSet keys = reportStatement.getGeneratedKeys()
                ) {

                    if (keys.next()) {
                        reportId = keys.getInt(1);
                    }

                }

            }

            if (reportId <= 0) {
                throw new IllegalStateException("Daily report was inserted but generated report id was not returned.");
            }

            try (
                    PreparedStatement itemStatement = connection.prepareStatement(insertItemsSql)
            ) {

                itemStatement.setInt(1, reportId);

                itemStatement.executeUpdate();

            }

            connection.commit();

            CentralizedLogger.info(ReportDAO.class, "Daily report saved successfully. Report Id: " + reportId);

        } catch (Exception e) {

            if (connection != null) {

                try {

                    connection.rollback();

                } catch (Exception rollbackException) {

                    CentralizedLogger.error(ReportDAO.class, "Failed to rollback daily report transaction.", rollbackException);

                }

            }

            CentralizedLogger.error(ReportDAO.class, "Failed to save daily report summary.", e);

        } finally {

            if (connection != null) {

                try {

                    connection.setAutoCommit(true);
                    connection.close();

                } catch (Exception closeException) {

                    CentralizedLogger.error(ReportDAO.class, "Failed to close daily report database connection.", closeException);

                }

            }

        }

    }
    public List<DailyReportSummary> getReportHistory() {

        List<DailyReportSummary> reports = new ArrayList<>();

        String sql = """
            SELECT

                dr.Id,

                dr.ReportDate,

                dr.TotalTasks,

                dr.CompletedTasks,

                dr.IncompleteTasks,

                dr.OverdueTasks,

                u.Name AS GeneratedBy

            FROM DailyReports dr

            INNER JOIN Users u
                ON dr.GeneratedBy = u.Id

            ORDER BY
                dr.ReportDate DESC,
                dr.Id DESC
            """;

        try (

                Connection connection = DBConnection.getConnection();

                PreparedStatement statement = connection.prepareStatement(sql);

                ResultSet resultSet = statement.executeQuery()

        ) {

            while (resultSet.next()) {

                reports.add(

                        new DailyReportSummary(

                                resultSet.getInt("Id"),

                                resultSet
                                        .getDate("ReportDate")
                                        .toLocalDate(),

                                resultSet.getInt("TotalTasks"),

                                resultSet.getInt("CompletedTasks"),

                                resultSet.getInt("IncompleteTasks"),

                                resultSet.getInt("OverdueTasks"),

                                resultSet.getString("GeneratedBy")

                        )

                );

            }

        }

        catch (Exception ex) {

            CentralizedLogger.error(ReportDAO.class, "Failed to retrieve report history.", ex);

        }

        return reports;

    }
}