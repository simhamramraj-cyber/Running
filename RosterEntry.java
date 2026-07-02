package com.roaster;

import java.time.LocalDateTime;

public class RosterEntry {
    private int id;
    private int userId;
    private LocalDateTime shiftStartUtc;
    private LocalDateTime shiftEndUtc;
    private String availabilityStatus;
    private int teamId;

    public RosterEntry(int id, int userId, LocalDateTime shiftStartUtc,
                       LocalDateTime shiftEndUtc, String availabilityStatus, int teamId) {
        this.id = id;
        this.userId = userId;
        this.shiftStartUtc = shiftStartUtc;
        this.shiftEndUtc = shiftEndUtc;
        this.availabilityStatus = availabilityStatus;
        this.teamId = teamId;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public LocalDateTime getShiftStartUtc() {
        return shiftStartUtc;
    }

    public LocalDateTime getShiftEndUtc() {
        return shiftEndUtc;
    }

    public String getAvailabilityStatus() {
        return availabilityStatus;
    }

    public int getTeamId() {
        return teamId;
    }
}