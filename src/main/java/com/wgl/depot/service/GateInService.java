package com.wgl.depot.service;

import com.wgl.depot.dto.DepotDtos.*;
import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class GateInService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Set<String> GATE_OUT_ELIGIBLE_STATUSES = Set.of("IN_YARD", "REPAIRED", "READY_FOR_DELIVERY");

    private final DepotGateInRepository gateInRepo;
    private final DepotMasterRepository depotRepo;
    private final GeneralMasterRepository gmRepo;
    private final DepotMovementLogRepository movementLogRepo;
    private final AppUserRepository userRepo;
    private final ContainerHoldHistoryRepository holdHistoryRepo;
    private final YardShiftLogRepository shiftLogRepo;
    private final AuditLogService auditLogService;

    @org.springframework.beans.factory.annotation.Autowired
    private V103TransactionGuards v103Guards;

    @org.springframework.beans.factory.annotation.Autowired
    private YardService yardService;

    public GateInService(
            DepotGateInRepository gateInRepo,
            DepotMasterRepository depotRepo,
            GeneralMasterRepository gmRepo,
            DepotMovementLogRepository movementLogRepo,
            AppUserRepository userRepo,
            ContainerHoldHistoryRepository holdHistoryRepo,
            YardShiftLogRepository shiftLogRepo,
            AuditLogService auditLogService
    ) {
        this.gateInRepo = gateInRepo;
        this.depotRepo = depotRepo;
        this.gmRepo = gmRepo;
        this.movementLogRepo = movementLogRepo;
        this.userRepo = userRepo;
        this.holdHistoryRepo = holdHistoryRepo;
        this.shiftLogRepo = shiftLogRepo;
        this.auditLogService = auditLogService;
    }

    public List<GateInDto> listGateIn(String search) {
        List<DepotGateIn> list = (search != null && !search.isBlank())
                ? gateInRepo.searchAll(search.trim())
                : gateInRepo.findAllByOrderByDgiDateDescDgiIdDesc();
        return list.stream().map(this::toDto).toList();
    }

    public List<GateInDto> listYardInventory(String depotName, String status, String sizeCode, String dmgCode, Boolean doNotLift, String search) {
        return gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT").stream()
                .filter(g -> depotName == null || depotName.isBlank() || depotName.equalsIgnoreCase(g.getDgiDepotName()))
                .filter(g -> status == null || status.isBlank() || status.equalsIgnoreCase(g.getDgiStatus()))
                .filter(g -> sizeCode == null || sizeCode.isBlank() || sizeCode.equalsIgnoreCase(g.getDgiConSizeCode()))
                .filter(g -> dmgCode == null || dmgCode.isBlank() || dmgCode.equalsIgnoreCase(g.getDgiDmgStatusCode()))
                .filter(g -> doNotLift == null || g.isDgiDoNotLift() == doNotLift)
                .filter(g -> search == null || search.isBlank()
                        || g.getDgiConNumber().toUpperCase().contains(search.trim().toUpperCase())
                        || g.getDgiBkgNumber().toUpperCase().contains(search.trim().toUpperCase())
                        || (g.getDgiCustomerName() != null && g.getDgiCustomerName().toUpperCase().contains(search.trim().toUpperCase())))
                .map(this::toDto)
                .toList();
    }

    public List<GateInDto> listAvailableContainersForGateOut(boolean eligibleOnly) {
        return gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT").stream()
                .filter(g -> !eligibleOnly || (!g.isDgiDoNotLift()
                        && GATE_OUT_ELIGIBLE_STATUSES.contains(g.getDgiStatus())
                        && !"PENDING_SURVEY".equalsIgnoreCase(g.getSurveyStatus())
                        && !"UNDER_SURVEY".equalsIgnoreCase(g.getDgiStatus())))
                .map(this::toDto)
                .toList();
    }

    public GateInDto getById(Long id) {
        DepotGateIn entity = gateInRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Gate-In record not found: " + id));
        return toDto(entity);
    }

    @Transactional
    public String createGateIn(GateInRequest req, Authentication auth) {
        if (req.dgiConNumber() == null || req.dgiConNumber().isBlank()) {
            throw new IllegalArgumentException("Container number is required");
        }
        String containerNo = req.dgiConNumber().trim().toUpperCase();

        Optional<DepotGateIn> existingInYard = gateInRepo.findFirstByDgiConNumberIgnoreCaseAndDgiStatusNotOrderByDgiIdDesc(containerNo, "GATE_OUT");
        if (existingInYard.isPresent()) {
            throw new IllegalStateException("Container " + containerNo + " is already inside the depot yard (EIR: " + existingInYard.get().getDgiEirNumber() + ")");
        }

        DepotGateIn entity = new DepotGateIn();
        populateFromRequest(entity, req, auth != null ? auth.getName() : null, true);
        if (v103Guards != null) {
            v103Guards.validateGateInPreSave(entity, true, false, null, auth);
        }
        DepotGateIn saved = gateInRepo.save(entity);
        if (v103Guards != null) {
            v103Guards.postGateInSync(saved, true, auth);
        }

        if (saved.isDgiDoNotLift()) {
            ContainerHoldHistory hold = new ContainerHoldHistory();
            hold.setGateInId(saved.getDgiId());
            hold.setContainerNumber(saved.getDgiConNumber());
            hold.setActionType("HOLD");
            hold.setHoldType("DO_NOT_LIFT");
            hold.setReason(saved.getDgiRemarks() != null && !saved.getDgiRemarks().isBlank() ? saved.getDgiRemarks() : "Flagged Do-Not-Lift at Gate-In");
            hold.setActionBy(saved.getDgiCreatedByName());
            holdHistoryRepo.save(hold);
        }

        DepotMovementLog log = new DepotMovementLog();
        log.setGateInId(saved.getDgiId());
        log.setDepotName(saved.getDgiDepotName());
        log.setGateType("In");
        log.setTruckNumber(saved.getDgiVehicleNo());
        log.setContainerNumber(saved.getDgiConNumber());
        log.setIsoType(saved.getDgiConSizeCode());
        log.setDriverName(saved.getDgiDriverName());
        log.setMovementDate(saved.getDgiDate());
        log.setMovementTime(saved.getDgiTime());
        log.setEirNumber(saved.getDgiEirNumber());
        log.setStatus(isDamageInspectionStatus(saved.getDgiDmgStatusCode()) ? "Inspection" : "Completed");
        log.setSealNumber(saved.getDgiSealNo());
        log.setBookingNumber(saved.getDgiBkgNumber());
        log.setLineName(saved.getDgiLineName());
        log.setPartyName(saved.getDgiCustomerName());
        log.setRemarks(saved.getDgiRemarks());
        movementLogRepo.save(log);

        auditLogService.log(auth, "GATE_IN", "CREATE", "DepotGateIn", String.valueOf(saved.getDgiId()),
                "Gate-In created for " + saved.getDgiConNumber() + " (" + saved.getDgiEirNumber() + ")");

        return "Gate-In Entry Saved Successfully (" + saved.getDgiEirNumber() + ")";
    }

    @Transactional
    public String createGateInMap(java.util.Map<String, Object> body, Authentication auth) {
        String conNo = strVal(body.get("DGI_CON_NUMBER")).toUpperCase();
        if (conNo.isBlank()) throw new IllegalArgumentException("Container number is required");

        boolean nonIsoOverride = Boolean.TRUE.equals(body.get("DGI_NON_ISO_OVERRIDE"))
                || "true".equalsIgnoreCase(String.valueOf(body.get("DGI_NON_ISO_OVERRIDE")));
        String nonIsoReason = strVal(body.get("DGI_NON_ISO_REASON"));

        DepotGateIn entity = new DepotGateIn();
        Long dpId = body.get("DGI_DP_ID") != null ? Long.valueOf(String.valueOf(body.get("DGI_DP_ID"))) : 1L;
        DepotMaster depot = depotRepo.findById(dpId)
                .orElse(depotRepo.findByDepotCode("NPLH").orElse(depotRepo.findAll().stream().findFirst().orElse(null)));
        entity.setDgiDpId(depot != null ? depot.getDepotId() : 1L);
        entity.setDgiDepotName(!strVal(body.get("DGI_DEPOT_NAME")).isBlank() ? strVal(body.get("DGI_DEPOT_NAME"))
                : (depot != null ? depot.getDepotName() : "North Port Logistics Hub"));

        entity.setDgiConNumber(conNo);
        entity.setDgiBkgNumber(!strVal(body.get("DGI_BKG_NUMBER")).isBlank() ? strVal(body.get("DGI_BKG_NUMBER")).toUpperCase() : "BK-PENDING");
        entity.setDgiDate(parseDate(strVal(body.get("DGI_DATE"))));
        entity.setDgiTime(!strVal(body.get("DGI_TIME")).isBlank() ? strVal(body.get("DGI_TIME")) : LocalTime.now().format(TIME_FMT));

        Long szId = body.get("DGI_CON_SIZE") != null && !strVal(body.get("DGI_CON_SIZE")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("DGI_CON_SIZE"))) : null;
        GeneralMaster sizeGm = resolveMaster("CONTAINER_SIZE_TYPE", szId, strVal(body.get("DGI_CON_SIZE_CODE")), "40HC");
        if (sizeGm != null) {
            entity.setDgiConSize(sizeGm.getGmId());
            entity.setDgiConSizeCode(sizeGm.getGmCode());
        } else {
            entity.setDgiConSizeCode(!strVal(body.get("DGI_CON_SIZE_CODE")).isBlank() ? strVal(body.get("DGI_CON_SIZE_CODE")).toUpperCase() : "40HC");
        }

        Long mvId = body.get("DGI_MOVE_ID") != null && !strVal(body.get("DGI_MOVE_ID")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("DGI_MOVE_ID"))) : null;
        GeneralMaster moveGm = resolveMaster("CON_GATEIN_MOVE", mvId, strVal(body.get("DGI_MOVE_CODE")), "GATEIN");
        if (moveGm != null) {
            entity.setDgiMoveId(moveGm.getGmId());
            entity.setDgiMoveCode(moveGm.getGmCode());
        } else {
            entity.setDgiMoveCode(!strVal(body.get("DGI_MOVE_CODE")).isBlank() ? strVal(body.get("DGI_MOVE_CODE")) : "GATEIN");
        }

        Long dmgId = body.get("DGI_DMG_STATUS") != null && !strVal(body.get("DGI_DMG_STATUS")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("DGI_DMG_STATUS"))) : null;
        GeneralMaster dmgGm = resolveMaster("CON_DMG_STATUS", dmgId, strVal(body.get("DGI_DMG_STATUS_CODE")), "NODMG");
        if (dmgGm != null) {
            entity.setDgiDmgStatus(dmgGm.getGmId());
            entity.setDgiDmgStatusCode(dmgGm.getGmCode());
        } else {
            entity.setDgiDmgStatusCode(!strVal(body.get("DGI_DMG_STATUS_CODE")).isBlank() ? strVal(body.get("DGI_DMG_STATUS_CODE")) : "NODMG");
        }

        boolean doNotLift = parseBoolean(body.get("DGI_DO_NOT_LIFT"));
        entity.setDgiDoNotLift(doNotLift);
        BigDecimal gross = body.get("DGI_GROSS_WGT") != null ? new BigDecimal(String.valueOf(body.get("DGI_GROSS_WGT"))) : BigDecimal.valueOf(30480);
        BigDecimal tare = body.get("DGI_TARE_WGT") != null ? new BigDecimal(String.valueOf(body.get("DGI_TARE_WGT"))) : BigDecimal.valueOf(3800);
        entity.setDgiGrossWgt(gross);
        entity.setDgiTareWgt(tare);
        entity.setDgiPayload(gross.subtract(tare));
        entity.setWeightUnit(!strVal(body.get("DGI_WEIGHT_UNIT")).isBlank() ? strVal(body.get("DGI_WEIGHT_UNIT")).toUpperCase() : "KG");
        entity.setOwnershipType(!strVal(body.get("DGI_OWNERSHIP_TYPE")).isBlank() ? strVal(body.get("DGI_OWNERSHIP_TYPE")).toUpperCase() : "COC");
        if (body.get("DGI_MFG_YEAR") != null && !strVal(body.get("DGI_MFG_YEAR")).isBlank()) {
            entity.setMfgYear(Integer.valueOf(String.valueOf(body.get("DGI_MFG_YEAR"))));
        }
        entity.setDgiGrade(!strVal(body.get("DGI_GRADE")).isBlank() ? strVal(body.get("DGI_GRADE")) : "C/W");
        entity.setDgiLineName(!strVal(body.get("DGI_LINE_NAME")).isBlank() ? strVal(body.get("DGI_LINE_NAME")).toUpperCase() : "HUB&LINKS");
        entity.setDgiCustomerName(!strVal(body.get("DGI_CUSTOMER_NAME")).isBlank() ? strVal(body.get("DGI_CUSTOMER_NAME")) : "OFB Tech Pvt Ltd");
        entity.setDgiVehicleNo(!strVal(body.get("DGI_VEHICLE_NO")).isBlank() ? strVal(body.get("DGI_VEHICLE_NO")).toUpperCase() : "TN04AS5762");
        entity.setTrailerNo(!strVal(body.get("DGI_TRAILER_NO")).isBlank() ? strVal(body.get("DGI_TRAILER_NO")).toUpperCase() : entity.getDgiVehicleNo());
        entity.setDgiDriverName(!strVal(body.get("DGI_DRIVER_NAME")).isBlank() ? strVal(body.get("DGI_DRIVER_NAME")) : "Depot Driver");
        entity.setDriverPhone(strVal(body.get("DGI_DRIVER_PHONE")));
        entity.setDgiTransporter(!strVal(body.get("DGI_TRANSPORTER")).isBlank() ? strVal(body.get("DGI_TRANSPORTER")) : "SVT");
        entity.setDgiSealNo(strVal(body.get("DGI_SEAL_NO")));
        entity.setDgiRemarks(strVal(body.get("DGI_REMARKS")));

        String requestedSlot = strVal(body.get("DGI_YARD_SLOT")).toUpperCase();
        if (requestedSlot.isBlank() && yardService != null) {
            YardSlot best = yardService.findBestEmptySlot(entity.getDgiDpId(), entity.getDgiLineName(), null, entity.getDgiConSizeCode());
            requestedSlot = best != null ? best.getSlotCode() : generateYardSlot();
        }
        entity.setDgiYardSlot(requestedSlot);

        long uniqSeq = System.currentTimeMillis() % 100000L;
        entity.setDgiSerialNo("S" + (gateInRepo.count() + 1000) + "-" + uniqSeq);
        entity.setDgiEirNumber("EIR-" + LocalDate.now().getYear() + "-" + String.format("%05d", gateInRepo.count() + 1) + "-" + (uniqSeq % 900 + 100));

        if (doNotLift) {
            entity.setDgiStatus("DO_NOT_LIFT");
            entity.setSurveyStatus("HOLD");
        } else if (isDamageInspectionStatus(entity.getDgiDmgStatusCode())) {
            entity.setDgiStatus("UNDER_ESTIMATION");
            entity.setSurveyStatus("PENDING_SURVEY");
        } else if (Boolean.TRUE.equals(body.get("REQUIRE_SURVEY")) || "EMPTY".equalsIgnoreCase(strVal(body.get("DGI_EMPTY_LOADED")))) {
            entity.setDgiStatus("UNDER_SURVEY");
            entity.setSurveyStatus("PENDING_SURVEY");
        } else {
            entity.setDgiStatus("IN_YARD");
            entity.setSurveyStatus("COMPLETED");
            entity.setQcApproved(true);
        }

        AppUser actor = auth != null && auth.getName() != null ? userRepo.findByIdentifier(auth.getName()).orElse(null) : null;
        entity.setDgiCreatedBy(actor != null ? actor.getUserId() : 1L);
        entity.setDgiCreatedByName(actor != null ? actor.getUserName() : "Admin User");
        entity.setGateOperator(!strVal(body.get("DGI_GATE_OPERATOR")).isBlank() ? strVal(body.get("DGI_GATE_OPERATOR")) : entity.getDgiCreatedByName());

        if (v103Guards != null) {
            v103Guards.validateGateInPreSave(entity, true, nonIsoOverride, nonIsoReason, auth);
        }

        DepotGateIn saved = gateInRepo.save(entity);
        if (v103Guards != null) {
            v103Guards.postGateInSync(saved, true, auth);
        }

        DepotMovementLog log = new DepotMovementLog();
        log.setGateInId(saved.getDgiId());
        log.setDepotName(saved.getDgiDepotName());
        log.setGateType("In");
        log.setTruckNumber(saved.getDgiVehicleNo());
        log.setContainerNumber(saved.getDgiConNumber());
        log.setIsoType(saved.getDgiConSizeCode());
        log.setDriverName(saved.getDgiDriverName());
        log.setMovementDate(saved.getDgiDate());
        log.setMovementTime(saved.getDgiTime());
        log.setEirNumber(saved.getDgiEirNumber());
        log.setStatus(isDamageInspectionStatus(saved.getDgiDmgStatusCode()) ? "Inspection" : "Completed");
        log.setSealNumber(saved.getDgiSealNo());
        log.setBookingNumber(saved.getDgiBkgNumber());
        log.setLineName(saved.getDgiLineName());
        log.setPartyName(saved.getDgiCustomerName());
        log.setRemarks(saved.getDgiRemarks());
        movementLogRepo.save(log);

        auditLogService.logDetailed(auth, saved.getDgiDepotName(), "GATE_IN", "CREATE", "DepotGateIn",
                saved.getDgiConNumber(), null, saved.getDgiStatus() + " (" + saved.getDgiYardSlot() + ")",
                saved.isNonIsoOverride() ? saved.getNonIsoReason() : saved.getDgiRemarks(), saved.getDgiEirNumber(), "SUCCESS",
                "Gate-In created for " + saved.getDgiConNumber() + " (" + saved.getDgiEirNumber() + ")");

        return "Gate-In Entry Saved Successfully (" + saved.getDgiEirNumber() + ")";
    }

    private static String strVal(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    @Transactional
    public String updateGateIn(Long id, GateInRequest req, Authentication auth) {
        DepotGateIn entity = gateInRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Gate-In record not found: " + id));
        populateFromRequest(entity, req, auth != null ? auth.getName() : null, false);
        if (v103Guards != null) {
            v103Guards.validateGateInPreSave(entity, false, entity.isNonIsoOverride(), entity.getNonIsoReason(), auth);
        }
        entity.setUpdatedAt(LocalDateTime.now());
        DepotGateIn saved = gateInRepo.save(entity);
        auditLogService.log(auth, "GATE_IN", "UPDATE", "DepotGateIn", String.valueOf(saved.getDgiId()),
                "Updated Gate-In " + saved.getDgiConNumber());
        return "Gate-In Entry Updated Successfully (" + saved.getDgiConNumber() + ")";
    }

    @Transactional
    public GateInDto toggleDoNotLift(Long id, String reason, String holdType, Authentication auth) {
        DepotGateIn entity = gateInRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Gate-In record not found: " + id));
        boolean next = !entity.isDgiDoNotLift();
        entity.setDgiDoNotLift(next);
        if (!"GATE_OUT".equals(entity.getDgiStatus())) {
            entity.setDgiStatus(next ? "DO_NOT_LIFT" : (isDamageInspectionStatus(entity.getDgiDmgStatusCode()) ? "UNDER_ESTIMATION" : "IN_YARD"));
        }
        entity.setUpdatedAt(LocalDateTime.now());
        DepotGateIn saved = gateInRepo.save(entity);

        AppUser actor = auth != null && auth.getName() != null ? userRepo.findByIdentifier(auth.getName()).orElse(null) : null;
        String actorName = actor != null ? actor.getUserName() : "Admin User";

        ContainerHoldHistory h = new ContainerHoldHistory();
        h.setGateInId(saved.getDgiId());
        h.setContainerNumber(saved.getDgiConNumber());
        h.setActionType(next ? "HOLD" : "RELEASE");
        h.setHoldType(holdType != null && !holdType.isBlank() ? holdType : "DO_NOT_LIFT");
        h.setReason(reason != null && !reason.isBlank() ? reason : (next ? "Hold placed on container" : "Hold released for operations"));
        h.setActionBy(actorName);
        holdHistoryRepo.save(h);

        auditLogService.log(auth, "YARD_HOLD", next ? "HOLD" : "RELEASE", "DepotGateIn", String.valueOf(saved.getDgiId()),
                (next ? "Placed hold on " : "Released hold from ") + saved.getDgiConNumber() + ": " + h.getReason());

        return toDto(saved);
    }

    @Transactional
    public GateInDto updateYardSlot(Long id, YardSlotUpdateRequest req, Authentication auth) {
        DepotGateIn entity = gateInRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Gate-In record not found: " + id));
        String oldSlot = entity.getDgiYardSlot();
        if (req.yardSlot() != null && !req.yardSlot().isBlank()) {
            String nextSlot = req.yardSlot().trim().toUpperCase();
            if (!nextSlot.equals(oldSlot)) {
                entity.setDgiYardSlot(nextSlot);
                AppUser actor = auth != null && auth.getName() != null ? userRepo.findByIdentifier(auth.getName()).orElse(null) : null;
                YardShiftLog shift = new YardShiftLog();
                shift.setGateInId(entity.getDgiId());
                shift.setContainerNumber(entity.getDgiConNumber());
                shift.setFromSlot(oldSlot != null ? oldSlot : "UNASSIGNED");
                shift.setToSlot(nextSlot);
                shift.setReason(req.remarks() != null && !req.remarks().isBlank() ? req.remarks() : "Yard slot reallocation");
                shift.setShiftedBy(actor != null ? actor.getUserName() : "Admin User");
                shiftLogRepo.save(shift);
            }
        }
        if (req.grade() != null && !req.grade().isBlank()) {
            entity.setDgiGrade(req.grade().trim());
        }
        if (req.doNotLift() != null) {
            entity.setDgiDoNotLift(req.doNotLift());
        }
        if (req.status() != null && !req.status().isBlank()) {
            entity.setDgiStatus(req.status().trim().toUpperCase());
        }
        if (req.remarks() != null) {
            entity.setDgiRemarks(req.remarks());
        }
        entity.setUpdatedAt(LocalDateTime.now());
        DepotGateIn saved = gateInRepo.save(entity);
        auditLogService.log(auth, "YARD_INVENTORY", "UPDATE_SLOT", "DepotGateIn", String.valueOf(saved.getDgiId()),
                "Updated yard details for " + saved.getDgiConNumber() + " (Slot: " + saved.getDgiYardSlot() + ")");
        return toDto(saved);
    }

    @Transactional
    public void deleteGateIn(Long id, Authentication auth) {
        DepotGateIn entity = gateInRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Gate-In record not found: " + id));
        if ("GATE_OUT".equalsIgnoreCase(entity.getDgiStatus())) {
            throw new IllegalStateException("Cannot delete container that has already gated out.");
        }
        auditLogService.log(auth, "GATE_IN", "DELETE", "DepotGateIn", String.valueOf(entity.getDgiId()),
                "Deleted Gate-In record " + entity.getDgiConNumber());
        gateInRepo.delete(entity);
    }

    @Transactional
    public List<String> bulkImport(List<GateInRequest> requests, Authentication auth) {
        List<String> results = new ArrayList<>();
        for (GateInRequest req : requests) {
            try {
                results.add(createGateIn(req, auth));
            } catch (Exception ex) {
                results.add((req.dgiConNumber() != null ? req.dgiConNumber() : "ROW") + ": " + ex.getMessage());
            }
        }
        return results;
    }

    private void populateFromRequest(DepotGateIn entity, GateInRequest req, String authenticatedEmail, boolean isNew) {
        String containerNo = req.dgiConNumber().trim().toUpperCase();
        entity.setDgiConNumber(containerNo);
        entity.setDgiBkgNumber(req.dgiBkgNumber() != null && !req.dgiBkgNumber().isBlank() ? req.dgiBkgNumber().trim().toUpperCase() : "BK-PENDING");

        DepotMaster depot = null;
        if (req.dgiDpId() != null) {
            depot = depotRepo.findById(req.dgiDpId()).orElse(null);
        }
        if (depot == null) {
            depot = depotRepo.findByDepotCode("NPLH").orElse(depotRepo.findAll().stream().findFirst().orElse(null));
        }
        if (depot != null) {
            entity.setDgiDpId(depot.getDepotId());
            entity.setDgiDepotName(req.dgiDepotName() != null && !req.dgiDepotName().isBlank() ? req.dgiDepotName() : depot.getDepotName());
        } else {
            entity.setDgiDpId(1L);
            entity.setDgiDepotName("North Port Logistics Hub");
        }

        LocalDate gateDate = parseDate(req.dgiDate());
        entity.setDgiDate(gateDate);
        entity.setDgiTime(req.dgiTime() != null && !req.dgiTime().isBlank() ? req.dgiTime() : LocalTime.now().format(TIME_FMT));

        GeneralMaster sizeGm = resolveMaster("CONTAINER_SIZE_TYPE", req.dgiConSize(), req.dgiConSizeCode(), "40HC");
        if (sizeGm != null) {
            entity.setDgiConSize(sizeGm.getGmId());
            entity.setDgiConSizeCode(sizeGm.getGmCode());
        } else {
            entity.setDgiConSizeCode(req.dgiConSizeCode() != null ? req.dgiConSizeCode() : "40HC");
        }

        GeneralMaster moveGm = resolveMaster("CON_GATEIN_MOVE", req.dgiMoveId(), req.dgiMoveCode(), "GATEIN");
        if (moveGm != null) {
            entity.setDgiMoveId(moveGm.getGmId());
            entity.setDgiMoveCode(moveGm.getGmCode());
        } else {
            entity.setDgiMoveCode(req.dgiMoveCode() != null ? req.dgiMoveCode() : "GATEIN");
        }

        GeneralMaster dmgGm = resolveMaster("CON_DMG_STATUS", req.dgiDmgStatus(), req.dgiDmgStatusCode(), "NODMG");
        if (dmgGm != null) {
            entity.setDgiDmgStatus(dmgGm.getGmId());
            entity.setDgiDmgStatusCode(dmgGm.getGmCode());
        } else {
            entity.setDgiDmgStatusCode(req.dgiDmgStatusCode() != null ? req.dgiDmgStatusCode() : "NODMG");
        }

        boolean doNotLift = parseBoolean(req.dgiDoNotLift());
        entity.setDgiDoNotLift(doNotLift);

        BigDecimal gross = req.dgiGrossWgt() != null ? req.dgiGrossWgt() : BigDecimal.valueOf(30480);
        BigDecimal tare = req.dgiTareWgt() != null ? req.dgiTareWgt() : BigDecimal.valueOf(3800);
        BigDecimal payload = (req.dgiPayload() != null && req.dgiPayload().compareTo(BigDecimal.ZERO) > 0)
                ? req.dgiPayload()
                : gross.subtract(tare).max(BigDecimal.ZERO);
        entity.setDgiGrossWgt(gross);
        entity.setDgiTareWgt(tare);
        entity.setDgiPayload(payload);

        entity.setDgiGrade(req.dgiGrade() != null && !req.dgiGrade().isBlank() ? req.dgiGrade() : "C/W");
        entity.setDgiLineName(req.dgiLineName() != null && !req.dgiLineName().isBlank() ? req.dgiLineName().toUpperCase() : "HUB&LINKS");
        entity.setDgiCustomerName(req.dgiCustomerName() != null && !req.dgiCustomerName().isBlank() ? req.dgiCustomerName() : "OFB Tech Pvt Ltd");
        entity.setDgiVehicleNo(req.dgiVehicleNo() != null && !req.dgiVehicleNo().isBlank() ? req.dgiVehicleNo().toUpperCase() : "TN04AS5762");
        entity.setDgiDriverName(req.dgiDriverName() != null && !req.dgiDriverName().isBlank() ? req.dgiDriverName() : "Depot Driver");
        entity.setDgiTransporter(req.dgiTransporter() != null && !req.dgiTransporter().isBlank() ? req.dgiTransporter() : "SVT");
        entity.setDgiSealNo(req.dgiSealNo());
        String slotAssigned = (req.dgiYardSlot() != null && !req.dgiYardSlot().isBlank())
                ? req.dgiYardSlot().toUpperCase()
                : null;
        if (slotAssigned == null && yardService != null) {
            YardSlot best = yardService.findBestEmptySlot(entity.getDgiDpId(), entity.getDgiLineName(), null, entity.getDgiConSizeCode());
            slotAssigned = best != null ? best.getSlotCode() : generateYardSlot();
        } else if (slotAssigned == null) {
            slotAssigned = generateYardSlot();
        }
        entity.setDgiYardSlot(slotAssigned);
        entity.setDgiRemarks(req.dgiRemarks());

        if (isNew) {
            long seq = gateInRepo.count() + 1000 + (System.currentTimeMillis() % 1000L);
            entity.setDgiSerialNo("S" + seq);
            entity.setDgiEirNumber("EIR-" + LocalDate.now().getYear() + "-" + String.format("%05d", gateInRepo.count() + 1) + "-" + (System.currentTimeMillis() % 900 + 100));
            if (doNotLift) {
                entity.setDgiStatus("DO_NOT_LIFT");
            } else if (isDamageInspectionStatus(entity.getDgiDmgStatusCode())) {
                entity.setDgiStatus("UNDER_ESTIMATION");
            } else {
                entity.setDgiStatus("IN_YARD");
            }
        } else if (req.dgiStatus() != null && !req.dgiStatus().isBlank()) {
            entity.setDgiStatus(req.dgiStatus());
        } else if (doNotLift && !"GATE_OUT".equals(entity.getDgiStatus())) {
            entity.setDgiStatus("DO_NOT_LIFT");
        }

        AppUser actor = authenticatedEmail != null ? userRepo.findByIdentifier(authenticatedEmail).orElse(null) : null;
        if (actor != null) {
            entity.setDgiCreatedBy(actor.getUserId());
            entity.setDgiCreatedByName(actor.getUserName());
        } else {
            entity.setDgiCreatedBy(req.dgiCreatedBy() != null ? req.dgiCreatedBy() : 1L);
            entity.setDgiCreatedByName("Admin User");
        }
    }

    private GeneralMaster resolveMaster(String refCode, Long id, String code, String fallbackCode) {
        if (id != null) {
            Optional<GeneralMaster> found = gmRepo.findById(id);
            if (found.isPresent()) return found.get();
        }
        if (code != null && !code.isBlank()) {
            Optional<GeneralMaster> found = gmRepo.findFirstByGmReferenceCodeAndGmCodeOrderByGmIdAsc(refCode, code.trim().toUpperCase());
            if (found.isPresent()) return found.get();
        }
        return gmRepo.findFirstByGmReferenceCodeAndGmCodeOrderByGmIdAsc(refCode, fallbackCode).orElse(null);
    }

    private boolean isDamageInspectionStatus(String dmgCode) {
        return "REPAIR".equalsIgnoreCase(dmgCode) || "CRIT".equalsIgnoreCase(dmgCode) || "MINOR".equalsIgnoreCase(dmgCode);
    }

    private String generateYardSlot() {
        long count = gateInRepo.countInYard() + 1;
        char block = (char) ('A' + (count % 4));
        long row = (count % 9) + 1;
        long tier = (count % 3) + 1;
        return block + "-0" + row + "-" + tier;
    }

    private LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) return LocalDate.now();
        try {
            if (raw.length() >= 10) {
                return LocalDate.parse(raw.substring(0, 10));
            }
            return LocalDate.parse(raw);
        } catch (Exception ex) {
            return LocalDate.now();
        }
    }

    private boolean parseBoolean(Object val) {
        if (val == null) return false;
        if (val instanceof Boolean b) return b;
        if (val instanceof Number n) return n.intValue() == 1;
        String s = val.toString().trim().toLowerCase();
        return "1".equals(s) || "true".equals(s) || "yes".equals(s);
    }

    public GateInDto toDto(DepotGateIn g) {
        long dwell = g.getDgiDate() != null ? Math.max(0, ChronoUnit.DAYS.between(g.getDgiDate(), LocalDate.now())) : 0;
        return new GateInDto(
                g.getDgiId(),
                g.getDgiSerialNo(),
                g.getDgiEirNumber(),
                g.getDgiDpId(),
                g.getDgiDepotName(),
                g.getDgiDate() != null ? g.getDgiDate().toString() : "",
                g.getDgiTime(),
                g.getDgiConNumber(),
                g.getDgiConSize(),
                g.getDgiConSizeCode(),
                g.getDgiMoveId(),
                g.getDgiMoveCode(),
                g.getDgiBkgNumber(),
                g.getDgiDmgStatus(),
                g.getDgiDmgStatusCode(),
                g.isDgiDoNotLift() ? 1 : 0,
                g.getDgiGrossWgt(),
                g.getDgiTareWgt(),
                g.getDgiPayload(),
                g.getDgiGrade(),
                g.getDgiLineName(),
                g.getDgiCustomerName(),
                g.getDgiVehicleNo(),
                g.getDgiDriverName(),
                g.getDgiTransporter(),
                g.getDgiSealNo(),
                g.getDgiYardSlot(),
                g.getDgiStatus(),
                g.getDgiRemarks(),
                g.getDgiCreatedBy(),
                g.getDgiCreatedByName(),
                dwell
        );
    }
}
