package com.roaster.manager;

public class IntelligenceBuilder {

    private IntelligenceBuilder() {
    }

    public static String build() {

        return """
        <div class="card"
             style="padding:30px;">

            <span style="
                font-size:12px;
                font-weight:700;
                color:var(--accent-blue);
                text-transform:uppercase;
                letter-spacing:1px;">

                📊 Operations Intelligence

            </span>

            <h2 style="
                margin-top:10px;
                margin-bottom:24px;">

                Leadership Reporting

            </h2>

            <div class="cards">

                %s

                %s

                %s

                %s

            </div>

            <div style="
                margin-top:30px;
                text-align:center;">

                <a href="/operations-report">

                    <button
                        style="
                            padding:14px 36px;
                            font-size:16px;">

                        🚀 Generate Operations Report

                    </button>

                </a>

            </div>

        </div>
        """.formatted(

                buildTile(
                        "📈",
                        "Executive Summary"
                ),

                buildTile(
                        "📅",
                        "Schedule Timeline"
                ),

                buildTile(
                        "📥",
                        "Excel Export"
                ),

                buildTile(
                        "📄",
                        "PDF Export"
                )

        );

    }

    private static String buildTile(
            String icon,
            String title
    ) {

        return """
        <div class="card"
             style="
                text-align:center;
                padding:24px;
                background:rgba(37,99,235,.04);">

            <div style="
                font-size:38px;
                margin-bottom:14px;">

                %s

            </div>

            <strong>

                %s

            </strong>

        </div>
        """.formatted(

                icon,

                title

        );

    }

}