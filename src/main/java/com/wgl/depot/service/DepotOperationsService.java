package com.wgl.depot.service;

import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class DepotOperationsService {

    private final DepotBookingRepository bookingRepo;
    private final DepotDeliveryOrderRepository doRepo;
    private final DepotGateInRepository gateInRepo;
    private final DepotGateOutRepository gateOutRepo;
    private final YardShiftLogRepository shiftLogRepo;
    private final ContainerHoldHistoryRepository holdHistoryRepo;
    private final StockReconciliationRepository reconRepo;
    private final ContainerSurveyRepository surveyRepo;
    private final ContainerPhotoRepository photoRepo;
    private final DepotEstimationRepository estRepo;
    private final MnrWorkOrderRepository workOrderRepo;
    private final ContainerWashingRepository washingRepo;
    private final MnrQualityCheckRepository qcRepo;
    private final DepotInvoiceRepository invoiceRepo;
    private final DepotMovementLogRepository movementRepo;
    private final RoleRepository roleRepo;
    private final SystemSettingRepository settingRepo;
    private final DepotNotificationRepository notificationRepo;
    private final AppUserRepository userRepo;
    private final AuditLogService auditLogService;

    public DepotOperationsService(
            DepotBookingRepository bookingRepo,
            DepotDeliveryOrderRepository doRepo,
            DepotGateInRepository gateInRepo,
            DepotGateOutRepository gateOutRepo,
            YardShiftLogRepository shiftLogRepo,
            ContainerHoldHistoryRepository holdHistoryRepo,
            StockReconciliationRepository reconRepo,
            ContainerSurveyRepository surveyRepo,
            ContainerPhotoRepository photoRepo,
            DepotEstimationRepository estRepo,
            MnrWorkOrderRepository workOrderRepo,
            ContainerWashingRepository washingRepo,
            MnrQualityCheckRepository qcRepo,
            DepotInvoiceRepository invoiceRepo,
            DepotMovementLogRepository movementRepo,
            RoleRepository roleRepo,
            SystemSettingRepository settingRepo,
            DepotNotificationRepository notificationRepo,
            AppUserRepository userRepo,
            AuditLogService auditLogService
    ) {
        this.bookingRepo = bookingRepo;
        this.doRepo = doRepo;
        this.gateInRepo = gateInRepo;
        this.gateOutRepo = gateOutRepo;
        this.shiftLogRepo = shiftLogRepo;
        this.holdHistoryRepo = holdHistoryRepo;
        this.reconRepo = reconRepo;
        this.surveyRepo = surveyRepo;
        this.photoRepo = photoRepo;
        this.estRepo = estRepo;
        this.workOrderRepo = workOrderRepo;
        this.washingRepo = washingRepo;
        this.qcRepo = qcRepo;
        this.invoiceRepo = invoiceRepo;
        this.movementRepo = movementRepo;
        this.roleRepo = roleRepo;
        this.settingRepo = settingRepo;
        this.notificationRepo = notificationRepo;
        this.userRepo = userRepo;
        this.auditLogService = auditLogService;
    }

    private String actorName(Authentication auth) {
        if (auth == null || auth.getName() == null) return "System";
        return userRepo.findByIdentifier(auth.getName()).map(AppUser::getUserName).orElse(auth.getName());
    }

    // --- Bookings ---
    public List<DepotBooking> listBookings() {
        return bookingRepo.findAllByOrderByBookingIdDesc();
    }

    @Transactional
    public DepotBooking saveBooking(DepotBooking req, Authentication auth) {
        if (req.getBookingNumber() == null || req.getBookingNumber().isBlank()) {
            throw new IllegalArgumentException("Booking number is required");
        }
        DepotBooking b = req.getBookingId() != null
                ? bookingRepo.findById(req.getBookingId()).orElse(new DepotBooking())
                : new DepotBooking();
        b.setBookingNumber(req.getBookingNumber().trim().toUpperCase());
        b.setContainerLine(req.getContainerLine().trim().toUpperCase());
        b.setCustomerName(req.getCustomerName().trim());
        b.setSizeTypeCode(req.getSizeTypeCode().trim().toUpperCase());
        b.setBookedQty(req.getBookedQty() != null && req.getBookedQty() > 0 ? req.getBookedQty() : 1);
        b.setValidTill(req.getValidTill() != null ? req.getValidTill() : LocalDate.now().plusDays(14));
        b.setStuffingPoint(req.getStuffingPoint());
        b.setPortOfDischarge(req.getPortOfDischarge());
        b.setOutFor(req.getOutFor() != null ? req.getOutFor() : "Export");
        b.setRemarks(req.getRemarks());
        if (b.getValidTill().isBefore(LocalDate.now())) {
            b.setStatus("EXPIRED");
        } else if (b.getReleasedQty() >= b.getBookedQty()) {
            b.setStatus("COMPLETED");
        } else if (b.getReleasedQty() > 0) {
            b.setStatus("PARTIAL");
        } else {
            b.setStatus("OPEN");
        }
        if (b.getCreatedBy() == null) b.setCreatedBy(actorName(auth));
        DepotBooking saved = bookingRepo.save(b);
        auditLogService.log(auth, "BOOKING", "SAVE", "DepotBooking", saved.getBookingNumber(),
                "Saved Booking " + saved.getBookingNumber() + " (Qty: " + saved.getBookedQty() + ")");
        return saved;
    }

    // --- Delivery Orders ---
    public List<DepotDeliveryOrder> listDeliveryOrders() {
        return doRepo.findAllByOrderByDoIdDesc();
    }

    @Transactional
    public DepotDeliveryOrder saveDeliveryOrder(DepotDeliveryOrder req, Authentication auth) {
        if (req.getBookingNumber() == null || req.getBookingNumber().isBlank()) {
            throw new IllegalArgumentException("Booking number is required");
        }
        DepotDeliveryOrder d = req.getDoId() != null
                ? doRepo.findById(req.getDoId()).orElse(new DepotDeliveryOrder())
                : new DepotDeliveryOrder();
        if (d.getDoNumber() == null || d.getDoNumber().isBlank()) {
            d.setDoNumber(req.getDoNumber() != null && !req.getDoNumber().isBlank()
                    ? req.getDoNumber().trim().toUpperCase()
                    : "DO-" + LocalDate.now().getYear() + "-" + String.format("%03d", doRepo.count() + 1));
        }
        d.setBookingNumber(req.getBookingNumber().trim().toUpperCase());
        bookingRepo.findByBookingNumberIgnoreCase(d.getBookingNumber()).ifPresent(bk -> d.setBookingId(bk.getBookingId()));
        d.setContainerLine(req.getContainerLine().trim().toUpperCase());
        d.setParty(req.getParty().trim());
        d.setDoValidTill(req.getDoValidTill() != null ? req.getDoValidTill() : LocalDate.now().plusDays(7));
        d.setStuffingPoint(req.getStuffingPoint());
        d.setPortOfDischarge(req.getPortOfDischarge());
        d.setOutFor(req.getOutFor() != null ? req.getOutFor() : "Export");
        d.setSizeTypeCode(req.getSizeTypeCode() != null ? req.getSizeTypeCode() : "20GP");
        d.setQty(req.getQty() != null && req.getQty() > 0 ? req.getQty() : 1);
        d.setStatus(d.getDoValidTill().isBefore(LocalDate.now()) ? "EXPIRED" : (req.getStatus() != null ? req.getStatus() : "ACTIVE"));
        if (d.getCreatedBy() == null) d.setCreatedBy(actorName(auth));
        DepotDeliveryOrder saved = doRepo.save(d);
        auditLogService.log(auth, "DELIVERY_ORDER", "SAVE", "DepotDeliveryOrder", saved.getDoNumber(),
                "Saved Delivery Order " + saved.getDoNumber() + " for Booking " + saved.getBookingNumber());
        return saved;
    }

    // --- Container Movement History (Full Lifecycle Timeline) ---
    public Map<String, Object> getContainerHistory(String containerNumber) {
        String cn = containerNumber.trim().toUpperCase();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("containerNumber", cn);
        map.put("gateIns", gateInRepo.findByDgiConNumberIgnoreCaseOrderByDgiIdDesc(cn));
        map.put("gateOuts", gateOutRepo.findAllByOrderByDgoIdDesc().stream().filter(o -> cn.equalsIgnoreCase(o.getDgoContainerNumber())).toList());
        map.put("movements", movementRepo.findFiltered(null, null, null, null, null, cn));
        map.put("shifts", shiftLogRepo.findByContainerNumberIgnoreCaseOrderByShiftIdDesc(cn));
        map.put("holds", holdHistoryRepo.findByContainerNumberIgnoreCaseOrderByHoldIdDesc(cn));
        map.put("surveys", surveyRepo.findByContainerNumberIgnoreCaseOrderBySurveyIdDesc(cn));
        map.put("photos", photoRepo.findByContainerNumberIgnoreCaseOrderByPhotoIdDesc(cn));
        map.put("estimations", estRepo.findAllByOrderByEstIdDesc().stream().filter(e -> cn.equalsIgnoreCase(e.getContainerNumber())).toList());
        map.put("workOrders", workOrderRepo.findByContainerNumberIgnoreCaseOrderByWoIdDesc(cn));
        map.put("washings", washingRepo.findByContainerNumberIgnoreCaseOrderByWashIdDesc(cn));
        map.put("qualityChecks", qcRepo.findByContainerNumberIgnoreCaseOrderByQcIdDesc(cn));
        map.put("invoices", invoiceRepo.findByContainerNoIgnoreCaseOrderByInvoiceIdDesc(cn));
        return map;
    }

    // --- Yard Shifting, Holds, Stock Reconciliation ---
    public List<YardShiftLog> listShiftLogs() {
        return shiftLogRepo.findAllByOrderByShiftIdDesc();
    }

    @Transactional
    public YardShiftLog shiftContainer(Long gateInId, String toSlot, String reason, Authentication auth) {
        if (toSlot == null || toSlot.isBlank()) throw new IllegalArgumentException("Target yard slot is required");
        DepotGateIn g = gateInRepo.findById(gateInId)
                .orElseThrow(() -> new EntityNotFoundException("Container not found: " + gateInId));
        String fromSlot = g.getDgiYardSlot() != null ? g.getDgiYardSlot() : "UNASSIGNED";
        String nextSlot = toSlot.trim().toUpperCase();
        g.setDgiYardSlot(nextSlot);
        g.setUpdatedAt(LocalDateTime.now());
        gateInRepo.save(g);

        YardShiftLog log = new YardShiftLog();
        log.setGateInId(g.getDgiId());
        log.setContainerNumber(g.getDgiConNumber());
        log.setFromSlot(fromSlot);
        log.setToSlot(nextSlot);
        log.setReason(reason != null && !reason.isBlank() ? reason : "Internal yard shifting");
        log.setShiftedBy(actorName(auth));
        YardShiftLog saved = shiftLogRepo.save(log);
        auditLogService.log(auth, "YARD_SHIFT", "SHIFT", "DepotGateIn", g.getDgiConNumber(),
                "Shifted " + g.getDgiConNumber() + " from " + fromSlot + " to " + nextSlot);
        return saved;
    }

    public List<ContainerHoldHistory> listHoldHistory() {
        return holdHistoryRepo.findAllByOrderByHoldIdDesc();
    }

    public List<StockReconciliation> listReconciliations() {
        return reconRepo.findAllByOrderByReconIdDesc();
    }

    @Transactional
    public StockReconciliation saveReconciliation(String depotName, Integer physicalCount, String notes, Authentication auth) {
        int sysCount = (int) gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT").stream()
                .filter(g -> depotName == null || depotName.isBlank() || depotName.equalsIgnoreCase(g.getDgiDepotName()))
                .count();
        int phys = physicalCount != null ? physicalCount : sysCount;
        StockReconciliation recon = new StockReconciliation();
        recon.setDepotName(depotName != null && !depotName.isBlank() ? depotName : "All Depots");
        recon.setReconDate(LocalDate.now());
        recon.setSystemCount(sysCount);
        recon.setPhysicalCount(phys);
        recon.setVariance(phys - sysCount);
        recon.setNotes(notes);
        recon.setReconciledBy(actorName(auth));
        StockReconciliation saved = reconRepo.save(recon);
        auditLogService.log(auth, "STOCK_RECONCILIATION", "CREATE", "StockReconciliation", String.valueOf(saved.getReconId()),
                "Reconciled " + saved.getDepotName() + ": System=" + sysCount + ", Physical=" + phys + ", Variance=" + saved.getVariance());
        return saved;
    }

    // --- Surveys & Photos ---
    public List<ContainerSurvey> listSurveys() {
        return surveyRepo.findAllByOrderBySurveyIdDesc();
    }

    @Transactional
    public ContainerSurvey saveSurvey(ContainerSurvey req, Authentication auth) {
        DepotGateIn g = gateInRepo.findById(req.getGateInId())
                .orElseThrow(() -> new EntityNotFoundException("Container not found: " + req.getGateInId()));
        ContainerSurvey s = new ContainerSurvey();
        s.setGateInId(g.getDgiId());
        s.setContainerNumber(g.getDgiConNumber());
        s.setSurveyorName(req.getSurveyorName() != null && !req.getSurveyorName().isBlank() ? req.getSurveyorName() : actorName(auth));
        s.setSurveyDate(req.getSurveyDate() != null ? req.getSurveyDate() : LocalDate.now());
        s.setGrade(req.getGrade() != null ? req.getGrade() : g.getDgiGrade());
        s.setDamageSeverity(req.getDamageSeverity() != null ? req.getDamageSeverity() : g.getDgiDmgStatusCode());
        s.setCleaningRequired(req.isCleaningRequired());
        s.setStructuralOk(req.isStructuralOk());
        s.setFindings(req.getFindings());
        s.setStatus("COMPLETED");
        ContainerSurvey saved = surveyRepo.save(s);

        g.setDgiGrade(saved.getGrade());
        g.setDgiDmgStatusCode(saved.getDamageSeverity());
        if (!saved.isStructuralOk() || !"NODMG".equalsIgnoreCase(saved.getDamageSeverity())) {
            g.setDgiStatus("UNDER_ESTIMATION");
        } else if (!g.isDgiDoNotLift()) {
            g.setDgiStatus("IN_YARD");
        }
        gateInRepo.save(g);
        auditLogService.log(auth, "SURVEY", "CREATE", "ContainerSurvey", g.getDgiConNumber(),
                "Completed survey for " + g.getDgiConNumber() + " (" + saved.getDamageSeverity() + ")");
        return saved;
    }

    public List<ContainerPhoto> listPhotos(String containerNumber) {
        return (containerNumber != null && !containerNumber.isBlank())
                ? photoRepo.findByContainerNumberIgnoreCaseOrderByPhotoIdDesc(containerNumber.trim())
                : photoRepo.findAllByOrderByPhotoIdDesc();
    }

    @Transactional
    public ContainerPhoto uploadPhoto(ContainerPhoto req, Authentication auth) {
        DepotGateIn g = gateInRepo.findById(req.getGateInId())
                .orElseThrow(() -> new EntityNotFoundException("Container not found: " + req.getGateInId()));
        ContainerPhoto p = new ContainerPhoto();
        p.setGateInId(g.getDgiId());
        p.setContainerNumber(g.getDgiConNumber());
        p.setStage(req.getStage() != null && !req.getStage().isBlank() ? req.getStage().toUpperCase() : "SURVEY");
        p.setFileName(req.getFileName() != null ? req.getFileName() : "photo.jpg");
        p.setCaption(req.getCaption());
        p.setImageData(req.getImageData());
        p.setUploadedBy(actorName(auth));
        ContainerPhoto saved = photoRepo.save(p);
        auditLogService.log(auth, "PHOTO_UPLOAD", "UPLOAD", "ContainerPhoto", g.getDgiConNumber(),
                "Uploaded " + saved.getStage() + " photo for " + g.getDgiConNumber());
        return saved;
    }

    @Transactional
    public void deletePhoto(Long photoId, Authentication auth) {
        photoRepo.deleteById(photoId);
        auditLogService.log(auth, "PHOTO_UPLOAD", "DELETE", "ContainerPhoto", String.valueOf(photoId), "Deleted container photo #" + photoId);
    }

    // --- MNR Work Orders, Washings, Quality Checks ---
    public List<MnrWorkOrder> listWorkOrders() {
        return workOrderRepo.findAllByOrderByWoIdDesc();
    }

    @Transactional
    public MnrWorkOrder createWorkOrder(Long estimationId, String assignedTo, String bayLocation, LocalDate targetDate, Authentication auth) {
        DepotEstimation est = estRepo.findById(estimationId)
                .orElseThrow(() -> new EntityNotFoundException("Estimation not found: " + estimationId));
        if (!"APPROVED".equalsIgnoreCase(est.getWorkflowStatus())) {
            throw new IllegalStateException("Work Order can only be issued for APPROVED estimations.");
        }
        MnrWorkOrder wo = new MnrWorkOrder();
        wo.setWoNumber("WO-" + LocalDate.now().getYear() + "-" + String.format("%03d", workOrderRepo.count() + 1));
        wo.setEstimationId(est.getEstId());
        wo.setGateInId(est.getGateInId());
        wo.setContainerNumber(est.getContainerNumber());
        wo.setAssignedTo(assignedTo != null && !assignedTo.isBlank() ? assignedTo : "MNR Workshop Team");
        wo.setBayLocation(bayLocation != null && !bayLocation.isBlank() ? bayLocation : "MNR-BAY-1");
        wo.setTargetDate(targetDate != null ? targetDate : LocalDate.now().plusDays(2));
        wo.setStatus("ISSUED");
        MnrWorkOrder saved = workOrderRepo.save(wo);

        gateInRepo.findById(est.getGateInId()).ifPresent(g -> {
            g.setDgiStatus("UNDER_REPAIR");
            gateInRepo.save(g);
        });
        auditLogService.log(auth, "WORK_ORDER", "CREATE", "MnrWorkOrder", saved.getWoNumber(),
                "Issued Work Order " + saved.getWoNumber() + " for " + saved.getContainerNumber());
        return saved;
    }

    @Transactional
    public MnrWorkOrder updateWorkOrderStatus(Long woId, String status, String completionNotes, Authentication auth) {
        MnrWorkOrder wo = workOrderRepo.findById(woId)
                .orElseThrow(() -> new EntityNotFoundException("Work Order not found: " + woId));
        String next = status.trim().toUpperCase();
        wo.setStatus(next);
        if ("IN_PROGRESS".equals(next) && wo.getStartedAt() == null) {
            wo.setStartedAt(LocalDateTime.now());
        }
        if ("COMPLETED".equals(next)) {
            wo.setCompletedAt(LocalDateTime.now());
            wo.setCompletionNotes(completionNotes);
            gateInRepo.findById(wo.getGateInId()).ifPresent(g -> {
                g.setDgiStatus("QC_PENDING");
                gateInRepo.save(g);
            });
        }
        MnrWorkOrder saved = workOrderRepo.save(wo);
        auditLogService.log(auth, "WORK_ORDER", next, "MnrWorkOrder", saved.getWoNumber(),
                "Work Order " + saved.getWoNumber() + " marked " + next);
        return saved;
    }

    public List<ContainerWashing> listWashings() {
        return washingRepo.findAllByOrderByWashIdDesc();
    }

    @Transactional
    public ContainerWashing recordWashing(ContainerWashing req, Authentication auth) {
        DepotGateIn g = gateInRepo.findById(req.getGateInId())
                .orElseThrow(() -> new EntityNotFoundException("Container not found: " + req.getGateInId()));
        ContainerWashing w = new ContainerWashing();
        w.setGateInId(g.getDgiId());
        w.setContainerNumber(g.getDgiConNumber());
        w.setWashType(req.getWashType() != null ? req.getWashType() : "HIGH_PRESSURE");
        w.setCost(req.getCost() != null ? req.getCost() : BigDecimal.valueOf(65));
        w.setPerformedBy(req.getPerformedBy() != null && !req.getPerformedBy().isBlank() ? req.getPerformedBy() : actorName(auth));
        w.setStatus("COMPLETED");
        w.setRemarks(req.getRemarks());
        ContainerWashing saved = washingRepo.save(w);
        auditLogService.log(auth, "WASHING", "COMPLETE", "ContainerWashing", g.getDgiConNumber(),
                "Recorded " + saved.getWashType() + " wash for " + g.getDgiConNumber());
        return saved;
    }

    public List<MnrQualityCheck> listQualityChecks() {
        return qcRepo.findAllByOrderByQcIdDesc();
    }

    @Transactional
    public MnrQualityCheck submitQualityCheck(MnrQualityCheck req, Authentication auth) {
        DepotGateIn g = gateInRepo.findById(req.getGateInId())
                .orElseThrow(() -> new EntityNotFoundException("Container not found: " + req.getGateInId()));
        boolean allPass = req.isStructuralPass() && req.isWatertightPass() && req.isDoorSealPass() && req.isFloorPass();
        String result = allPass ? "PASSED" : "REWORK_REQUIRED";

        MnrQualityCheck qc = new MnrQualityCheck();
        qc.setWorkOrderId(req.getWorkOrderId());
        qc.setGateInId(g.getDgiId());
        qc.setContainerNumber(g.getDgiConNumber());
        qc.setInspectorName(req.getInspectorName() != null && !req.getInspectorName().isBlank() ? req.getInspectorName() : actorName(auth));
        qc.setStructuralPass(req.isStructuralPass());
        qc.setWatertightPass(req.isWatertightPass());
        qc.setDoorSealPass(req.isDoorSealPass());
        qc.setFloorPass(req.isFloorPass());
        qc.setResult(result);
        qc.setRemarks(req.getRemarks());
        MnrQualityCheck saved = qcRepo.save(qc);

        if ("PASSED".equals(result)) {
            g.setDgiStatus("READY_FOR_DELIVERY");
            g.setDgiDmgStatusCode("NODMG");
            if (req.getWorkOrderId() != null) {
                workOrderRepo.findById(req.getWorkOrderId()).ifPresent(wo -> {
                    estRepo.findById(wo.getEstimationId()).ifPresent(est -> {
                        est.setWorkflowStatus("COMPLETED");
                        est.setContainerStatus("AV");
                        estRepo.save(est);
                    });
                });
            }
        } else {
            g.setDgiStatus("UNDER_REPAIR");
        }
        gateInRepo.save(g);

        auditLogService.log(auth, "QUALITY_CHECK", result, "MnrQualityCheck", g.getDgiConNumber(),
                "QC " + result + " for " + g.getDgiConNumber());
        return saved;
    }

    // --- Roles & Permissions ---
    public List<Role> listRoles() {
        return roleRepo.findAll();
    }

    @Transactional
    public Role saveRolePermissions(Long roleId, Map<String, String> modulePerms, Authentication auth) {
        Role role = roleRepo.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("Role not found: " + roleId));
        role.getPermissions().clear();
        for (Map.Entry<String, String> entry : modulePerms.entrySet()) {
            RolePermission rp = new RolePermission();
            rp.setRole(role);
            rp.setModuleKey(entry.getKey());
            rp.setAccessLevel(entry.getValue().toUpperCase());
            role.getPermissions().add(rp);
        }
        Role saved = roleRepo.save(role);
        auditLogService.log(auth, "RBAC", "UPDATE_PERMISSIONS", "Role", role.getRoleCode(),
                "Updated permission matrix for role " + role.getRoleName());
        return saved;
    }

    // --- System Settings & Notifications & EDI ---
    public List<SystemSetting> listSettings() {
        return settingRepo.findAll();
    }

    @Transactional
    public List<SystemSetting> saveSettings(Map<String, String> updates, Authentication auth) {
        for (Map.Entry<String, String> e : updates.entrySet()) {
            SystemSetting s = settingRepo.findById(e.getKey()).orElse(new SystemSetting());
            s.setSettingKey(e.getKey());
            s.setSettingValue(e.getValue());
            settingRepo.save(s);
        }
        auditLogService.log(auth, "SETTINGS", "UPDATE", "SystemSetting", "BULK", "Updated system settings");
        return settingRepo.findAll();
    }

    public List<DepotNotification> listNotifications() {
        return notificationRepo.findAllByOrderByNotificationIdDesc();
    }

    @Transactional
    public DepotNotification markNotificationRead(Long id) {
        DepotNotification n = notificationRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Notification not found: " + id));
        n.setRead(true);
        return notificationRepo.save(n);
    }

    public String generateCodecoEdi(String gateType) {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMdd:HHmm"));
        List<DepotMovementLog> logs = movementRepo.findFiltered(null, gateType, null, null, null, null);
        StringBuilder sb = new StringBuilder();
        sb.append("UNB+UNOA:2+TSNENTERPRISES+SHIPPINGLINE+").append(date).append("+1'\n");
        int msgNo = 1;
        for (DepotMovementLog m : logs.stream().limit(15).toList()) {
            String moveFunc = "In".equalsIgnoreCase(m.getGateType()) ? "34" : "36";
            sb.append("UNH+").append(msgNo).append("+CODECO:D:95B:UN:ITG13'\n");
            sb.append("BGM+").append(moveFunc).append("+").append(m.getEirNumber()).append("+9'\n");
            sb.append("NAD+CF+").append(m.getLineName() != null ? m.getLineName() : "LINE").append(":160:ZZZ'\n");
            sb.append("EQD+CN+").append(m.getContainerNumber()).append("+").append(m.getIsoType() != null ? m.getIsoType() : "40HC").append(":102:5++3+4'\n");
            sb.append("DTM+7:").append(m.getMovementDate().toString().replace("-", "")).append(m.getMovementTime().replace(":", "")).append(":203'\n");
            sb.append("LOC+165+INMAA:139:6+").append(m.getDepotName()).append("'\n");
            sb.append("TDT+1++3++").append(m.getTruckNumber() != null ? m.getTruckNumber() : "TRUCK").append("'\n");
            sb.append("UNT+8+").append(msgNo).append("'\n");
            msgNo++;
        }
        sb.append("UNZ+").append(msgNo - 1).append("+1'");
        return sb.toString();
    }
}
