package com.roaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    public User login(String email, String password) {

        String safeEmail = email == null ? "" : email.strip();

        String inputPassword = password == null ? "" : password.strip();

        if (safeEmail.isBlank() || inputPassword.isBlank()) {

            CentralizedLogger.warn(UserDAO.class, "Login blocked because email/password was blank.");

            return null;

        }

        String sql = """
            SELECT
                Id,
                Name,
                Email,
                Password,
                Role,
                Timezone,
                IsActive,
                IsLocked,
                LockedUntil
            FROM Users
            WHERE LOWER(Email) = LOWER(?)
            """;

        try (
                Connection connection = DBConnection.getConnection();

                PreparedStatement ps = connection.prepareStatement(sql)
        ) {

            ps.setString(1, safeEmail);

            try (
                    ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {

                    CentralizedLogger.warn(UserDAO.class, "Login failed because email was not found: " + safeEmail);

                    return null;

                }

                int userId = rs.getInt("Id");

                String dbName = rs.getString("Name");

                String dbEmail = rs.getString("Email");

                String dbPassword = rs.getString("Password");

                String dbRole = rs.getString("Role");

                String dbTimezone = rs.getString("Timezone");

                boolean isActive = rs.getBoolean("IsActive");

                boolean isLocked = rs.getBoolean("IsLocked");

                java.sql.Timestamp lockedUntil = rs.getTimestamp("LockedUntil");

                if (!isActive) {

                    CentralizedLogger.warn(UserDAO.class, "Blocked login attempt for suspended user: " + safeEmail);

                    return null;

                }

                if (isLocked) {

                    if (lockedUntil != null && lockedUntil.toLocalDateTime().isAfter(java.time.LocalDateTime.now())) {

                        CentralizedLogger.warn(UserDAO.class, "Blocked login attempt on locked account: " + safeEmail + " until " + lockedUntil);

                        return null;

                    }

                    resetFailedAttempts(userId);

                }

                boolean passwordMatched = PasswordUtil.verifyPassword(inputPassword, dbPassword);

                CentralizedLogger.info(
                        UserDAO.class,
                        "Login password check for "
                                + safeEmail
                                + " | inputLen="
                                + inputPassword.length()
                                + " | storedLen="
                                + (
                                dbPassword == null
                                        ? -1
                                        : dbPassword.strip().length()
                        )
                                + " | storedHashed="
                                + PasswordUtil.isHashedPassword(dbPassword)
                                + " | matched="
                                + passwordMatched
                );

                if (passwordMatched) {resetFailedAttempts(userId);

                    upgradePasswordHashIfNeeded(userId, inputPassword, dbPassword);

                    return new User(
                            userId,
                            dbName,
                            dbEmail,
                            "",
                            dbRole,
                            dbTimezone,
                            isActive
                    );

                }

                incrementFailedAttempts(userId, safeEmail);

            }

        } catch (Exception e) {

            CentralizedLogger.error(UserDAO.class, "Database transaction error during login parsing", e);

        }

        return null;

    }
    private void upgradePasswordHashIfNeeded(int userId, String plainTextPassword, String storedPassword) {

        if (PasswordUtil.isHashedPassword(storedPassword)) {
            return;
        }

        if (plainTextPassword == null || plainTextPassword.isBlank()) {
            return;
        }

        String sql = """
            UPDATE Users
            SET Password = ?,
                UpdatedAt = SYSDATETIME()
            WHERE Id = ?
            """;

        try (
                Connection connection = DBConnection.getConnection();

                PreparedStatement statement = connection.prepareStatement(sql)
        ) {

            statement.setString(1, PasswordUtil.hashPassword(plainTextPassword));

            statement.setInt(2, userId);

            statement.executeUpdate();

            CentralizedLogger.info(UserDAO.class, "Legacy plaintext password upgraded to hash for user id: " + userId);

        } catch (Exception exception) {

            CentralizedLogger.error(UserDAO.class, "Failed to upgrade legacy plaintext password for user id: " + userId, exception);

        }

    }
/**
     * ─── CRITICAL CONCURRENCY UPGRADE: ATOMIC LOCKOUT INCREMENT (FLAW-01) ───
     * Executes increment, validation, and lockout in a single atomic SQL statement
     * to prevent race conditions during high-speed parallel logins.
     */
