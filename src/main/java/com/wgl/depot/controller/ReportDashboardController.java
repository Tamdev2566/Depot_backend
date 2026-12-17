package com.wgl.depot.controller;

import com.wgl.depot.dto.DepotDtos.*;
import com.wgl.depot.service.RbacService;
import com.wgl.depot.service.ReportDashboardService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class ReportDashboardController {

    private final ReportDashboardService reportDashboardService;
    private final RbacService rbacService;

    public ReportDashboardController(ReportDashboardService reportDashboardService, RbacService rbacService) {
        this.reportDashboardService = reportDashboardService;
        this.rbacService = rbacService;
    }

    @RequestMapping(value = "/api/DepotOnline/GetMovementReports", method = {RequestMethod.GET, RequestMethod.POST})
    public List<MovementReportDto> getMovementReports(
            @RequestParam(required = false) String depot,
            @RequestParam(required = false) String gateType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            Authentication auth
    ) {
        rbacService.require(auth, "reports", "FULL", "VIEW");
        return reportDashboardService.getMovementReports(depot, gateType, startDate, endDate, status, search);
    }

    @GetMapping("/api/DepotOnline/GetDashboardSummary")
    public DashboardSummaryDto getDashboardSummary(
            @RequestParam(defaultValue = "7") int days,
            @RequestParam(required = false) String depot,
            @RequestParam(required = false) String lineName,
            @RequestParam(required = false) String customerName,
            Authentication auth
    ) {
        rbacService.require(auth, "dashboard", "FULL", "VIEW");
        return reportDashboardService.getDashboardSummary(days, depot, lineName, customerName, auth);
    }

    @GetMapping("/api/DepotOnline/GetFullAnalytics")
    public Map<String, Object> getFullAnalytics(
            @RequestParam(defaultValue = "7") int days,
            @RequestParam(required = false) String depot,
            @RequestParam(required = false) String lineName,
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) String sizeCode,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            Authentication auth
    ) {
        rbacService.require(auth, "dashboard", "FULL", "VIEW");
        return reportDashboardService.getFullAnalytics(days, depot, lineName, customerName, sizeCode, startDate, endDate, auth);
    }

    @GetMapping("/api/DepotOnline/GetExtendedReports")
    public Map<String, Object> getExtendedReports(@RequestParam(defaultValue = "DAILY_STOCK") String type, Authentication auth) {
        rbacService.require(auth, "reports", "FULL", "VIEW");
        return reportDashboardService.getExtendedReports(type, auth);
    }
}
