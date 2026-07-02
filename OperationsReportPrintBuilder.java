package com.roaster.manager;

public class OperationsReportPrintBuilder {

    private OperationsReportPrintBuilder() {
    }

    public static String build(
            OperationsReport report
    ) {

        String reportHtml =
                OperationsReportBuilder.build(
                        report
                );

        return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="UTF-8">
            <title>Operations Report PDF</title>

            <style>
                :root {
                    --accent-blue: #2563eb;
                    --text-primary: #0f172a;
                    --text-secondary: #64748b;
                    --bg-secondary: #f8fafc;
                    --border-color: #e2e8f0;
                }

                body {
                    margin: 0;
                    padding: 30px;
                    font-family: Arial, sans-serif;
                    color: var(--text-primary);
                    background: white;
                }

                .card {
                    background: white;
                    border: 1px solid var(--border-color);
                    border-radius: 14px;
                    box-shadow: none;
                }

                .cards {
                    display: grid;
                    grid-template-columns: repeat(4, 1fr);
                    gap: 18px;
                }

                table th,
                table td {
                    padding: 12px 14px;
                    border-bottom: 1px solid var(--border-color);
                    text-align: left;
                    font-size: 13px;
                }

                table th {
                    font-size: 12px;
                    text-transform: uppercase;
                    color: var(--text-secondary);
                    letter-spacing: 0.6px;
                }

                button,
                a {
                    display: none !important;
                }

                @media print {
                    body {
                        padding: 0;
                    }

                    .card {
                        page-break-inside: avoid;
                    }

                    section {
                        page-break-inside: avoid;
                    }
                }
            </style>
        </head>

        <body>

            %s

            <script>
                window.addEventListener('load', function () {
                    window.print();
                });
            </script>

        </body>
        </html>
        """.formatted(
                reportHtml
        );

    }

}