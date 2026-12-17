package com.wgl.depot.service;

import com.wgl.depot.dto.DepotDtos.*;
import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class ReportDashboardService {

    private final DepotGateInRepository gateInRepo;
    private final DepotEstimationRepository estimationRepo;
    private final DepotInvoiceRepository invoiceRepo;
    private final DepotMovementLogRepository movementLogRepo;
    private final DepotMasterRepository depotRepo;
    private final DepotBookingRepository bookingRepo;
    private final MnrWorkOrderRepository workOrderRepo;
    private final MnrQualityCheckRepository qcRepo;
    private final ContainerAllocationRepository allocationRepo;
    private final ContainerHoldRepository holdRepo;
    private final YardShiftLogRepository shiftRepo;
    private final PaymentReceiptRepository receiptRepo;
    private final CreditNoteRepository creditNoteRepo;
    private final RbacService rbacService;

    public ReportDashboardService(
            DepotGateInRepository gateInRepo,
            DepotEstimationRepository estimationRepo,
            DepotInvoiceRepository invoiceRepo,
            DepotMovementLogRepository movementLogRepo,
            DepotMasterRepository depotRepo,
            DepotBookingRepository bookingRepo,
            MnrWorkOrderRepository workOrderRepo,
            MnrQualityCheckRepository qcRepo,
            ContainerAllocationRepository allocationRepo,
            ContainerHoldRepository holdRepo,
            YardShiftLogRepository shiftRepo,
            PaymentReceiptRepository receiptRepo,
            CreditNoteRepository creditNoteRepo,
            RbacService rbacService
    ) {
        this.gateInRepo = gateInRepo;
        this.estimationRepo = estimationRepo;
        this.invoiceRepo = invoiceRepo;
        this.movementLogRepo = movementLogRepo;
        this.depotRepo = depotRepo;
        this.bookingRepo = bookingRepo;
        this.workOrderRepo = workOrderRepo;
        this.qcRepo = qcRepo;
        this.allocationRepo = allocationRepo;
        this.holdRepo = holdRepo;
        this.shiftRepo = shiftRepo;
        this.receiptRepo = receiptRepo;
        this.creditNoteRepo = creditNoteRepo;
        this.rbacService = rbacService;
    }

    public static double calculateTeu(String sizeCode) {
        if (sizeCode == null) return 1.0;
        String s = sizeCode.trim().toUpperCase();
        if (s.startsWith("45")) return 2.25;
        if (s.startsWith("40")) return 2.0;
        return 1.0;
    }

    public List<MovementReportDto> getMovementReports(
            String depot,
            String gateType,
            String startDate,
            String endDate,
            String status,
            String search
    ) {
        LocalDate start = (startDate != null && !startDate.isBlank()) ? LocalDate.parse(startDate.substring(0, 10)) : null;
        LocalDate end = (endDate != null && !endDate.isBlank()) ? LocalDate.parse(endDate.substring(0, 10)) : null;

        return movementLogRepo.findFiltered(depot, gateType, start, end, status, search).stream()
                .map(this::toReportDto)
                .toList();
    }

    public DashboardSummaryDto getDashboardSummary(int days, String depotFilter) {
        return getDashboardSummary(days, depotFilter, null, null, null);
    }

    public DashboardSummaryDto getDashboardSummary(int days, String depotFilter, Authentication auth) {
        return getDashboardSummary(days, depotFilter, null, null, auth);
    }

    public DashboardSummaryDto getDashboardSummary(int days, String depotFilter, String lineFilter, String customerFilter, Authentication auth) {
        int lookback = days >= 30 ? 30 : 7;
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(lookback - 1L);
        String depotMatch = (depotFilter != null && !depotFilter.isBlank()) ? depotFilter.trim() : null;
        String lineMatch = (lineFilter != null && !lineFilter.isBlank()) ? lineFilter.trim() : null;
        String custMatch = (customerFilter != null && !customerFilter.isBlank()) ? customerFilter.trim() : null;

        List<DepotMovementLog> periodMovements = movementLogRepo.findFiltered(depotMatch, lineMatch, startDate, today, null, null).stream()
                .filter(m -> custMatch == null || (m.getPartyName() != null && m.getPartyName().equalsIgnoreCase(custMatch)))
                .toList();
        long gateInCount = periodMovements.stream().filter(m -> "In".equalsIgnoreCase(m.getGateType())).count();
        long gateOutCount = periodMovements.stream().filter(m -> "Out".equalsIgnoreCase(m.getGateType())).count();
        long totalHandled = gateInCount + gateOutCount;

        long todayGateIn = periodMovements.stream()
                .filter(m -> today.equals(m.getMovementDate()) && "In".equalsIgnoreCase(m.getGateType())).count();
        long todayGateOut = periodMovements.stream()
                .filter(m -> today.equals(m.getMovementDate()) && "Out".equalsIgnoreCase(m.getGateType())).count();

        List<DepotGateIn> inYard = gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT").stream()
                .filter(g -> depotMatch == null || depotMatch.equalsIgnoreCase(g.getDgiDepotName()))
                .filter(g -> lineMatch == null || (g.getDgiLineName() != null && lineMatch.equalsIgnoreCase(g.getDgiLineName())))
                .filter(g -> custMatch == null || (g.getDgiCustomerName() != null && custMatch.equalsIgnoreCase(g.getDgiCustomerName())))
                .toList();

        long inYardCount = inYard.size();
        double totalTeu = Math.round(inYard.stream().mapToDouble(g -> calculateTeu(g.getDgiConSizeCode())).sum() * 100.0) / 100.0;

        long yardCapacity = depotRepo.findByIsActiveTrueOrderByDepotNameAsc().stream()
                .filter(d -> depotMatch == null || depotMatch.equalsIgnoreCase(d.getDepotName()))
                .mapToLong(DepotMaster::getCapacity)
                .sum();
        if (yardCapacity <= 0) yardCapacity = 800;

        int utilizationPercent = (int) Math.min(100, Math.round((totalTeu * 100.0) / Math.max(1, yardCapacity)));
        if (totalTeu > 0 && utilizationPercent == 0) utilizationPercent = 1;

        // Bug 4: Exact unified status counts matching Yard Inventory
        long pendingSurveyCount = inYard.stream().filter(g -> "UNDER_SURVEY".equalsIgnoreCase(g.getDgiStatus())).count();
        long underEstimationContainers = inYard.stream().filter(g -> "UNDER_ESTIMATION".equalsIgnoreCase(g.getDgiStatus())).count();
        long underRepairCount = inYard.stream().filter(g -> List.of("REPAIR_APPROVED", "UNDER_REPAIR", "QC_PENDING").contains(g.getDgiStatus())).count();
        long readyForDeliveryCount = inYard.stream().filter(g -> !g.isDgiDoNotLift() && List.of("IN_YARD", "REPAIRED", "READY_FOR_DELIVERY").contains(g.getDgiStatus())).count();
        long holdContainersCount = inYard.stream().filter(g -> g.isDgiDoNotLift() || "DO_NOT_LIFT".equalsIgnoreCase(g.getDgiStatus()) || "HOLD".equalsIgnoreCase(g.getDgiStatus())).count();
        long availableContainersCount = readyForDeliveryCount;

        // Pending Approval = SUBMITTED estimations; M&R Pending matches Yard Inventory active M&R status count 1:1
        Set<Long> inYardIds = inYard.stream().map(DepotGateIn::getDgiId).collect(java.util.stream.Collectors.toSet());
        long submittedApprovals = estimationRepo.findAllByOrderByEstIdDesc().stream()
                .filter(e -> "SUBMITTED".equalsIgnoreCase(e.getWorkflowStatus()))
                .filter(e -> depotMatch == null || (e.getGateInId() != null && inYardIds.contains(e.getGateInId())))
                .count();
        long pendingEstimations = underEstimationContainers + underRepairCount;

        long bookingPendingCount = bookingRepo.findAllByOrderByBookingIdDesc().stream()
                .filter(b -> List.of("OPEN", "PARTIAL", "PARTIALLY_ALLOCATED", "PARTIALLY_RELEASED", "FULLY_ALLOCATED").contains(b.getStatus()) && b.getBookedQty() > b.getReleasedQty())
                .filter(b -> depotMatch == null || b.getDepotName() == null || depotMatch.equalsIgnoreCase(b.getDepotName()))
                .filter(b -> lineMatch == null || (b.getContainerLine() != null && lineMatch.equalsIgnoreCase(b.getContainerLine())))
                .filter(b -> custMatch == null || (b.getCustomerName() != null && custMatch.equalsIgnoreCase(b.getCustomerName())))
                .count();

        List<DepotInvoice> allInvoices = invoiceRepo.findAllByOrderByInvoiceIdDesc().stream()
                .filter(inv -> depotMatch == null || depotMatch.equalsIgnoreCase(inv.getDepotName()))
                .filter(inv -> custMatch == null || (inv.getCustomerName() != null && custMatch.equalsIgnoreCase(inv.getCustomerName())))
                .toList();
        BigDecimal totalRevenue = allInvoices.stream()
                .filter(inv -> !"CANCELLED".equalsIgnoreCase(inv.getStatus()))
                .map(DepotInvoice::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal todayRevenue = allInvoices.stream()
                .filter(inv -> !"CANCELLED".equalsIgnoreCase(inv.getStatus()) && today.equals(inv.getInvoiceDate()))
                .map(DepotInvoice::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstandingAmount = allInvoices.stream()
                .filter(inv -> !List.of("PAID", "CANCELLED").contains(inv.getStatus()))
                .map(inv -> inv.getBalanceAmount() != null ? inv.getBalanceAmount() : inv.getGrandTotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Daily Volume Trends
        List<Map<String, Object>> dailyVolumes = new ArrayList<>();
        for (int i = lookback - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            long dayIn = periodMovements.stream().filter(m -> d.equals(m.getMovementDate()) && "In".equalsIgnoreCase(m.getGateType())).count();
            long dayOut = periodMovements.stream().filter(m -> d.equals(m.getMovementDate()) && "Out".equalsIgnoreCase(m.getGateType())).count();
            String label = lookback <= 7
                    ? d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                    : d.getDayOfMonth() + "/" + d.getMonthValue();
            int dayUtil = (int) Math.min(100, Math.max(utilizationPercent, Math.round(((totalTeu + dayIn - dayOut) * 100.0) / Math.max(1, yardCapacity))));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("day", label);
            row.put("date", d.toString());
            row.put("gateIn", dayIn);
            row.put("gateOut", dayOut);
            row.put("utilization", Math.max(0, dayUtil));
            dailyVolumes.add(row);
        }

        List<Map<String, Object>> recentMovements = movementLogRepo.findFiltered(depotMatch, lineMatch, null, null, null, null)
                .stream()
                .filter(m -> custMatch == null || (m.getPartyName() != null && m.getPartyName().equalsIgnoreCase(custMatch)))
                .limit(6)
                .map(m -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", m.getContainerNumber());
                    item.put("type", "In".equalsIgnoreCase(m.getGateType()) ? "IN" : "OUT");
                    item.put("size", m.getIsoType());
                    item.put("vessel", (m.getLineName() != null && !m.getLineName().isBlank()) ? m.getLineName() : m.getDepotName());
                    item.put("time", m.getMovementDate() + " " + m.getMovementTime());
                    item.put("eirNumber", m.getEirNumber());
                    return item;
                })
                .toList();

        // Size breakdown
        Map<String, Long> sizeCounts = new LinkedHashMap<>();
        for (DepotGateIn g : inYard) {
            sizeCounts.merge(g.getDgiConSizeCode(), 1L, Long::sum);
        }
        List<Map<String, Object>> utilizationBySize = sizeCounts.entrySet().stream()
                .map(e -> Map.<String, Object>of("size", e.getKey(), "count", e.getValue(), "teu", e.getValue() * calculateTeu(e.getKey())))
                .toList();

        // Depot-wise occupancy
        List<Map<String, Object>> depotOccupancy = depotRepo.findByIsActiveTrueOrderByDepotNameAsc().stream()
                .map(d -> {
                    List<DepotGateIn> dContainers = gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT").stream()
                            .filter(g -> d.getDepotName().equalsIgnoreCase(g.getDgiDepotName()))
                            .toList();
                    double dTeu = Math.round(dContainers.stream().mapToDouble(g -> calculateTeu(g.getDgiConSizeCode())).sum() * 100.0) / 100.0;
                    int pct = (int) Math.min(100, Math.round((dTeu * 100.0) / Math.max(1, d.getCapacity())));
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("depotName", d.getDepotName());
                    row.put("depotCode", d.getDepotCode());
                    row.put("units", dContainers.size());
                    row.put("teu", dTeu);
                    row.put("capacity", d.getCapacity());
                    row.put("percent", pct);
                    return row;
                })
                .toList();

        // Shipping line stock
        Map<String, List<DepotGateIn>> byLine = new LinkedHashMap<>();
        for (DepotGateIn g : inYard) {
            String line = g.getDgiLineName() != null && !g.getDgiLineName().isBlank() ? g.getDgiLineName() : "OTHER";
            byLine.computeIfAbsent(line, k -> new ArrayList<>()).add(g);
        }
        List<Map<String, Object>> shippingLineStock = byLine.entrySet().stream()
                .map(e -> {
                    double teu = Math.round(e.getValue().stream().mapToDouble(g -> calculateTeu(g.getDgiConSizeCode())).sum() * 100.0) / 100.0;
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("line", e.getKey());
                    row.put("units", e.getValue().size());
                    row.put("teu", teu);
                    return row;
                })
                .toList();

        // Container Ageing buckets
        long b0_7 = 0, b8_15 = 0, b16_30 = 0, b30plus = 0;
        for (DepotGateIn g : inYard) {
            long dwell = g.getDgiDate() != null ? Math.max(0, ChronoUnit.DAYS.between(g.getDgiDate(), today)) : 0;
            if (dwell <= 7) b0_7++;
            else if (dwell <= 15) b8_15++;
            else if (dwell <= 30) b16_30++;
            else b30plus++;
        }
        List<Map<String, Object>> containerAgeing = List.of(
                Map.of("bucket", "0-7 Days", "count", b0_7),
                Map.of("bucket", "8-15 Days", "count", b8_15),
                Map.of("bucket", "16-30 Days", "count", b16_30),
                Map.of("bucket", "30+ Days", "count", b30plus)
        );

        boolean showFin = auth == null || rbacService.canViewFinancialData(auth);
        return new DashboardSummaryDto(
                totalHandled,
                gateInCount,
                gateOutCount,
                todayGateIn,
                todayGateOut,
                inYardCount,
                availableContainersCount,
                pendingSurveyCount,
                submittedApprovals,
                underRepairCount,
                readyForDeliveryCount,
                holdContainersCount,
                bookingPendingCount,
                totalTeu,
                yardCapacity,
                utilizationPercent,
                pendingEstimations,
                holdContainersCount,
                showFin ? totalRevenue : null,
                showFin ? todayRevenue : null,
                showFin ? outstandingAmount : null,
                dailyVolumes,
                recentMovements,
                utilizationBySize,
                depotOccupancy,
                shippingLineStock,
                containerAgeing
        );
    }

    public Map<String, Object> getFullAnalytics(int days, String depot, String lineName, String customerName, String sizeCode, String startDate, String endDate, Authentication auth) {
        boolean showFin = auth == null || rbacService.canViewFinancialData(auth);
        DashboardSummaryDto base = getDashboardSummary(days, depot, lineName, customerName, auth);
        LocalDate today = LocalDate.now();
        String depMatch = depot != null && !depot.isBlank() ? depot.trim() : null;

        List<DepotGateIn> filteredYard = gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT").stream()
                .filter(g -> depMatch == null || depMatch.equalsIgnoreCase(g.getDgiDepotName()))
                .filter(g -> lineName == null || lineName.isBlank() || lineName.equalsIgnoreCase(g.getDgiLineName()))
                .filter(g -> customerName == null || customerName.isBlank() || customerName.equalsIgnoreCase(g.getDgiCustomerName()))
                .filter(g -> sizeCode == null || sizeCode.isBlank() || (g.getDgiConSizeCode() != null && g.getDgiConSizeCode().toUpperCase().startsWith(sizeCode.trim().toUpperCase())))
                .toList();

        long reservedCount = allocationRepo.findAllByOrderByAllocationIdDesc().stream()
                .filter(a -> "RESERVED".equalsIgnoreCase(a.getStatus()))
                .count();
        long expiringBookings = bookingRepo.findAllByOrderByBookingIdDesc().stream()
                .filter(b -> !List.of("COMPLETED", "CANCELLED", "EXPIRED").contains(b.getStatus()))
                .filter(b -> b.getValidTill() != null && !b.getValidTill().isAfter(today.plusDays(3)))
                .count();
        long qcPendingCount = filteredYard.stream().filter(g -> "QC_PENDING".equalsIgnoreCase(g.getDgiStatus())).count();
        double availTeu = Math.max(0.0, Math.round((base.yardCapacity() - base.totalTeu()) * 100.0) / 100.0);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("summary", base);
        res.put("financialVisible", showFin);
        res.put("reservedContainers", reservedCount);
        res.put("qcPending", qcPendingCount);
        res.put("expiringBookings", expiringBookings);
        res.put("availableTeu", availTeu);
        res.put("filteredStockUnits", filteredYard.size());

        // Status distribution chart
        Map<String, Long> statusDist = new LinkedHashMap<>();
        for (DepotGateIn g : filteredYard) statusDist.merge(g.getDgiStatus(), 1L, Long::sum);
        res.put("statusDistribution", statusDist.entrySet().stream().map(e -> Map.of("status", e.getKey(), "count", e.getValue())).toList());

        if (showFin) {
            List<DepotInvoice> invs = invoiceRepo.findAllByOrderByInvoiceIdDesc().stream()
                    .filter(i -> !"CANCELLED".equalsIgnoreCase(i.getStatus()))
                    .toList();
            BigDecimal totalInvoiced = invs.stream().map(DepotInvoice::getGrandTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal totalReceived = invs.stream().map(i -> i.getPaidAmount() != null ? i.getPaidAmount() : BigDecimal.ZERO).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal storageRev = invs.stream().filter(i -> "Storage".equalsIgnoreCase(i.getMode())).map(DepotInvoice::getGrandTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal overdueAmt = invs.stream()
                    .filter(i -> !List.of("PAID", "CANCELLED").contains(i.getStatus()) && ((i.getDueDate() != null && i.getDueDate().isBefore(today)) || "OVERDUE".equalsIgnoreCase(i.getStatus())))
                    .map(i -> i.getBalanceAmount() != null ? i.getBalanceAmount() : i.getGrandTotal())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            res.put("totalInvoiced", totalInvoiced);
            res.put("totalReceived", totalReceived);
            res.put("storageRevenue", storageRev);
            res.put("overdueAmount", overdueAmt);
        } else {
            res.put("totalInvoiced", null);
            res.put("totalReceived", null);
            res.put("storageRevenue", null);
            res.put("overdueAmount", null);
        }
        return res;
    }

    public Map<String, Object> getExtendedReports(String type) {
        return getExtendedReports(type, null);
    }

    public Map<String, Object> getExtendedReports(String type, Authentication auth) {
        LocalDate today = LocalDate.now();
        List<DepotGateIn> inYard = gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT");
        boolean finAllowed = auth == null || rbacService.canViewFinancialData(auth);
        String key = type == null ? "" : type.trim().toUpperCase();
        if (List.of("REVENUE", "INVOICE_REGISTER", "PAYMENT_RECEIPT", "OUTSTANDING", "STORAGE_BILLING", "TAX_SUMMARY", "CREDIT_NOTE", "CANCELLED_INVOICE", "UNBILLED", "REPAIR_COST").contains(key) && !finAllowed) {
            throw new AccessDeniedException("Financial report access denied for role");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        switch (key) {
            case "AGEING" -> {
                List<Map<String, Object>> rows = inYard.stream().map(g -> {
                    long dwell = g.getDgiDate() != null ? Math.max(0, ChronoUnit.DAYS.between(g.getDgiDate(), today)) : 0;
                    String bucket = dwell <= 7 ? "0-7 Days" : (dwell <= 15 ? "8-15 Days" : (dwell <= 30 ? "16-30 Days" : "30+ Days"));
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("containerNumber", g.getDgiConNumber());
                    r.put("sizeType", g.getDgiConSizeCode());
                    r.put("teu", calculateTeu(g.getDgiConSizeCode()));
                    r.put("depotName", g.getDgiDepotName());
                    r.put("lineName", g.getDgiLineName());
                    r.put("inDate", g.getDgiDate() != null ? g.getDgiDate().toString() : "");
                    r.put("dwellDays", dwell);
                    r.put("bucket", bucket);
                    r.put("status", g.getDgiStatus());
                    return r;
                }).toList();
                out.put("rows", rows);
            }
            case "LINE_STOCK" -> {
                Map<String, List<DepotGateIn>> grouped = new LinkedHashMap<>();
                for (DepotGateIn g : inYard) {
                    grouped.computeIfAbsent(g.getDgiLineName() != null ? g.getDgiLineName() : "OTHER", k -> new ArrayList<>()).add(g);
                }
                List<Map<String, Object>> rows = grouped.entrySet().stream().map(e -> {
                    long c20 = e.getValue().stream().filter(g -> g.getDgiConSizeCode().startsWith("20")).count();
                    long c40 = e.getValue().stream().filter(g -> g.getDgiConSizeCode().startsWith("40")).count();
                    long c45 = e.getValue().stream().filter(g -> g.getDgiConSizeCode().startsWith("45")).count();
                    double teu = Math.round(e.getValue().stream().mapToDouble(g -> calculateTeu(g.getDgiConSizeCode())).sum() * 100.0) / 100.0;
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("lineName", e.getKey());
                    r.put("size20", c20);
                    r.put("size40", c40);
                    r.put("size45", c45);
                    r.put("totalUnits", e.getValue().size());
                    r.put("totalTeu", teu);
                    return r;
                }).toList();
                out.put("rows", rows);
            }
            case "MNR_PENDING" -> {
                out.put("estimations", estimationRepo.findAllByOrderByEstIdDesc());
                out.put("workOrders", workOrderRepo.findAllByOrderByWoIdDesc());
                out.put("qualityChecks", qcRepo.findAllByOrderByQcIdDesc());
            }
            case "REVENUE", "INVOICE_REGISTER", "PAYMENT_RECEIPT", "OUTSTANDING", "STORAGE_BILLING", "TAX_SUMMARY", "CREDIT_NOTE", "CANCELLED_INVOICE", "UNBILLED" -> {
                List<DepotInvoice> invs = invoiceRepo.findAllByOrderByInvoiceIdDesc();
                Map<String, BigDecimal> byMode = new LinkedHashMap<>();
                for (DepotInvoice inv : invs) {
                    if (!"CANCELLED".equalsIgnoreCase(inv.getStatus())) {
                        byMode.merge(inv.getMode(), inv.getGrandTotal(), BigDecimal::add);
                    }
                }
                out.put("byMode", byMode);
                out.put("invoices", switch (key) {
                    case "CANCELLED_INVOICE" -> invs.stream().filter(i -> "CANCELLED".equalsIgnoreCase(i.getStatus())).toList();
                    case "OUTSTANDING" -> invs.stream().filter(i -> !List.of("PAID", "CANCELLED").contains(i.getStatus())).toList();
                    case "STORAGE_BILLING" -> invs.stream().filter(i -> "Storage".equalsIgnoreCase(i.getMode())).toList();
                    default -> invs;
                });
                out.put("receipts", receiptRepo.findAllByOrderByReceiptIdDesc());
                out.put("creditNotes", creditNoteRepo.findAllByOrderByCreditNoteIdDesc());
                if ("UNBILLED".equals(key)) {
                    Set<String> invoicedContainers = invs.stream().filter(i -> !"CANCELLED".equalsIgnoreCase(i.getStatus()))
                            .map(DepotInvoice::getContainerNo).collect(java.util.stream.Collectors.toSet());
                    out.put("rows", inYard.stream().filter(g -> !invoicedContainers.contains(g.getDgiConNumber())).toList());
                }
            }
            case "HOLD_RELEASE" -> out.put("rows", holdRepo.findAllByOrderByHoldRecordIdDesc());
            case "BOOKING_BALANCE" -> out.put("rows", bookingRepo.findAllByOrderByBookingIdDesc());
            case "ALLOCATIONS" -> out.put("rows", allocationRepo.findAllByOrderByAllocationIdDesc());
            case "YARD_SHIFTING" -> out.put("rows", shiftRepo.findAllByOrderByShiftIdDesc());
            case "CUSTOMER_STOCK" -> {
                Map<String, List<DepotGateIn>> grp = new LinkedHashMap<>();
                for (DepotGateIn g : inYard) grp.computeIfAbsent(g.getDgiCustomerName() != null ? g.getDgiCustomerName() : "OTHER", k -> new ArrayList<>()).add(g);
                out.put("rows", grp.entrySet().stream().map(e -> Map.<String, Object>of(
                        "customerName", e.getKey(),
                        "units", e.getValue().size(),
                        "teu", Math.round(e.getValue().stream().mapToDouble(g -> calculateTeu(g.getDgiConSizeCode())).sum() * 100.0) / 100.0
                )).toList());
            }
            case "QC_FAILURE" -> out.put("rows", qcRepo.findAllByOrderByQcIdDesc().stream().filter(q -> "FAILED".equalsIgnoreCase(q.getResult())).toList());
            default -> { // DAILY_STOCK / YARD_OCCUPANCY / CURRENT_STOCK
                List<Map<String, Object>> rows = depotRepo.findByIsActiveTrueOrderByDepotNameAsc().stream().map(d -> {
                    List<DepotGateIn> dInYard = inYard.stream().filter(g -> d.getDepotName().equalsIgnoreCase(g.getDgiDepotName())).toList();
                    long todayIn = movementLogRepo.findFiltered(d.getDepotName(), "In", today, today, null, null).size();
                    long todayOut = movementLogRepo.findFiltered(d.getDepotName(), "Out", today, today, null, null).size();
                    double teu = Math.round(dInYard.stream().mapToDouble(g -> calculateTeu(g.getDgiConSizeCode())).sum() * 100.0) / 100.0;
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("depotCode", d.getDepotCode());
                    r.put("depotName", d.getDepotName());
                    r.put("todayGateIn", todayIn);
                    r.put("todayGateOut", todayOut);
                    r.put("closingUnits", dInYard.size());
                    r.put("closingTeu", teu);
                    r.put("capacity", d.getCapacity());
                    return r;
                }).toList();
                out.put("rows", rows);
            }
        }
        return out;
    }

    private MovementReportDto toReportDto(DepotMovementLog m) {
        return new MovementReportDto(
                m.getLogId(),
                m.getDepotName(),
                m.getGateType(),
                m.getTruckNumber(),
                m.getContainerNumber(),
                m.getIsoType(),
                m.getDriverName(),
                m.getMovementDate() != null ? m.getMovementDate().toString() : "",
                m.getMovementTime(),
                m.getEirNumber(),
                m.getStatus(),
                m.getSealNumber(),
                m.getBookingNumber(),
                m.getLineName(),
                m.getPartyName(),
                m.getRemarks()
        );
    }
}
