package com.wgl.depot.controller;

import com.wgl.depot.dto.V103DepotDtos.*;
import com.wgl.depot.entity.*;
import com.wgl.depot.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
public class DepotOperationsController {

    private final DepotOperationsService opsService;
    private final RbacService rbacService;
    private final AuditLogService auditLogService;
    private final BookingAllocationService bookingAllocationService;
    private final ContainerLifecycleService lifecycleService;
    private final YardService yardService;
    private final SurveyMnrV103Service surveyMnrService;

    public DepotOperationsController(
            DepotOperationsService opsService,
            RbacService rbacService,
            AuditLogService auditLogService,
            BookingAllocationService bookingAllocationService,
            ContainerLifecycleService lifecycleService,
            YardService yardService,
            SurveyMnrV103Service surveyMnrService
    ) {
        this.opsService = opsService;
        this.rbacService = rbacService;
        this.auditLogService = auditLogService;
        this.bookingAllocationService = bookingAllocationService;
        this.lifecycleService = lifecycleService;
        this.yardService = yardService;
        this.surveyMnrService = surveyMnrService;
    }

    // --- Bookings & Delivery Orders ---
    @GetMapping("/api/DepotOnline/GetBookings")
    public List<Map<String, Object>> getBookings(Authentication auth) {
        rbacService.require(auth, "gateOut", "FULL", "VIEW");
        return bookingAllocationService.listBookingsWithBalance();
    }

    @PostMapping("/api/DepotOnline/SaveBooking")
    public DepotBooking saveBooking(@RequestBody BookingRequest req, Authentication auth) {
        rbacService.require(auth, "gateOut", "FULL");
        return bookingAllocationService.saveOrCreateBooking(req, auth);
    }

    @GetMapping("/api/DepotOnline/GetDeliveryOrders")
    public List<DepotDeliveryOrder> getDeliveryOrders(Authentication auth) {
        rbacService.require(auth, "gateOut", "FULL", "VIEW");
        return opsService.listDeliveryOrders();
    }

    @PostMapping("/api/DepotOnline/SaveDeliveryOrder")
    public DepotDeliveryOrder saveDeliveryOrder(@RequestBody DepotDeliveryOrder req, Authentication auth) {
        rbacService.require(auth, "gateOut", "FULL");
        return opsService.saveDeliveryOrder(req, auth);
    }

    // --- Container Movement History ---
    @GetMapping("/api/DepotOnline/GetContainerHistory")
    public Map<String, Object> getContainerHistory(
            @RequestParam String containerNumber,
            @RequestParam(required = false) Long visitId,
            Authentication auth
    ) {
        rbacService.require(auth, "gateIn", "FULL", "VIEW");
        return lifecycleService.getFullLifecycle(containerNumber, visitId);
    }

    @PostMapping("/api/DepotOnline/ShiftContainer")
    public YardSlot shiftContainer(@RequestBody Map<String, Object> body, Authentication auth) {
        rbacService.require(auth, "inventory", "FULL");
        Long gateInId = Long.valueOf(String.valueOf(body.get("gateInId")));
        String toSlot = String.valueOf(body.get("toSlot"));
        String reason = body.get("reason") != null ? String.valueOf(body.get("reason")) : "";
        return yardService.allocateOrShiftSlot(gateInId, toSlot, reason, auth);
    }

