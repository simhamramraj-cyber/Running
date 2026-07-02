package com.roaster.manager;

/**
 * Represents the overall operational health
 * of the Manager Operations Center.
 */
public class OperationsHealth {

    private final int score;

    private final String status;

    private final String message;

    private final String todaysFocus;

    public OperationsHealth(
            int score,
            String status,
            String message,
            String todaysFocus
    ) {

        this.score = score;
        this.status = status;
        this.message = message;
        this.todaysFocus = todaysFocus;

    }

    public int getScore() {
        return score;
    }

    public String getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public String getTodaysFocus() {
        return todaysFocus;
    }

    /**
     * Creates an OperationsHealth object
     * from the calculated health score.
     */
    public static OperationsHealth fromScore(int score) {

        score = Math.max(0, Math.min(score, 100));

        if (score >= 95) {

            return new OperationsHealth(

                    score,

                    "EXCELLENT",

                    "🟢 Operations are running smoothly.",

                    "Continue monitoring live operations."

            );

        }

        if (score >= 85) {

            return new OperationsHealth(

                    score,

                    "GOOD",

                    "🟢 Operations are stable.",

                    "Review today's critical tasks."

            );

        }

        if (score >= 70) {

            return new OperationsHealth(

                    score,

                    "ATTENTION",

                    "🟡 Manager attention is recommended.",

                    "Resolve delayed operations first."

            );

        }

        return new OperationsHealth(

                score,

                "CRITICAL",

                "🔴 Immediate operational attention required.",

                "Critical issues require immediate intervention."

        );

    }

}