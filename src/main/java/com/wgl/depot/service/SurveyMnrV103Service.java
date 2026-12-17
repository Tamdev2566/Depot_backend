package com.wgl.depot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wgl.depot.dto.V103DepotDtos.*;
import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class SurveyMnrV103Service {

    private final ContainerSurveyRepository surveyRepo;
    private final SurveyDamageItemRepository damageItemRepo;
    private final DepotGateInRepository gateInRepo;
    private final ContainerVisitRepository visitRepo;
    private final ContainerHoldRepository holdRepo;
    private final DepotEstimationRepository estRepo;
    private final EstimateRevisionRepository estRevRepo;
    private final MnrTariffMasterRepository tariffRepo;
    private final MnrWorkOrderRepository woRepo;
    private final MnrQualityCheckRepository qcRepo;
    private final DepotNotificationRepository notifRepo;
    private final AuditLogService auditLogService;
    private final RbacService rbacService;
    private final ObjectMapper objectMapper;

    public SurveyMnrV103Service(
            ContainerSurveyRepository surveyRepo,
            SurveyDamageItemRepository damageItemRepo,
            DepotGateInRepository gateInRepo,
            ContainerVisitRepository visitRepo,
            ContainerHoldRepository holdRepo,
            DepotEstimationRepository estRepo,
            EstimateRevisionRepository estRevRepo,
            MnrTariffMasterRepository tariffRepo,
            MnrWorkOrderRepository woRepo,
            MnrQualityCheckRepository qcRepo,
            DepotNotificationRepository notifRepo,
            AuditLogService auditLogService,
            RbacService rbacService,
            ObjectMapper objectMapper
    ) {
        this.surveyRepo = surveyRepo;
        this.damageItemRepo = damageItemRepo;
        this.gateInRepo = gateInRepo;
        this.visitRepo = visitRepo;
        this.holdRepo = holdRepo;
        this.estRepo = estRepo;
        this.estRevRepo = estRevRepo;
        this.tariffRepo = tariffRepo;
        this.woRepo = woRepo;
        this.qcRepo = qcRepo;
        this.notifRepo = notifRepo;
        this.auditLogService = auditLogService;
        this.rbacService = rbacService;
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> listSurveysWithDamages() {
        List<ContainerSurvey> list = surveyRepo.findAllByOrderBySurveyIdDesc();
        List<Map<String, Object>> out = new ArrayList<>();
        for (ContainerSurvey s : list) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("surveyId", s.getSurveyId());
            row.put("surveyNumber", s.getSurveyNumber());
            row.put("gateInId", s.getGateInId());
            row.put("containerNumber", s.getContainerNumber());
            row.put("surveyorName", s.getSurveyorName());
            row.put("surveyDate", s.getSurveyDate() != null ? s.getSurveyDate().toString() : "");
            row.put("grade", s.getGrade());
            row.put("damageSeverity", s.getDamageSeverity());
            row.put("cleaningRequired", s.isCleaningRequired());
            row.put("structuralOk", s.isStructuralOk());
            row.put("findings", s.getFindings());
            row.put("status", s.getStatus());
            row.put("sizeType", s.getSizeType());
            row.put("lineName", s.getLineName());
            row.put("customerName", s.getCustomerName());
            row.put("workflowOutcome", s.getWorkflowOutcome());
            row.put("damageItems", damageItemRepo.findBySurveyIdOrderByDamageItemIdAsc(s.getSurveyId()));
            out.add(row);
        }
        return out;
    }

    @Transactional
    public Map<String, Object> saveFullSurvey(SurveySaveFullRequest req, Authentication auth) {
        rbacService.require(auth, "survey", "FULL");
        if (req.gateInId() == null) throw new IllegalArgumentException("Container Gate-In ID is required");

        DepotGateIn g = gateInRepo.findByIdForUpdate(req.gateInId())
                .orElseThrow(() -> new EntityNotFoundException("Container not found: " + req.gateInId()));
        rbacService.assertDepotAccess(auth, g.getDgiDpId(), g.getDgiDepotName());

        ContainerSurvey srv = req.surveyId() != null
                ? surveyRepo.findById(req.surveyId()).orElse(new ContainerSurvey())
                : surveyRepo.findFirstByGateInIdOrderBySurveyIdDesc(g.getDgiId()).orElse(new ContainerSurvey());

        boolean isNew = srv.getSurveyId() == null;
        if (isNew || srv.getSurveyNumber() == null) {
            srv.setSurveyNumber("SRV-" + LocalDate.now().getYear() + "-" + String.format("%05d", g.getDgiId()));
        }
        srv.setGateInId(g.getDgiId());
        srv.setContainerNumber(g.getDgiConNumber());
        srv.setSizeType(g.getDgiConSizeCode());
        srv.setLineName(g.getDgiLineName());
        srv.setCustomerName(g.getDgiCustomerName());
        srv.setSurveyorName(req.surveyorName() != null && !req.surveyorName().isBlank() ? req.surveyorName() : (auth != null ? auth.getName() : "Surveyor"));
        srv.setSurveyDate(req.surveyDate() != null && !req.surveyDate().isBlank() ? LocalDate.parse(req.surveyDate().substring(0, 10)) : LocalDate.now());
        srv.setGrade(req.grade() != null && !req.grade().isBlank() ? req.grade() : g.getDgiGrade());
        srv.setDamageSeverity(req.damageSeverity() != null ? req.damageSeverity().toUpperCase() : "NODMG");
        srv.setCleaningRequired(Boolean.TRUE.equals(req.cleaningRequired()));
        srv.setStructuralOk(req.structuralOk() == null || req.structuralOk());
        srv.setFindings(req.findings());
        srv.setStatus(req.status() != null && !req.status().isBlank() ? req.status().toUpperCase() : "COMPLETED");

        boolean hasRepairDamage = req.damageItems() != null && req.damageItems().stream().anyMatch(d -> !Boolean.FALSE.equals(d.repairRequired()));
        boolean isCritical = "CRITICAL".equalsIgnoreCase(srv.getDamageSeverity()) || !srv.isStructuralOk()
                || (req.damageItems() != null && req.damageItems().stream().anyMatch(d -> "CRITICAL".equalsIgnoreCase(d.severity())));
        boolean isDamaged = hasRepairDamage || (!"NODMG".equalsIgnoreCase(srv.getDamageSeverity()) && !srv.getDamageSeverity().isBlank());

        String outcome;
        if (isCritical) {
            outcome = "HOLD";
        } else if (isDamaged) {
            outcome = "PENDING_ESTIMATION";
        } else if (srv.isCleaningRequired()) {
            outcome = "PENDING_WASHING";
        } else {
            outcome = "AVAILABLE";
        }
        srv.setWorkflowOutcome(outcome);
        ContainerSurvey savedSurvey = surveyRepo.save(srv);

        // Persist multi-damage line items cleanly
        if (req.damageItems() != null) {
            damageItemRepo.deleteBySurveyId(savedSurvey.getSurveyId());
            for (SurveyDamageItemRequest itemReq : req.damageItems()) {
                SurveyDamageItem di = new SurveyDamageItem();
                di.setSurveyId(savedSurvey.getSurveyId());
                di.setComponentCode(itemReq.componentCode() != null ? itemReq.componentCode().trim().toUpperCase() : "PNL");
                di.setDamageCode(itemReq.damageCode() != null ? itemReq.damageCode().trim().toUpperCase() : "DT");
                di.setLocationCode(itemReq.locationCode() != null ? itemReq.locationCode().trim().toUpperCase() : "EXT");
                di.setPanelArea(itemReq.panelArea() != null ? itemReq.panelArea().trim().toUpperCase() : "FRONT");
                di.setRepairMethod(itemReq.repairMethod());
                di.setLengthVal(itemReq.lengthVal() != null ? itemReq.lengthVal() : BigDecimal.ZERO);
                di.setWidthVal(itemReq.widthVal() != null ? itemReq.widthVal() : BigDecimal.ZERO);
                di.setQty(itemReq.qty() != null && itemReq.qty() > 0 ? itemReq.qty() : 1);
                di.setMeasureUnit(itemReq.measureUnit() != null ? itemReq.measureUnit() : "CM");
                di.setSeverity(itemReq.severity() != null ? itemReq.severity().toUpperCase() : srv.getDamageSeverity());
                di.setResponsibility(itemReq.responsibility() != null ? itemReq.responsibility().toUpperCase() : "USER");
                di.setRepairRequired(itemReq.repairRequired() == null || itemReq.repairRequired());
                di.setRemarks(itemReq.remarks());
                damageItemRepo.save(di);
            }
        }

        // Apply automatic status transition while PRESERVING unresolved holds
        long existingActiveHolds = holdRepo.countByGateInIdAndStatus(g.getDgiId(), "ACTIVE");
        g.setDgiGrade(savedSurvey.getGrade());
        g.setDgiDmgStatusCode(savedSurvey.getDamageSeverity());
        if (!"PENDING".equalsIgnoreCase(savedSurvey.getStatus())) {
            g.setSurveyStatus("AVAILABLE".equals(outcome) ? "COMPLETED" : outcome);
            if ("HOLD".equals(outcome)) {
                g.setDgiDoNotLift(true);
                g.setDgiStatus("DO_NOT_LIFT");
                // Create active DAMAGE_HOLD if not present
                if (holdRepo.findByGateInIdAndStatus(g.getDgiId(), "ACTIVE").stream().noneMatch(h -> "DAMAGE_HOLD".equals(h.getHoldType()))) {
                    ContainerHold hold = new ContainerHold();
                    hold.setHoldRefNo("HLD-DMG-" + savedSurvey.getSurveyId() + "-" + System.currentTimeMillis() % 10000);
                    hold.setGateInId(g.getDgiId());
                    hold.setContainerNumber(g.getDgiConNumber());
                    hold.setHoldType("DAMAGE_HOLD");
                    hold.setReason("Critical damage / structural failure detected in survey " + savedSurvey.getSurveyNumber());
                    hold.setStatus("ACTIVE");
                    hold.setAppliedBy(savedSurvey.getSurveyorName());
                    holdRepo.save(hold);
                }
            } else if (existingActiveHolds > 0 || g.isDgiDoNotLift()) {
                // Critical requirement: Ensure unresolved holds remain effective even when workflow stages change!
                g.setDgiDoNotLift(true);
                g.setDgiStatus("DO_NOT_LIFT");
            } else {
                switch (outcome) {
                    case "PENDING_ESTIMATION" -> {
                        g.setDgiStatus("UNDER_ESTIMATION");
                        g.setQcApproved(false);
                    }
                    case "PENDING_WASHING" -> g.setDgiStatus("PENDING_WASHING");
                    default -> {
                        g.setDgiStatus("IN_YARD");
                        g.setQcApproved(true);
                    }
                }
            }
            gateInRepo.save(g);

            visitRepo.findByGateInId(g.getDgiId()).ifPresent(v -> {
                v.setPhysicalCondition("AVAILABLE".equals(outcome) ? "SOUND" : ("PENDING_WASHING".equals(outcome) ? "WASHING" : "DAMAGED"));
                v.setRepairStatus("PENDING_ESTIMATION".equals(outcome) ? "PENDING_ESTIMATION" : v.getRepairStatus());
                v.setHoldCount((int) holdRepo.countByGateInIdAndStatus(g.getDgiId(), "ACTIVE"));
                visitRepo.save(v);
            });
        }

        auditLogService.logDetailed(auth, g.getDgiDepotName(), "SURVEY", "SAVE_SURVEY", "ContainerSurvey",
                savedSurvey.getSurveyNumber(), null, outcome + " (Severity: " + savedSurvey.getDamageSeverity() + ")",
                savedSurvey.getFindings(), savedSurvey.getSurveyNumber(), "SUCCESS",
                "Survey " + savedSurvey.getSurveyNumber() + " saved for " + g.getDgiConNumber() + " -> " + outcome);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("survey", savedSurvey);
        res.put("workflowOutcome", outcome);
        res.put("damageItems", damageItemRepo.findBySurveyIdOrderByDamageItemIdAsc(savedSurvey.getSurveyId()));
        return res;
    }

    @Transactional
    public MnrWorkOrder createValidatedWorkOrder(Long estimationId, String assignedTo, String bayLocation,
                                                 LocalDate scheduledStart, LocalDate targetDate, Authentication auth) {
        DepotEstimation est = estRepo.findById(estimationId)
                .orElseThrow(() -> new EntityNotFoundException("Estimation not found: " + estimationId));

        if (!List.of("APPROVED", "PARTIALLY_APPROVED").contains(est.getWorkflowStatus().toUpperCase())) {
            throw new IllegalStateException("Work Order requires an APPROVED or PARTIALLY_APPROVED estimation (current status: " + est.getWorkflowStatus() + ")");
        }

        DepotGateIn g = gateInRepo.findById(est.getGateInId())
                .orElseThrow(() -> new EntityNotFoundException("Container record not found"));
        rbacService.assertDepotAccess(auth, g.getDgiDpId(), g.getDgiDepotName());

        MnrWorkOrder wo = new MnrWorkOrder();
        wo.setWoNumber("WO-" + LocalDate.now().getYear() + "-" + String.format("%05d", System.currentTimeMillis() % 100000));
        wo.setEstimationId(est.getEstId());
        wo.setGateInId(g.getDgiId());
        wo.setContainerNumber(g.getDgiConNumber());
        wo.setAssignedTo(assignedTo != null && !assignedTo.isBlank() ? assignedTo : "TSN M&R Team");
        wo.setBayLocation(bayLocation != null && !bayLocation.isBlank() ? bayLocation : "MNR-BAY-1");
        wo.setScheduledStart(scheduledStart != null ? scheduledStart : LocalDate.now());
        wo.setTargetDate(targetDate != null ? targetDate : LocalDate.now().plusDays(2));
        wo.setStatus("ISSUED");
        wo.setProgressPercent(0);
        MnrWorkOrder saved = woRepo.save(wo);

        est.setWorkflowStatus("WORK_ORDER_CREATED");
        estRepo.save(est);

        g.setDgiStatus("UNDER_REPAIR");
        gateInRepo.save(g);

        visitRepo.findByGateInId(g.getDgiId()).ifPresent(v -> {
            v.setRepairStatus("WORK_ORDER_OPEN");
            visitRepo.save(v);
        });

        auditLogService.log(auth, "MNR_WORK_ORDER", "CREATE_WO", "MnrWorkOrder", saved.getWoNumber(),
                "Created Work Order " + saved.getWoNumber() + " from approved estimate " + est.getEstimateNo());
        return saved;
    }

    @Transactional
    public MnrWorkOrder updateWorkOrderProgress(Long woId, String status, String materialUsage, BigDecimal actualHours,
                                                Integer progressPercent, String completionNotes, Authentication auth) {
        MnrWorkOrder wo = woRepo.findById(woId).orElseThrow(() -> new EntityNotFoundException("Work Order not found"));
        DepotEstimation est = estRepo.findById(wo.getEstimationId())
                .orElseThrow(() -> new EntityNotFoundException("Linked Estimation not found"));

        if (!List.of("APPROVED", "PARTIALLY_APPROVED", "WORK_ORDER_CREATED", "UNDER_REPAIR").contains(est.getWorkflowStatus().toUpperCase())) {
            throw new IllegalStateException("Cannot execute/complete repairs because estimate " + est.getEstimateNo() + " is not approved");
        }

        String st = status != null ? status.trim().toUpperCase() : "IN_PROGRESS";
        wo.setStatus(st);
        if (materialUsage != null) wo.setMaterialUsage(materialUsage);
        if (actualHours != null) wo.setActualLaborHours(actualHours);
        if (progressPercent != null) wo.setProgressPercent(Math.max(0, Math.min(100, progressPercent)));
        if (completionNotes != null) wo.setCompletionNotes(completionNotes);

        if ("IN_PROGRESS".equals(st) && wo.getStartedAt() == null) {
            wo.setStartedAt(LocalDateTime.now());
            est.setWorkflowStatus("UNDER_REPAIR");
            estRepo.save(est);
        }
        if ("COMPLETED".equals(st)) {
            wo.setCompletedAt(LocalDateTime.now());
            wo.setProgressPercent(100);
            est.setWorkflowStatus("QC_PENDING");
            estRepo.save(est);

            gateInRepo.findById(wo.getGateInId()).ifPresent(g -> {
                g.setDgiStatus("QC_PENDING");
                gateInRepo.save(g);
            });
            visitRepo.findByGateInId(wo.getGateInId()).ifPresent(v -> {
                v.setRepairStatus("QC_PENDING");
                visitRepo.save(v);
            });
            emitNotification("QC_PENDING_WO_" + wo.getWoId(), "MNR", "WARNING",
                    "QC Inspection Required: " + wo.getContainerNumber(),
                    "Work order " + wo.getWoNumber() + " completed repairs and awaits Quality Check", "/mnr-workflow");
        }
        MnrWorkOrder saved = woRepo.save(wo);
        auditLogService.log(auth, "MNR_WORK_ORDER", "UPDATE_WO", "MnrWorkOrder", saved.getWoNumber(),
                "Updated Work Order " + saved.getWoNumber() + " -> " + st);
        return saved;
    }

    @Transactional
    public MnrQualityCheck submitValidatedQualityCheck(MnrQualityCheck req, Authentication auth) {
        if (req.getGateInId() == null) throw new IllegalArgumentException("Container Gate-In ID is required");
        DepotGateIn g = gateInRepo.findByIdForUpdate(req.getGateInId())
                .orElseThrow(() -> new EntityNotFoundException("Container not found: " + req.getGateInId()));

        MnrWorkOrder wo = req.getWorkOrderId() != null
                ? woRepo.findById(req.getWorkOrderId()).orElse(null)
                : woRepo.findByContainerNumberIgnoreCaseOrderByWoIdDesc(g.getDgiConNumber()).stream()
                        .filter(w -> g.getDgiId().equals(w.getGateInId())).findFirst().orElse(null);

        if (wo == null) {
            throw new IllegalStateException("Quality Check requires a completed M&R Work Order for container " + g.getDgiConNumber());
        }

        boolean allPass = req.isStructuralPass() && req.isWatertightPass() && req.isDoorSealPass() && req.isFloorPass()
                && !"FAILED".equalsIgnoreCase(req.getResult());
        if (!allPass && (req.getFailureRemarks() == null || req.getFailureRemarks().isBlank())
                && (req.getRemarks() == null || req.getRemarks().isBlank())) {
            throw new IllegalArgumentException("Failure remarks are mandatory when Quality Check fails");
        }

        String actor = auth != null ? auth.getName() : "QC Inspector";
        MnrQualityCheck qc = new MnrQualityCheck();
        qc.setWorkOrderId(wo.getWoId());
        qc.setGateInId(g.getDgiId());
        qc.setContainerNumber(g.getDgiConNumber());
        qc.setInspectorName(req.getInspectorName() != null && !req.getInspectorName().isBlank() ? req.getInspectorName() : actor);
        qc.setStructuralPass(req.isStructuralPass());
        qc.setWatertightPass(req.isWatertightPass());
        qc.setDoorSealPass(req.isDoorSealPass());
        qc.setFloorPass(req.isFloorPass());
        qc.setResult(allPass ? "PASSED" : "FAILED");
        qc.setReworkRequired(!allPass);
        qc.setFailureRemarks(!allPass ? (req.getFailureRemarks() != null ? req.getFailureRemarks() : req.getRemarks()) : null);
        qc.setRemarks(req.getRemarks());
        qc.setCheckedAt(LocalDateTime.now());
        MnrQualityCheck saved = qcRepo.save(qc);

        DepotEstimation est = estRepo.findById(wo.getEstimationId()).orElse(null);
        long activeHolds = holdRepo.countByGateInIdAndStatus(g.getDgiId(), "ACTIVE");

        if (allPass) {
            g.setQcApproved(true);
            g.setSurveyStatus("COMPLETED");
            if (activeHolds > 0 || g.isDgiDoNotLift()) {
                g.setDgiStatus("DO_NOT_LIFT");
            } else {
                g.setDgiStatus("REPAIRED");
            }
            wo.setQcRemarks("QC PASSED: " + (req.getRemarks() != null ? req.getRemarks() : "Approved for release"));
            if (est != null) est.setWorkflowStatus("QC_PASSED");
        } else {
            // Rework loop cleanly returns container & WO back to repair
            g.setQcApproved(false);
            g.setDgiStatus("UNDER_REPAIR");
            wo.setStatus("REWORK_REQUIRED");
            wo.setProgressPercent(50);
            wo.setQcRemarks("QC FAILED: " + saved.getFailureRemarks());
            if (est != null) est.setWorkflowStatus("UNDER_REPAIR");
        }
        woRepo.save(wo);
        if (est != null) estRepo.save(est);
        gateInRepo.save(g);

        visitRepo.findByGateInId(g.getDgiId()).ifPresent(v -> {
            v.setPhysicalCondition(allPass ? "REPAIRED" : "DAMAGED");
            v.setRepairStatus(allPass ? "QC_PASSED" : "QC_FAILED");
            visitRepo.save(v);
        });

        auditLogService.logDetailed(auth, g.getDgiDepotName(), "MNR_QC", allPass ? "QC_PASSED" : "QC_FAILED", "MnrQualityCheck",
                String.valueOf(saved.getQcId()), "QC_PENDING", saved.getResult(),
                saved.getFailureRemarks(), wo.getWoNumber(), allPass ? "SUCCESS" : "REWORK",
                "QC " + saved.getResult() + " for " + g.getDgiConNumber());

        return saved;
    }

    @Transactional
    public void recordEstimateRevision(DepotEstimation est, String reason, Authentication auth) {
        try {
            EstimateRevision rev = new EstimateRevision();
            rev.setEstimationId(est.getEstId());
            rev.setRevisionNo(est.getRevisionNo() != null ? est.getRevisionNo() : 1);
            Map<String, Object> snap = new LinkedHashMap<>();
            snap.put("estimateNo", est.getEstimateNo());
            snap.put("workflowStatus", est.getWorkflowStatus());
            snap.put("totalAmount", est.getTotalAmount());
            snap.put("taxAmount", est.getTaxAmount());
            snap.put("discountAmount", est.getDiscountAmount());
            snap.put("items", est.getItems());
            rev.setSnapshotJson(objectMapper.writeValueAsString(snap));
            rev.setTotalAmount(est.getTotalAmount() != null ? est.getTotalAmount() : BigDecimal.ZERO);
            rev.setReason(reason);
            rev.setChangedBy(auth != null ? auth.getName() : "System");
            estRevRepo.save(rev);
        } catch (Exception ignored) {}
    }

    public List<EstimateRevision> getRevisions(Long estId) {
        return estRevRepo.findByEstimationIdOrderByRevisionNoDesc(estId);
    }

    public BigDecimal lookupTariffLineTotal(String component, String repair, String sizeCode, BigDecimal mhr, BigDecimal rate, int qty, String unitBasis) {
        BigDecimal labor = mhr.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        Optional<MnrTariffMaster> tariff = tariffRepo.findFirstByComponentCodeAndRepairCodeAndSizeCode(component, repair, sizeCode != null ? sizeCode : "ALL");
        BigDecimal material = tariff.map(MnrTariffMaster::getMaterialCost).orElse(BigDecimal.ZERO);
        BigDecimal mult = "FLAT".equalsIgnoreCase(unitBasis) ? BigDecimal.ONE : BigDecimal.valueOf(Math.max(1, qty));
        return labor.add(material).multiply(mult).setScale(2, RoundingMode.HALF_UP);
    }

    private void emitNotification(String refKey, String category, String severity, String title, String message, String route) {
        if (notifRepo.existsByReferenceKey(refKey)) return;
        DepotNotification n = new DepotNotification();
        n.setReferenceKey(refKey);
        n.setCategory(category);
        n.setSeverity(severity);
        n.setTitle(title);
        n.setMessage(message);
        n.setRoutePath(route);
        notifRepo.save(n);
    }
}