    @GetMapping("/api/DepotOnline/GetShiftLogs")
    public List<YardShiftLog> getShiftLogs(Authentication auth) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return opsService.listShiftLogs();
    }

    @GetMapping("/api/DepotOnline/GetHoldHistory")
    public List<ContainerHoldHistory> getHoldHistory(Authentication auth) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return opsService.listHoldHistory();
    }

    @GetMapping("/api/DepotOnline/GetReconciliations")
    public List<StockReconciliation> getReconciliations(Authentication auth) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return opsService.listReconciliations();
    }

    @PostMapping("/api/DepotOnline/SaveReconciliation")
    public StockReconciliation saveReconciliation(@RequestBody Map<String, Object> body, Authentication auth) {
        rbacService.require(auth, "inventory", "FULL");
        String depotName = body.get("depotName") != null ? String.valueOf(body.get("depotName")) : "All Depots";
        Integer physicalCount = body.get("physicalCount") != null ? Integer.valueOf(String.valueOf(body.get("physicalCount"))) : 0;
        String notes = body.get("notes") != null ? String.valueOf(body.get("notes")) : "";
        return opsService.saveReconciliation(depotName, physicalCount, notes, auth);
    }

    // --- Surveys & Photos ---
    @GetMapping("/api/DepotOnline/GetSurveys")
    public List<ContainerSurvey> getSurveys(Authentication auth) {
        rbacService.require(auth, "survey", "FULL", "VIEW");
        return opsService.listSurveys();
    }

    @PostMapping("/api/DepotOnline/SaveSurvey")
    public ContainerSurvey saveSurvey(@RequestBody ContainerSurvey req, Authentication auth) {
        rbacService.require(auth, "survey", "FULL");
        return opsService.saveSurvey(req, auth);
    }

    @GetMapping("/api/DepotOnline/GetPhotos")
    public List<ContainerPhoto> getPhotos(@RequestParam(required = false) String containerNumber, Authentication auth) {
        rbacService.require(auth, "survey", "FULL", "VIEW");
        return opsService.listPhotos(containerNumber);
    }

    @PostMapping("/api/DepotOnline/UploadPhoto")
    public ContainerPhoto uploadPhoto(@RequestBody ContainerPhoto req, Authentication auth) {
        rbacService.require(auth, "survey", "FULL");
        return opsService.uploadPhoto(req, auth);
    }

    @DeleteMapping("/api/DepotOnline/DeletePhoto/{id}")
    public Map<String, Object> deletePhoto(@PathVariable Long id, Authentication auth) {
        rbacService.require(auth, "survey", "FULL");
        opsService.deletePhoto(id, auth);
        return Map.of("success", true);
    }

    // --- Work Orders, Washings, Quality Check ---
    @GetMapping("/api/DepotOnline/GetWorkOrders")
    public List<MnrWorkOrder> getWorkOrders(Authentication auth) {
        rbacService.require(auth, "mnr", "FULL", "CREATE", "VIEW");
        return opsService.listWorkOrders();
    }

    @PostMapping("/api/DepotOnline/CreateWorkOrder")
    public MnrWorkOrder createWorkOrder(@RequestBody Map<String, Object> body, Authentication auth) {
        rbacService.require(auth, "mnr", "FULL", "CREATE");
        Long estimationId = Long.valueOf(String.valueOf(body.get("estimationId")));
        String assignedTo = body.get("assignedTo") != null ? String.valueOf(body.get("assignedTo")) : "MNR Workshop";
        String bayLocation = body.get("bayLocation") != null ? String.valueOf(body.get("bayLocation")) : "MNR-BAY-1";
        LocalDate scheduledStart = body.get("scheduledStart") != null && !String.valueOf(body.get("scheduledStart")).isBlank()
                ? LocalDate.parse(String.valueOf(body.get("scheduledStart"))) : LocalDate.now();
        LocalDate targetDate = body.get("targetDate") != null && !String.valueOf(body.get("targetDate")).isBlank()
                ? LocalDate.parse(String.valueOf(body.get("targetDate"))) : null;
        return surveyMnrService.createValidatedWorkOrder(estimationId, assignedTo, bayLocation, scheduledStart, targetDate, auth);
    }

    @PostMapping("/api/DepotOnline/UpdateWorkOrderStatus/{woId}")
    public MnrWorkOrder updateWorkOrderStatus(@PathVariable Long woId, @RequestBody Map<String, Object> body, Authentication auth) {
        rbacService.require(auth, "mnr", "FULL", "CREATE");
        String status = body.get("status") != null ? String.valueOf(body.get("status")) : "COMPLETED";
        String mat = body.get("materialUsage") != null ? String.valueOf(body.get("materialUsage")) : null;
        BigDecimal hrs = body.get("actualLaborHours") != null && !String.valueOf(body.get("actualLaborHours")).isBlank()
                ? new BigDecimal(String.valueOf(body.get("actualLaborHours"))) : null;
        Integer prog = body.get("progressPercent") != null ? Integer.valueOf(String.valueOf(body.get("progressPercent"))) : null;
        String notes = body.get("completionNotes") != null ? String.valueOf(body.get("completionNotes")) : null;
        return surveyMnrService.updateWorkOrderProgress(woId, status, mat, hrs, prog, notes, auth);
    }

    @GetMapping("/api/DepotOnline/GetWashings")
    public List<ContainerWashing> getWashings(Authentication auth) {
        rbacService.require(auth, "mnr", "FULL", "CREATE", "VIEW");
        return opsService.listWashings();
    }

    @PostMapping("/api/DepotOnline/RecordWashing")
    public ContainerWashing recordWashing(@RequestBody ContainerWashing req, Authentication auth) {
        rbacService.require(auth, "mnr", "FULL", "CREATE");
        return opsService.recordWashing(req, auth);
    }

    @GetMapping("/api/DepotOnline/GetQualityChecks")
    public List<MnrQualityCheck> getQualityChecks(Authentication auth) {
        rbacService.require(auth, "mnr", "FULL", "CREATE", "VIEW");
        return opsService.listQualityChecks();
    }

    @PostMapping("/api/DepotOnline/SubmitQualityCheck")
    public MnrQualityCheck submitQualityCheck(@RequestBody MnrQualityCheck req, Authentication auth) {
        rbacService.require(auth, "qualityCheck", "FULL", "CREATE");
        return surveyMnrService.submitValidatedQualityCheck(req, auth);
    }

    @GetMapping("/api/DepotOnline/GetSurveysFull")
    public List<Map<String, Object>> getSurveysFull(Authentication auth) {
        rbacService.require(auth, "survey", "FULL", "VIEW");
        return surveyMnrService.listSurveysWithDamages();
    }

    @PostMapping("/api/DepotOnline/SaveSurveyFull")
    public Map<String, Object> saveSurveyFull(@RequestBody SurveySaveFullRequest req, Authentication auth) {
        rbacService.require(auth, "survey", "FULL");
        return surveyMnrService.saveFullSurvey(req, auth);
    }

    // --- Administration: Roles, Permissions, Audit Logs, Notifications, Settings, EDI ---
    @GetMapping("/api/Admin/GetRoles")
    public List<Role> getRoles(Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return opsService.listRoles();
    }

    @PostMapping("/api/Admin/SaveRolePermissions/{roleId}")
    public Role saveRolePermissions(@PathVariable Long roleId, @RequestBody Map<String, String> perms, Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return opsService.saveRolePermissions(roleId, perms, auth);
    }

    @GetMapping("/api/Admin/GetAuditLogs")
    public List<AuditLog> getAuditLogs(
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            Authentication auth
    ) {
        rbacService.require(auth, "userManagement", "FULL");
        return auditLogService.searchLogs(module, action, username, startDate, endDate);
    }

    @GetMapping("/api/Admin/GetSettings")
    public List<SystemSetting> getSettings(Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return opsService.listSettings();
    }

    @PostMapping("/api/Admin/SaveSettings")
    public List<SystemSetting> saveSettings(@RequestBody Map<String, String> updates, Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return opsService.saveSettings(updates, auth);
    }

    @GetMapping("/api/Admin/GetNotifications")
    public List<DepotNotification> getNotifications(Authentication auth) {
        return opsService.listNotifications();
    }

    @PostMapping("/api/Admin/MarkNotificationRead/{id}")
    public DepotNotification markNotificationRead(@PathVariable Long id) {
        return opsService.markNotificationRead(id);
    }

    @GetMapping("/api/Admin/GenerateCodecoEdi")
    public Map<String, String> generateCodecoEdi(@RequestParam(required = false) String gateType, Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return Map.of("edi", opsService.generateCodecoEdi(gateType));
    }
}
