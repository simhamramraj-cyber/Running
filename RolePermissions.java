package com.roaster;

public class RolePermissions {

    public static boolean canCreateTask(User user) {

        if (user == null) return false;

        return "MANAGER".equalsIgnoreCase(user.getRole())
                || "ADMIN".equalsIgnoreCase(user.getRole());
    }

    public static boolean canUpload(User user) {
        return canCreateTask(user);
    }

    public static boolean canGenerateReports(User user) {
        return canCreateTask(user);
    }
}