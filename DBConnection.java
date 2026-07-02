package com.roaster;

import java.sql.Connection;
import java.sql.DriverManager;

public class DBConnection {

    private static final String DRIVER_CLASS = "com.microsoft.sqlserver.jdbc.SQLServerDriver";

    private static final String ENV_DB_URL = "TASKROSTER_DB_URL";

    private static final String ENV_DB_USER = "TASKROSTER_DB_USER";

    private static final String ENV_DB_PASSWORD = "TASKROSTER_DB_PASSWORD";

    private static final String PROP_DB_URL = "taskroster.db.url";

    private static final String PROP_DB_USER = "taskroster.db.user";

    private static final String PROP_DB_PASSWORD = "taskroster.db.password";

    private DBConnection() {
    }

    public static Connection getConnection() throws Exception {

        Class.forName(DRIVER_CLASS);

        String url = readRequiredConfig(ENV_DB_URL, PROP_DB_URL);

        String username = readRequiredConfig(ENV_DB_USER, PROP_DB_USER);

        String password = readRequiredConfig(ENV_DB_PASSWORD, PROP_DB_PASSWORD);

        return DriverManager.getConnection(url, username, password);

    }

    private static String readRequiredConfig(String environmentVariableName, String systemPropertyName) {

        String propertyValue = System.getProperty(systemPropertyName);

        if (propertyValue != null && !propertyValue.isBlank()) {
            return propertyValue.trim();
        }

        String environmentValue = System.getenv(environmentVariableName);

        if (environmentValue != null && !environmentValue.isBlank()) {
            return environmentValue.trim();
        }

        throw new IllegalStateException(
                "Missing database configuration. Set environment variable "
                        + environmentVariableName
                        + " or JVM property "
                        + systemPropertyName
        );

    }

}