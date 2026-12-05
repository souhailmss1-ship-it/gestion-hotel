package tn.gestionhotel.hotel.controller;

import tn.gestionhotel.hotel.dto.DashboardResponse;
import tn.gestionhotel.hotel.service.DashboardService;

import java.sql.SQLException;

/**
 * Contrôleur pour les endpoints du dashboard.
 */
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** GET /api/v1/dashboard/summary */
    public DashboardResponse getSummary() throws SQLException {
        return dashboardService.getSummary();
    }
}
