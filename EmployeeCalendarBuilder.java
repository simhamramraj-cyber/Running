package com.roaster;

import java.util.List;

public class EmployeeCalendarBuilder {

    private EmployeeCalendarBuilder() {
    }

    public static String build(User user) {

        return """

            %s
            <br>
            %s
            <br>
            %s
            %s
            """.formatted(
                    buildToolbar(user),
                buildLegend(),
                buildCalendar(),
                buildEventModal()

        );

    }

    private static String buildToolbar(User user) {

        return """
        <div class="card"
             style="
                padding:24px 28px;
                display:flex;
                justify-content:space-between;
                align-items:center;
                flex-wrap:wrap;
                gap:20px;">

            <div>

                <span style="
                    font-size:12px;
                    font-weight:700;
                    color:var(--accent-blue);
                    text-transform:uppercase;
                    letter-spacing:1px;">

                    📅 Employee Calendar

                </span>

                <h1 style="
                    margin:8px 0 0 0;
                    font-size:30px;
                    font-weight:800;">

                    My Schedule

                </h1>

            </div>

            <div style="
                display:flex;
                align-items:center;
                gap:14px;
                flex-wrap:wrap;">

                <div>

                    <label style="
                        display:block;
                        margin-bottom:6px;
                        font-size:12px;
                        font-weight:600;">

                        Timezone

                    </label>

                    <select id="calendarTimezone"
                            style="width:220px;">

                        <option value="Asia/Kolkata">
                            Asia/Kolkata
                        </option>

                        <option value="UTC">
                            UTC
                        </option>

                        <option value="America/New_York">
                            America/New_York
                        </option>

                        <option value="Europe/London">
                            Europe/London
                        </option>

                    </select>

                </div>

            </div>

        </div>
        """;
    }

    private static String buildLegend() {

        return """
        <div class="card"
             style="padding:22px 28px;">

            <strong>

                Priority Legend

            </strong>

            <hr style="
                margin:14px 0;
                border:none;
                border-top:1px solid var(--border-color);">

            <div style="
                display:flex;
                gap:26px;
                flex-wrap:wrap;">

                <span>

                    🔴 Critical

                </span>

                <span>

                    🔵 High

                </span>

                <span>

                    🟡 Medium

                </span>

                <span>

                    🟢 Low

                </span>

            </div>

        </div>
        """;
    }

    private static String buildCalendar() {

        return """
        <div class="card"
             style="padding:30px;">

            <div id="calendar"></div>

        </div>
        """;
    }
    private static String buildEventModal() {

        return """
        <div id="eventModalOverlay"
             style="
                display:none;
                position:fixed;
                inset:0;
                background:rgba(0,0,0,.45);
                backdrop-filter:blur(4px);
                z-index:999;">

        </div>

        <div id="eventModal"
             style="
                display:none;
                position:fixed;
                top:50%;
                left:50%;
                transform:translate(-50%,-50%);
                width:430px;
                background:var(--bg-card);
                border:1px solid var(--border-color);
                border-radius:18px;
                padding:28px;
                box-shadow:0 20px 30px rgba(0,0,0,.15);
                z-index:1000;">

            <span style="
                font-size:12px;
                font-weight:700;
                color:var(--accent-blue);
                text-transform:uppercase;">

                Employee Calendar

            </span>

            <h2 id="modalTaskName"
                style="margin-top:10px;">

                Task

            </h2>

            <hr style="margin:18px 0;">

            <table style="width:100%;">

                <tr>

                    <td><strong>Priority</strong></td>

                    <td id="modalPriority"></td>

                </tr>

                <tr>

                    <td><strong>Start</strong></td>

                    <td id="modalStart"></td>

                </tr>

                <tr>

                    <td><strong>End</strong></td>

                    <td id="modalEnd"></td>

                </tr>

            </table>

            <div style="
                margin-top:28px;
                text-align:right;">

                <button
                    onclick="closeEventModal()">

                    Close

                </button>

            </div>

        </div>
        """;
    }


}