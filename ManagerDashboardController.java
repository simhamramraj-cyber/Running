package com.roaster.manager.controller;

import com.roaster.CentralizedLogger;
import com.roaster.SecureSessionManager;
import com.roaster.User;
import com.roaster.manager.ManagerDashboard;
import com.roaster.manager.ManagerDashboardBuilder;
import com.roaster.manager.ManagerDashboardService;
import com.sun.net.httpserver.HttpExchange;

import static com.roaster.BaseController.ifNotManagerOrAdminRedirect;
import static com.roaster.BaseController.layout;
import static com.roaster.BaseController.redirect;
import static com.roaster.BaseController.sendHtml;

public class ManagerDashboardController {

    private static final ManagerDashboardService
            dashboardService =
            new ManagerDashboardService();

    private ManagerDashboardController() {
    }

    public static void handleDashboard(
            HttpExchange exchange
    ) throws Exception {

        if (ifNotManagerOrAdminRedirect(exchange)) {
            return;
        }

        User user =
                SecureSessionManager.getSessionUser(exchange);

        if (user == null) {
            redirect(exchange, "/login");
            return;
        }

        ManagerDashboard dashboard =
                dashboardService.getDashboard();

        String content =
                ManagerDashboardBuilder.build(
                        user,
                        dashboard
                );

        CentralizedLogger.info(
                ManagerDashboardController.class,
                "Manager Operations Center opened by: "
                        + user.getEmail()
        );

        sendHtml(
                exchange,
                layout(
                        "Manager Operations Center",
                        content,
                        user
                )
        );

    }

}