private void incrementFailedAttempts(int userId, String email) {

    int maxAttempts = getMaxFailedLoginAttempts();

    String sqlUpdate = """
        UPDATE Users
        SET FailedLoginAttempts = FailedLoginAttempts + 1,
            IsLocked = CASE
                WHEN FailedLoginAttempts + 1 >= ?
                THEN 1
                ELSE IsLocked
            END,
            LockedUntil = CASE
                WHEN FailedLoginAttempts + 1 >= ?
                THEN DATEADD(minute, 15, SYSDATETIME())
                ELSE LockedUntil
            END,
            UpdatedAt = SYSDATETIME()
        WHERE Id = ?
        """;

    try (
            Connection conn = DBConnection.getConnection();

            PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {

        ps.setInt(1, maxAttempts);
        ps.setInt(2, maxAttempts);
        ps.setInt(3, userId);

        int rows = ps.executeUpdate();

        if (rows > 0) {

            CentralizedLogger.warn(UserDAO.class, "Failed login incremented atomically for: " + email);

        }

    } catch (Exception e) {

        CentralizedLogger.error(UserDAO.class, "Failed to increment login failure logs", e);

    }



}

    private void resetFailedAttempts(int userId) {
        String sql = "UPDATE Users SET FailedLoginAttempts = 0, IsLocked = 0, LockedUntil = NULL, UpdatedAt = SYSDATETIME() WHERE Id = ?";
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (Exception e) {
            CentralizedLogger.error(UserDAO.class, "Failed to reset login lock parameters", e);
        }
    }

    public boolean isEmailTakenByOther(String email, int excludeUserId) {
        String sql = "SELECT COUNT(*) FROM Users WHERE Email = ? AND Id <> ?";
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, email);
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (Exception e) {
            CentralizedLogger.error(UserDAO.class, "Failed to check email uniqueness for: " + email, e);
        }
        return false;
    }

    public List<User> getAllActiveEmployees() {
        List<User> users = new ArrayList<>();
        String sql = """
            SELECT Id, Name, Email, Password, Role, Timezone, IsActive
            FROM Users
            WHERE IsActive = 1 AND LOWER(Role) = 'employee'
            ORDER BY Name
            """;

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement preparedStatement = connection.prepareStatement(sql);
                ResultSet resultSet = preparedStatement.executeQuery()
        ) {
            while (resultSet.next()) {
                users.add(new User(
                        resultSet.getInt("Id"),
                        resultSet.getString("Name"),
                        resultSet.getString("Email"),
                        resultSet.getString("Password"),
                        resultSet.getString("Role"),
                        resultSet.getString("Timezone"),
                        resultSet.getBoolean("IsActive")
                ));
            }
        } catch (Exception e) {
            CentralizedLogger.error(UserDAO.class, "Failed to retrieve active employees", e);
        }
        return users;
    }

    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT Id, Name, Email, Password, Role, Timezone, IsActive FROM Users ORDER BY Role, Name";

        try (
                Connection connection = DBConnection.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()
        ) {
            while (rs.next()) {
                users.add(new User(
                        rs.getInt("Id"),
                        rs.getString("Name"),
                        rs.getString("Email"),
                        rs.getString("Password"),
                        rs.getString("Role"),
                        rs.getString("Timezone"),
                        rs.getBoolean("IsActive")
                ));
            }
        } catch (Exception e) {
            CentralizedLogger.error(UserDAO.class, "Failed to fetch Users directory database registers", e);
        }
        return users;
    }

    public User getUserById(int userId) {
        String sql = "SELECT Id, Name, Email, Password, Role, Timezone, IsActive FROM Users WHERE Id = ?";
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(
                            rs.getInt("Id"),
                            rs.getString("Name"),
                            rs.getString("Email"),
                            rs.getString("Password"),
                            rs.getString("Role"),
                            rs.getString("Timezone"),
                            rs.getBoolean("IsActive")
                    );
                }
            }
        } catch (Exception e) {
            CentralizedLogger.error(UserDAO.class, "Failed to locate user ID: " + userId, e);
        }
        return null;
    }

    public boolean createUser(String name, String email, String password, String role, String timezone) {
        String sql = "INSERT INTO Users (Name, Email, Password, Role, Timezone, IsActive, CreatedAt) VALUES (?, ?, ?, ?, ?, 1, SYSDATETIME())";
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, name.trim());
            ps.setString(2, email.trim().toLowerCase());
            ps.setString(3, PasswordUtil.hashPassword(password));
            ps.setString(4, role.toUpperCase());
            ps.setString(5, timezone);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            CentralizedLogger.error(UserDAO.class, "Failed to create user directory profile", e);
            return false;
        }
    }

    public boolean updateUser(int id, String name, String email, String role, String timezone, boolean active) {
        String sql = "UPDATE Users SET Name = ?, Email = ?, Role = ?, Timezone = ?, IsActive = ?, UpdatedAt = SYSDATETIME() WHERE Id = ?";
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, name.trim());
            ps.setString(2, email.trim().toLowerCase());
            ps.setString(3, role.toUpperCase());
            ps.setString(4, timezone);
            ps.setBoolean(5, active);
            ps.setInt(6, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            CentralizedLogger.error(UserDAO.class, "Failed to update database user parameters", e);
            return false;
        }
    }

    public boolean setUserActiveStatus(int userId, boolean active) {
        String sql = "UPDATE Users SET IsActive = ?, UpdatedAt = SYSDATETIME() WHERE Id = ?";
        try (
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            CentralizedLogger.error(UserDAO.class, "Failed to set user active status: " + userId, e);
            return false;
        }
    }
    private int getMaxFailedLoginAttempts() {

        String value = SettingsDAO.getSetting("MAX_FAILED_LOGINS");

        if (value == null || value.isBlank()) {
            return 5;
        }

        try {

            int parsedValue = Integer.parseInt(value.trim());

            if (parsedValue < 3 || parsedValue > 20) {

                CentralizedLogger.warn(UserDAO.class, "Invalid MAX_FAILED_LOGINS range in AppSettings: " + value + ". Falling back to 5.");

                return 5;

            }

            return parsedValue;

        } catch (Exception exception) {

            CentralizedLogger.warn(UserDAO.class, "Invalid MAX_FAILED_LOGINS value in AppSettings: " + value + ". Falling back to 5.");

            return 5;

        }

    }

}