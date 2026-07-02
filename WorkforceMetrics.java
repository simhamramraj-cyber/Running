package com.roaster.manager;

/**
 * Represents workforce utilization metrics
 * for the Manager Operations Center.
 */
public class WorkforceMetrics {

    private final int totalEmployees;
    private final int workingEmployees;
    private final int availableEmployees;
    private final int ptoEmployees;
    private final int weekOffEmployees;

    public WorkforceMetrics(
            int totalEmployees,
            int workingEmployees,
            int availableEmployees,
            int ptoEmployees,
            int weekOffEmployees
    ) {

        this.totalEmployees = totalEmployees;
        this.workingEmployees = workingEmployees;
        this.availableEmployees = availableEmployees;
        this.ptoEmployees = ptoEmployees;
        this.weekOffEmployees = weekOffEmployees;

    }

    public int getTotalEmployees() {
        return totalEmployees;
    }

    public int getWorkingEmployees() {
        return workingEmployees;
    }

    public int getAvailableEmployees() {
        return availableEmployees;
    }

    public int getPtoEmployees() {
        return ptoEmployees;
    }

    public int getWeekOffEmployees() {
        return weekOffEmployees;
    }

    /**
     * Workforce utilization percentage.
     */
    public int getUtilizationPercentage() {

        if (totalEmployees == 0) {
            return 0;
        }

        return (workingEmployees * 100) / totalEmployees;

    }

}