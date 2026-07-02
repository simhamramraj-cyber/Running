package com.roaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * Enterprise Application Settings Manager.
 * Reads and updates global configurations from the AppSettings schema table.
 */
public class SettingsDAO {

    public static String getSetting(String key) {
        String sql = "SELECT SettingValue FROM AppSettings WHERE SettingKey = ?";
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("SettingValue");
                }
            }
        } catch (Exception e) {
            CentralizedLogger.error(SettingsDAO.class, "Failed to retrieve configuration setting: " + key, e);
        }
        return "";
    }

    public static boolean updateSetting(String key, String value) {

        if (key == null || key.isBlank()) {
            return false;
        }

        String safeValue = value == null ? "" : value;

        String updateSql = """
            UPDATE AppSettings
            SET SettingValue = ?,
                UpdatedAt = SYSDATETIME()
            WHERE SettingKey = ?
            """;

        String insertSql = """
            INSERT INTO AppSettings (
                SettingKey,
                SettingValue,
                UpdatedAt
            )
            VALUES (?, ?, SYSDATETIME())
            """;

        try (
                Connection conn = DBConnection.getConnection()
        ) {

            try (
                    PreparedStatement updateStatement = conn.prepareStatement(updateSql)) {

                updateStatement.setString(1, safeValue);
                updateStatement.setString(2, key);

                int updatedRows = updateStatement.executeUpdate();

                if (updatedRows > 0) {
                    return true;
                }

            }

            try (
                    PreparedStatement insertStatement = conn.prepareStatement(insertSql)) {

                insertStatement.setString(1, key);
                insertStatement.setString(2, safeValue);

                return insertStatement.executeUpdate() > 0;

            }

        } catch (Exception e) {

            CentralizedLogger.error(SettingsDAO.class, "Failed to update or create configuration setting: " + key, e);

            return false;

        }

    }

    public static boolean isMaintenanceMode() {
        return "true".equalsIgnoreCase(getSetting("MAINTENANCE_MODE"));
    }
}
