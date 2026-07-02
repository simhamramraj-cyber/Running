package com.roaster;

import java.time.LocalDateTime;

public class RosterAvailability {

    private int userId;
    private String employeeName;
    private String employeeEmail;

    private LocalDateTime shiftStartUtc;
    private LocalDateTime shiftEndUtc;

    private String availabilityStatus;

    public RosterAvailability(
            int userId,
            String employeeName,
            String employeeEmail,
            LocalDateTime shiftStartUtc,
            LocalDateTime shiftEndUtc,
            String availabilityStatus
    ) {
        this.userId = userId;
        this.employeeName = employeeName;
        this.employeeEmail = employeeEmail;
        this.shiftStartUtc = shiftStartUtc;
        this.shiftEndUtc = shiftEndUtc;
        this.availabilityStatus = availabilityStatus;
    }

    public int getUserId() {
        return userId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getEmployeeEmail() {
        return employeeEmail;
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

}