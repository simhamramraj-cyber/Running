package com.roaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Enterprise Data Access Object for Roster and Task CSV Upload Audits.
 * Upgraded to support safe single-row updates and prevent duplicate audit logging.
 */
public class UploadDAO {

    /**
     * Models a completed upload event for dashboard display.
     */
    public static class UploadHistoryItem {
        public int id;
        public String uploaderName;
        public String fileName;
        public String status;
        public int total;
        public int success;
        public int failed;
        public String timestamp;
        public String type; // "TASK_UPLOAD" or "ROSTER_UPLOAD"

        public UploadHistoryItem(int id, String uploaderName, String fileName, String status,
                                 int total, int success, int failed, String timestamp, String type) {
            this.id = id;
            this.uploaderName = uploaderName;
            this.fileName = fileName;
            this.status = status;
            this.total = total;
            this.success = success;
            this.failed = failed;
            this.timestamp = timestamp;
            this.type = type;
        }
    }

    /**
     * Models row-level failures inside a file import.
     */
    public static class RowErrorItem {
        public int id;
        public int rowNumber;
        public String errorMessage;
        public String timestamp;

        public RowErrorItem(int id, int rowNumber, String errorMessage, String timestamp) {
            this.id = id;
            this.rowNumber = rowNumber;
            this.errorMessage = errorMessage;
            this.timestamp = timestamp;
        }
    }

    /**
     * Inserts the initial PENDING upload record and returns the generated primary key ID.
     */
    public int createUploadRecord(int userId, String fileName, String type, String status, int total, int success, int failed) {
        String tableName = tableNameForUploadType(type);
        String sql = "INSERT INTO " + tableName + " (UploadedBy, FileName, UploadStatus, TotalRecords, SuccessCount, FailedCount, UploadedAt) " +
                "VALUES (?, ?, ?, ?, ?, ?, SYSDATETIME())";

        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
        ) {
            ps.setInt(1, userId);
            ps.setString(2, fileName);
            ps.setString(3, status == null ? "PENDING" : status.toUpperCase());
            ps.setInt(4, total);
            ps.setInt(5, success);
            ps.setInt(6, failed);

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            CentralizedLogger.error(UploadDAO.class, "Failed to log upload transaction record", e);
        }
        return 0;
    }

    /**
     * Upgrades the existing PENDING upload record on completion.
     * Prevents database duplicate row registration.
     */
    public boolean updateUploadStatus(int uploadId, String type, String status, int success, int failed) {
        String tableName = tableNameForUploadType(type);
        String sql = "UPDATE " + tableName + " SET UploadStatus = ?, SuccessCount = ?, FailedCount = ? WHERE Id = ?";

        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, status == null ? "FAILED" : status.toUpperCase());
            ps.setInt(2, success);
            ps.setInt(3, failed);
            ps.setInt(4, uploadId);

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            CentralizedLogger.error(UploadDAO.class, "Failed to update existing upload audit status", e);
            return false;
        }
    }

    public void logRowError(int uploadId, String type, int rowNumber, String errorMessage) {
        String sql = """
            INSERT INTO UploadErrors (UploadId, UploadType, RowNumber, ErrorMessage, CreatedAt)
            VALUES (?, ?, ?, ?, SYSDATETIME())
            """;
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, uploadId);
            ps.setString(2, normalizeUploadType(type));
            ps.setInt(3, rowNumber);
            ps.setString(4, errorMessage);
            ps.executeUpdate();
        } catch (Exception e) {
            CentralizedLogger.error(UploadDAO.class, "Failed to insert row-level parsing error", e);
        }
    }

    public List<UploadHistoryItem> getAllUploadHistory() {
        List<UploadHistoryItem> list = new ArrayList<>();
        String sql = """
            SELECT tu.Id, u.Name AS Uploader, tu.FileName, tu.UploadStatus, tu.TotalRecords, tu.SuccessCount, tu.FailedCount, tu.UploadedAt, 'TASK_UPLOAD' AS UploadType
            FROM TaskUploads tu
            INNER JOIN Users u ON tu.UploadedBy = u.Id
            UNION ALL
            SELECT ru.Id, u.Name AS Uploader, ru.FileName, ru.UploadStatus, ru.TotalRecords, ru.SuccessCount, ru.FailedCount, ru.UploadedAt, 'ROSTER_UPLOAD' AS UploadType
            FROM RosterUploads ru
            INNER JOIN Users u ON ru.UploadedBy = u.Id
            ORDER BY UploadedAt DESC
            """;

        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()
        ) {
            while (rs.next()) {
                list.add(new UploadHistoryItem(
                        rs.getInt("Id"),
                        rs.getString("Uploader"),
                        rs.getString("FileName"),
                        rs.getString("UploadStatus"),
                        rs.getInt("TotalRecords"),
                        rs.getInt("SuccessCount"),
                        rs.getInt("FailedCount"),
                        rs.getTimestamp("UploadedAt").toString(),
                        rs.getString("UploadType")
                ));
            }
        } catch (Exception e) {
            CentralizedLogger.error(UploadDAO.class, "Failed to compile global upload records", e);
        }
        return list;
    }

    public List<RowErrorItem> getErrorsForUpload(int uploadId, String type) {
        List<RowErrorItem> errors = new ArrayList<>();
        String sql = """
            SELECT Id, RowNumber, ErrorMessage, CreatedAt
            FROM UploadErrors
            WHERE UploadId = ? AND UploadType = ?
            ORDER BY RowNumber ASC
            """;

        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, uploadId);
            ps.setString(2, normalizeUploadType(type));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    errors.add(new RowErrorItem(
                            rs.getInt("Id"),
                            rs.getInt("RowNumber"),
                            rs.getString("ErrorMessage"),
                            rs.getTimestamp("CreatedAt").toString()
                    ));
                }
            }
        } catch (Exception e) {
            CentralizedLogger.error(UploadDAO.class, "Failed to retrieve row-level errors for ID: " + uploadId, e);
        }
        return errors;
    }
    private static String normalizeUploadType(String type) {

        if ("TASK_UPLOAD".equalsIgnoreCase(type)) {
            return "TASK_UPLOAD";
        }

        if ("ROSTER_UPLOAD".equalsIgnoreCase(type)) {
            return "ROSTER_UPLOAD";
        }

        throw new IllegalArgumentException("Unsupported upload type: " + type);

    }

    private static String tableNameForUploadType(String type) {

        String normalizedType = normalizeUploadType(type);

        if ("TASK_UPLOAD".equals(normalizedType)) {
            return "TaskUploads";
        }

        return "RosterUploads";

    }

}