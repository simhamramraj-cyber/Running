package com.roaster.manager;

import com.roaster.BaseController;

import java.util.List;

public class AlertBuilder {

    private AlertBuilder() {
    }

    public static String build(List<AlertItem> alerts) {

        StringBuilder content = new StringBuilder();

        if (alerts == null || alerts.isEmpty()) {

            content.append("""
                <div style="
                    text-align:center;
                    padding:30px;
                    color:var(--text-secondary);">

                    No alerts available.

                </div>
                """);

        } else {

            for (AlertItem alert : alerts) {

                content.append(buildAlert(alert));

            }

        }

        return """
        <div class="card"
             style="padding:30px;">

            <span style="
                font-size:12px;
                font-weight:700;
                color:#ef4444;
                text-transform:uppercase;
                letter-spacing:1px;">

                🚨 Operations Alerts

            </span>

            <h2 style="
                margin-top:10px;
                margin-bottom:24px;">

                Requires Attention

            </h2>

            <div style="
                display:flex;
                flex-direction:column;
                gap:18px;">

                %s

            </div>

        </div>
        """.formatted(content);

    }

    private static String buildAlert(AlertItem alert) {

        String icon;
        String color;

        switch (alert.getSeverity()) {

            case CRITICAL -> {

                icon = "🔴";
                color = "#ef4444";

            }

            case WARNING -> {

                icon = "🟡";
                color = "#f59e0b";

            }

            case SUCCESS -> {

                icon = "🟢";
                color = "#10b981";

            }

            default -> {

                icon = "🔵";
                color = "#2563eb";

            }

        }

        return """
        <div style="
            display:flex;
            gap:18px;
            align-items:flex-start;
            padding:16px;
            border-left:4px solid %s;
            border-radius:12px;
            background:rgba(0,0,0,.02);">

            <div style="font-size:24px;">

                %s

            </div>

            <div style="flex:1;">

                <div style="
                    font-weight:700;
                    margin-bottom:6px;">

                    %s

                </div>

                <div style="
                    color:var(--text-secondary);
                    font-size:13px;
                    margin-bottom:12px;">

                    %s

                </div>

                <a href="%s">

                    <button
                        style="
                            padding:6px 14px;
                            font-size:12px;">

                        View

                    </button>

                </a>

            </div>

        </div>
        """.formatted(color, icon, BaseController.escape(alert.getTitle()), BaseController.escape(alert.getDescription()), BaseController.escape(alert.getAction()));

    }

}