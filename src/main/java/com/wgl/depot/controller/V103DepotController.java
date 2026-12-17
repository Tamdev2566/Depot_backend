package com.wgl.depot.controller;

import com.wgl.depot.dto.V103DepotDtos.*;
import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import com.wgl.depot.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class V103DepotController {

    private final BookingAllocationService bookingService;
    private final HoldService holdService;
    private final YardService yardService;
    private final EdiService ediService;
    private final GateInService gateInService;
    private final ContainerMasterRepository containerRepo;
    private final ActionPermissionRepository actionPermRepo;
    private final RbacService rbacService;
    private final AuditLogService auditLogService;

    public V103DepotController(
            BookingAllocationService bookingService,
            HoldService holdService,
            YardService yardService,
            EdiService ediService,
            GateInService gateInService,
            ContainerMasterRepository containerRepo,
            ActionPermissionRepository actionPermRepo,
            RbacService rbacService,
            AuditLogService auditLogService
    ) {
        this.bookingService = bookingService;
        this.holdService = holdService;
        this.yardService = yardService;
        this.ediService = ediService;
        this.gateInService = gateInService;
        this.containerRepo = containerRepo;
        this.actionPermRepo = actionPermRepo;
        this.rbacService = rbacService;
        this.auditLogService = auditLogService;
    }

    // --- Section 2 Full Gate-In Creation (Non-ISO override, Weights, Ownership, Transport) ---
    @PostMapping("/api/DepotOnline/PostGateInV3")
    public Map<String, Object> postGateInV3(@RequestBody Map<String, Object> body, Authentication auth) {
        rbacService.require(auth, "gateIn", "FULL");
        String msg = gateInService.createGateInMap(body, auth);
        return Map.of("success", true, "message", msg);
    }

    // --- Section 1 Booking Amendments, Cancellations & Strict Container Allocations ---
    @PostMapping("/api/DepotOnline/AmendBooking/{bookingId}")
    public DepotBooking amendBooking(@PathVariable Long bookingId, @RequestBody BookingRequest req, Authentication auth) {
        return bookingService.amendBooking(bookingId, req, auth);
    }

    @PostMapping("/api/DepotOnline/CancelBooking/{bookingId}")
    public DepotBooking cancelBooking(@PathVariable Long bookingId, @RequestBody Map<String, String> body, Authentication auth) {
        return bookingService.cancelBooking(bookingId, body.get("reason"), auth);
    }

    @GetMapping("/api/DepotOnline/GetBookingAmendments/{bookingId}")
    public List<BookingAmendment> getBookingAmendments(@PathVariable Long bookingId, Authentication auth) {
        rbacService.require(auth, "gateOut", "FULL", "VIEW");
        return bookingService.getAmendments(bookingId);
    }

    @GetMapping("/api/DepotOnline/GetEligibleContainersForBooking")
    public Map<String, Object> getEligibleContainersForBooking(
            @RequestParam(required = false) Long bookingId,
            @RequestParam(required = false) String bookingNumber,
            Authentication auth
    ) {
        rbacService.require(auth, "gateOut", "FULL", "VIEW");
        return bookingService.findEligibleContainersForBooking(bookingId, bookingNumber, auth);
    }

    @PostMapping("/api/DepotOnline/ReserveContainer")
    public ContainerAllocation reserveContainer(@RequestBody ReserveContainerRequest req, Authentication auth) {
        return bookingService.reserveContainer(req, auth);
    }

    @PostMapping("/api/DepotOnline/CancelReservation/{allocationId}")
    public ContainerAllocation cancelReservation(@PathVariable Long allocationId, @RequestBody(required = false) Map<String, String> body, Authentication auth) {
        return bookingService.cancelReservation(allocationId, body != null ? body.get("reason") : null, auth);
    }

    // --- Section 4 Container Master Registry ---
    @GetMapping("/api/DepotOnline/GetContainerMasters")
    public List<ContainerMaster> getContainerMasters(Authentication auth) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return containerRepo.findAllByOrderByUpdatedAtDesc();
    }

    // --- Section 5 Interactive Yard Layout & Blocks ---
    @GetMapping("/api/Yard/GetInteractiveMap")
    public Map<String, Object> getInteractiveMap(
            @RequestParam(required = false) Long depotId,
            @RequestParam(required = false) String search,
            Authentication auth
    ) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return yardService.getInteractiveYardMap(depotId, search);
    }

    @GetMapping("/api/Yard/SuggestSlot/{gateInId}")
    public YardSlot suggestSlot(@PathVariable Long gateInId, Authentication auth) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return yardService.suggestBestSlot(gateInId);
    }

    @GetMapping("/api/Yard/GetBlocks")
    public List<YardBlock> getBlocks(@RequestParam(required = false) Long depotId, Authentication auth) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return yardService.listBlocks(depotId);
    }

    @PostMapping("/api/Yard/SaveBlock")
    public YardBlock saveBlock(@RequestBody YardBlock block, Authentication auth) {
        return yardService.saveBlock(block, auth);
    }

    @GetMapping("/api/Yard/GetSlots")
    public List<YardSlot> getSlots(@RequestParam(required = false) Long depotId, Authentication auth) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return yardService.listSlots(depotId);
    }

    // --- Section 8 Multi-Hold Management ---
    @GetMapping("/api/Hold/ListAll")
    public List<ContainerHold> listAllHolds(Authentication auth) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return holdService.listAllHolds();
    }

    @GetMapping("/api/Hold/Active/{gateInId}")
    public List<ContainerHold> listActiveHolds(@PathVariable Long gateInId, Authentication auth) {
        rbacService.require(auth, "inventory", "FULL", "VIEW");
        return holdService.listActiveHoldsForContainer(gateInId);
    }

    @PostMapping("/api/Hold/Apply")
    public ContainerHold applyHold(@RequestBody HoldApplyRequest req, Authentication auth) {
        rbacService.require(auth, "inventory", "FULL");
        return holdService.applyHold(req, auth);
    }

    @PostMapping("/api/Hold/Release/{holdRecordId}")
    public ContainerHold releaseHold(@PathVariable Long holdRecordId, @RequestBody Map<String, String> body, Authentication auth) {
        return holdService.releaseHold(holdRecordId, body.get("reason"), auth);
    }

    // --- Section 10 Granular Action Permissions ---
    @GetMapping("/api/Admin/GetActionPermissions/{roleId}")
    public List<ActionPermission> getActionPermissions(@PathVariable Long roleId, Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return actionPermRepo.findByRoleIdOrderByActionPermIdAsc(roleId);
    }

    @PostMapping("/api/Admin/SaveActionPermissions/{roleId}")
    public List<ActionPermission> saveActionPermissions(
            @PathVariable Long roleId,
            @RequestBody List<ActionPermission> items,
            Authentication auth
    ) {
        rbacService.require(auth, "userManagement", "FULL");
        for (ActionPermission item : items) {
            ActionPermission target = actionPermRepo.findByRoleIdAndModuleKeyIgnoreCase(roleId, item.getModuleKey())
                    .orElseGet(() -> {
                        ActionPermission ap = new ActionPermission();
                        ap.setRoleId(roleId);
                        ap.setModuleKey(item.getModuleKey());
                        return ap;
                    });
            target.setCanView(item.isCanView());
            target.setCanCreate(item.isCanCreate());
            target.setCanEdit(item.isCanEdit());
            target.setCanDeleteDraft(item.isCanDeleteDraft());
            target.setCanApprove(item.isCanApprove());
            target.setCanReject(item.isCanReject());
            target.setCanCancel(item.isCanCancel());
            target.setCanExport(item.isCanExport());
            target.setCanPrint(item.isCanPrint());
            target.setCanImport(item.isCanImport());
            target.setCanReleaseHold(item.isCanReleaseHold());
            target.setCanOverride(item.isCanOverride());
            target.setCanViewFinancial(item.isCanViewFinancial());
            actionPermRepo.save(target);
        }
        auditLogService.log(auth, "ADMIN", "SAVE_ACTION_PERMISSIONS", "ActionPermission", String.valueOf(roleId),
                "Updated granular action permissions for Role #" + roleId);
        return actionPermRepo.findByRoleIdOrderByActionPermIdAsc(roleId);
    }

    // --- Section 16 Full EDI Integration ---
    @GetMapping("/api/Edi/GetConfigs")
    public List<EdiPartnerConfig> getEdiConfigs(Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return ediService.listConfigs();
    }

    @PostMapping("/api/Edi/SaveConfig")
    public EdiPartnerConfig saveEdiConfig(@RequestBody EdiPartnerConfig cfg, Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return ediService.saveConfig(cfg, auth);
    }

    @GetMapping("/api/Edi/GetTransactions")
    public List<EdiTransaction> getEdiTransactions(Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return ediService.listTransactions();
    }

    @PostMapping("/api/Edi/Generate")
    public EdiTransaction generateEdi(@RequestBody Map<String, Object> body, Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        String msgType = body.get("messageType") != null ? String.valueOf(body.get("messageType")) : "CODECO";
        String line = body.get("shippingLine") != null ? String.valueOf(body.get("shippingLine")) : "HUB&LINKS";
        Long gateInId = body.get("gateInId") != null && !String.valueOf(body.get("gateInId")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("gateInId"))) : null;
        boolean force = Boolean.TRUE.equals(body.get("forceDuplicate"));
        return ediService.generateEdi(msgType, line, gateInId, force, auth);
    }

    @PostMapping("/api/Edi/Dispatch/{ediId}")
    public EdiTransaction dispatchEdi(@PathVariable Long ediId, Authentication auth) {
        rbacService.require(auth, "userManagement", "FULL");
        return ediService.dispatchOrRetry(ediId, auth);
    }
}
