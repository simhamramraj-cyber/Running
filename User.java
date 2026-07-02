package com.roaster;

public class User {
    private int id;
    private String name;
    private String email;
    private String password;
    private String role;
    private String timezone;
    private boolean active;

    public User() {
    }

    public User(int id, String name, String email, String password, String role, String timezone, boolean active) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.timezone = timezone;
        this.active = active;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getRole() {
        return role;
    }

    public String getTimezone() {
        return timezone;
    }

    public boolean isActive() {
        return active;
    }
}