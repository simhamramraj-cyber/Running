package com.roaster.manager;

import com.roaster.BaseController;

import java.util.List;

public class TimelineBuilder {

    private TimelineBuilder() {
    }

    public static String build(List<TimelineEvent> timeline) {

        StringBuilder events = new StringBuilder();

        if (timeline == null || timeline.isEmpty()) {

            events.append("""
                <div style="
                    text-align:center;
                    padding:30px;
                    color:var(--text-secondary);">

                    No scheduled operations for today.

                </div>
                """);

        } else {

            for (TimelineEvent event : timeline) {

                events.append(buildEvent(event));

            }

        }

        return """
        <div class="card"
             style="padding:30px;">

            <span style="
                font-size:12px;
                font-weight:700;
                color:var(--accent-blue);
                text-transform:uppercase;
                letter-spacing:1px;">

                🕒 Operations Timeline

            </span>

            <h2 style="
                margin-top:10px;
                margin-bottom:26px;">

                Today's Schedule

            </h2>

            %s

        </div>
        """.formatted(events);

    }

    private static String buildEvent(
            TimelineEvent event
    ) {

        String color;

        switch (event.getStatus().toUpperCase()) {

            case "COMPLETED" -> color = "#10b981";

            case "IN_PROGRESS" -> color = "#2563eb";

            case "PENDING" -> color = "#f59e0b";

            default -> color = "#64748b";

        }

        return """
        <div style="
            display:flex;
            gap:24px;
            margin-bottom:24px;">

            <div style="
                width:90px;
                font-weight:700;
                color:var(--accent-blue);">

                %s

            </div>

            <div style="
                flex:1;
                border-left:4px solid %s;
                padding-left:18px;">

                <div style="
                    font-size:17px;
                    font-weight:700;">

                    %s

                </div>

                <div style="
                    margin-top:6px;
                    color:var(--text-secondary);">

                    %s

                </div>

                <div style="
                    margin-top:8px;
                    font-size:13px;
                    font-weight:700;">

                    %s

                </div>

            </div>

        </div>
        """.formatted(

                BaseController.escape(event.getTime()),

                color,

                BaseController.escape(event.getTaskName()),

                BaseController.escape(event.getEmployeeName()),

                BaseController.escape(event.getStatus())

        );

    }

}