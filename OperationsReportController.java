package com.roaster.manager.controller;

import com.roaster.CentralizedLogger;
import com.roaster.SecureSessionManager;
import com.roaster.User;
import com.roaster.manager.OperationsReport;
import com.roaster.manager.OperationsReportBuilder;
import com.roaster.manager.OperationsReportCsvExporter;
import com.roaster.manager.OperationsReportPrintBuilder;
import com.roaster.manager.OperationsReportService;
import com.sun.net.httpserver.HttpExchange;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static com.roaster.BaseController.ifNotManagerOrAdminRedirect;
import static com.roaster.BaseController.layout;
import static com.roaster.BaseController.redirect;
import static com.roaster.BaseController.sendHtml;

public class OperationsReportController {

    private static final OperationsReportService reportService =
            new OperationsReportService();

    private static final DateTimeFormatter FILE_NAME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private OperationsReportController() {
    }

    public static void handleOperationsReport(
            HttpExchange exchange
    ) throws Exception {

        if (ifNotManagerOrAdminRedirect(exchange)) {
            return;
        }

        User manager =
                SecureSessionManager.getSessionUser(exchange);

        if (manager == null) {
            redirect(exchange, "/login");
            return;
        }

        OperationsReport report =
                reportService.buildReport(manager);

        String content =
                OperationsReportBuilder.build(report);

        CentralizedLogger.info(
                OperationsReportController.class,
                "Operations Report opened by: " + manager.getEmail()
        );

        sendHtml(
                exchange,
                layout(
                        "Operations Report",
                        content,
                        manager
                )
        );

    }

    public static void handleOperationsReportExport(
            HttpExchange exchange
    ) throws Exception {

        if (ifNotManagerOrAdminRedirect(exchange)) {
            return;
        }

        User manager =
                SecureSessionManager.getSessionUser(exchange);

        if (manager == null) {
            redirect(exchange, "/login");
            return;
        }

        OperationsReport report =
                reportService.buildReport(manager);

        String csv =
                OperationsReportCsvExporter.export(report);

        byte[] response =
                csv.getBytes(StandardCharsets.UTF_8);

        String fileName =
                "operations-report-"
                        + LocalDateTime.now().format(FILE_NAME_FORMATTER)
                        + ".csv";

        exchange.getResponseHeaders().set(
                "Content-Type",
                "text/csv; charset=UTF-8"
        );

        exchange.getResponseHeaders().set(
                "Content-Disposition",
                "attachment; filename=\"" + fileName + "\""
        );

        CentralizedLogger.info(
                OperationsReportController.class,
                "Operations Report exported by: " + manager.getEmail()
        );

        exchange.sendResponseHeaders(
                200,
                response.length
        );

        try (
                OutputStream outputStream =
                        exchange.getResponseBody()
        ) {
            outputStream.write(response);
        }

    }

    public static void handleOperationsReportPrint(
            HttpExchange exchange
    ) throws Exception {

        if (ifNotManagerOrAdminRedirect(exchange)) {
            return;
        }

        User manager =
                SecureSessionManager.getSessionUser(exchange);

        if (manager == null) {
            redirect(exchange, "/login");
            return;
        }

        OperationsReport report =
                reportService.buildReport(manager);

        String html =
                OperationsReportPrintBuilder.build(report);

        CentralizedLogger.info(
                OperationsReportController.class,
                "Operations Report print view opened by: "
                        + manager.getEmail()
        );

        sendHtml(
                exchange,
                html
        );

    }

}