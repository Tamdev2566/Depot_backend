package com.wgl.depot.service;

import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ContainerLifecycleService {

    private final ContainerMasterRepository containerRepo;
    private final ContainerVisitRepository visitRepo;
    private final DepotGateInRepository gateInRepo;
    private final DepotGateOutRepository gateOutRepo;
    private final ContainerSurveyRepository surveyRepo;
    private final YardShiftLogRepository shiftRepo;
    private final DepotEstimationRepository estRepo;
    private final EstimateRevisionRepository estRevRepo;
    private final MnrWorkOrderRepository woRepo;
    private final ContainerWashingRepository washRepo;
    private final MnrQualityCheckRepository qcRepo;
    private final ContainerHoldRepository holdRepo;
    private final ContainerAllocationRepository allocRepo;
    private final DepotInvoiceRepository invoiceRepo;
    private final PaymentReceiptRepository receiptRepo;
    private final ContainerPhotoRepository photoRepo;

    public ContainerLifecycleService(
            ContainerMasterRepository containerRepo,
            ContainerVisitRepository visitRepo,
            DepotGateInRepository gateInRepo,
            DepotGateOutRepository gateOutRepo,
            ContainerSurveyRepository surveyRepo,
            YardShiftLogRepository shiftRepo,
            DepotEstimationRepository estRepo,
            EstimateRevisionRepository estRevRepo,
            MnrWorkOrderRepository woRepo,
            ContainerWashingRepository washRepo,
            MnrQualityCheckRepository qcRepo,
            ContainerHoldRepository holdRepo,
            ContainerAllocationRepository allocRepo,
            DepotInvoiceRepository invoiceRepo,
            PaymentReceiptRepository receiptRepo,
            ContainerPhotoRepository photoRepo
    ) {
        this.containerRepo = containerRepo;
        this.visitRepo = visitRepo;
        this.gateInRepo = gateInRepo;
        this.gateOutRepo = gateOutRepo;
        this.surveyRepo = surveyRepo;
        this.shiftRepo = shiftRepo;
        this.estRepo = estRepo;
        this.estRevRepo = estRevRepo;
        this.woRepo = woRepo;
        this.washRepo = washRepo;
        this.qcRepo = qcRepo;
        this.holdRepo = holdRepo;
        this.allocRepo = allocRepo;
        this.invoiceRepo = invoiceRepo;
        this.receiptRepo = receiptRepo;
        this.photoRepo = photoRepo;
    }

    @Transactional
    public ContainerVisit upsertOnGateIn(DepotGateIn g, Authentication auth) {
        String conNo = g.getDgiConNumber().trim().toUpperCase();
        String size = parseSize(g.getDgiConSizeCode());
        String type = parseType(g.getDgiConSizeCode());
        g.setContainerSize(size);
        g.setContainerType(type);

        ContainerMaster master = containerRepo.findByContainerNumberIgnoreCase(conNo).orElseGet(ContainerMaster::new);
        boolean returning = master.getContainerId() != null;
        master.setContainerNumber(conNo);
        master.setIsoSizeType(g.getDgiConSizeCode());
        master.setContainerSize(size);
        master.setContainerType(type);
        master.setOwnershipType(g.getOwnershipType() != null ? g.getOwnershipType() : "COC");
        if (g.getMfgYear() != null) master.setMfgYear(g.getMfgYear());
        if (g.getDgiTareWgt() != null && g.getDgiTareWgt().compareTo(BigDecimal.ZERO) > 0) master.setDefaultTareWgt(g.getDgiTareWgt());
        if (g.getDgiGrossWgt() != null && g.getDgiGrossWgt().compareTo(BigDecimal.ZERO) > 0) master.setMaxGrossWgt(g.getDgiGrossWgt());
        master.setCurrentGrade(g.getDgiGrade());
        master.setOwnerLine(g.getDgiLineName());
        master.setCurrentGateInId(g.getDgiId());
        master.setCurrentStatus(g.getDgiStatus());
        master.setTotalVisits(returning ? (master.getTotalVisits() + 1) : 1);
        master.setUpdatedAt(LocalDateTime.now());
        master = containerRepo.save(master);

        String actor = auth != null ? auth.getName() : (g.getDgiCreatedByName() != null ? g.getDgiCreatedByName() : "System");
        ContainerVisit visit = visitRepo.findByGateInId(g.getDgiId()).orElseGet(ContainerVisit::new);
        if (visit.getVisitId() == null) {
            visit.setVisitNumber("VIS-" + LocalDateTime.now().getYear() + "-" + String.format("%05d", g.getDgiId()));
            visit.setGateInAt(g.getCreatedAt() != null ? g.getCreatedAt() : LocalDateTime.now());
            visit.setCreatedBy(actor);
        }
        visit.setContainerId(master.getContainerId());
        visit.setGateInId(g.getDgiId());
        visit.setContainerNumber(conNo);
        visit.setDepotId(g.getDgiDpId());
        visit.setDepotName(g.getDgiDepotName());
        visit.setVisitStatus("IN_YARD");
        visit.setPhysicalCondition("DAMAGED".equalsIgnoreCase(g.getSurveyStatus()) ? "DAMAGED" : "PENDING_INSPECTION");
        visit.setRepairStatus("UNDER_ESTIMATION".equalsIgnoreCase(g.getDgiStatus()) ? "PENDING_ESTIMATION" : "NONE");
        visit.setAllocationStatus("UNALLOCATED");
        visit.setHoldCount(g.isDgiDoNotLift() ? 1 : 0);
        visit.setUpdatedBy(actor);
        visit.setUpdatedAt(LocalDateTime.now());
        visit = visitRepo.save(visit);

        master.setCurrentVisitId(visit.getVisitId());
        containerRepo.save(master);

        g.setContainerId(master.getContainerId());
        g.setVisitId(visit.getVisitId());
        gateInRepo.save(g);

        return visit;
    }

    public Map<String, Object> getFullLifecycle(String containerNumber, Long filterVisitId) {
        String conNo = containerNumber != null ? containerNumber.trim().toUpperCase() : "";
        ContainerMaster master = containerRepo.findByContainerNumberIgnoreCase(conNo).orElse(null);
        List<ContainerVisit> visits = visitRepo.findByContainerNumberIgnoreCaseOrderByVisitIdDesc(conNo);
        List<DepotGateIn> gateIns = gateInRepo.findByDgiConNumberIgnoreCaseOrderByDgiIdDesc(conNo);

        Map<Long, ContainerVisit> visitByGateIn = new LinkedHashMap<>();
        for (ContainerVisit v : visits) {
            if (v.getGateInId() != null) visitByGateIn.put(v.getGateInId(), v);
        }

        List<ContainerPhoto> photos = photoRepo.findByContainerNumberIgnoreCaseOrderByPhotoIdDesc(conNo);
        List<Map<String, Object>> timeline = new ArrayList<>();

        for (DepotGateIn gi : gateIns) {
            ContainerVisit v = visitByGateIn.get(gi.getDgiId());
            if (filterVisitId != null && (v == null || !filterVisitId.equals(v.getVisitId()))) continue;
            String vNo = v != null ? v.getVisitNumber() : ("VIS-GI-" + gi.getDgiId());
            Long vId = v != null ? v.getVisitId() : null;

            timeline.add(event(vId, vNo, "GATE_IN", gi.getCreatedAt(), gi.getGateOperator(), "Operator",
                    gi.getDgiDepotName(), gi.getDgiSerialNo(), null, "IN_YARD (" + gi.getDgiConSizeCode() + ")",
                    "Arrived by vehicle " + gi.getDgiVehicleNo() + " under " + gi.getDgiBkgNumber(), photos.size()));

            timeline.add(event(vId, vNo, "EIR_GENERATION", gi.getCreatedAt(), gi.getGateOperator(), "Operator",
                    gi.getDgiDepotName(), gi.getDgiEirNumber(), null, gi.getDgiEirNumber(),
                    "Gate-In EIR generated (" + gi.getDgiMoveCode() + ")", 0));

            if (gi.getDgiYardSlot() != null && !gi.getDgiYardSlot().isBlank()) {
                timeline.add(event(vId, vNo, "YARD_SLOT_ALLOCATION", gi.getCreatedAt(), gi.getGateOperator(), "Supervisor",
                        gi.getDgiDepotName(), gi.getDgiYardSlot(), null, gi.getDgiYardSlot(),
                        "Allocated initial yard stack slot " + gi.getDgiYardSlot(), 0));
            }

            // Shifts
            for (YardShiftLog sh : shiftRepo.findByContainerNumberIgnoreCaseOrderByShiftIdDesc(conNo)) {
                if (gi.getDgiId().equals(sh.getGateInId())) {
                    timeline.add(event(vId, vNo, "YARD_SHIFTING", sh.getShiftedAt(), sh.getShiftedBy(), "Supervisor",
                            gi.getDgiDepotName(), sh.getToSlot(), sh.getFromSlot(), sh.getToSlot(), sh.getReason(), 0));
                }
            }

            // Surveys
            for (ContainerSurvey srv : surveyRepo.findByContainerNumberIgnoreCaseOrderBySurveyIdDesc(conNo)) {
                if (gi.getDgiId().equals(srv.getGateInId())) {
                    String evt = "PENDING".equalsIgnoreCase(srv.getStatus()) ? "INITIAL_INSPECTION" : "DAMAGE_SURVEY";
                    timeline.add(event(vId, vNo, evt, srv.getCreatedAt(), srv.getSurveyorName(), "Surveyor",
                            gi.getDgiDepotName(), srv.getSurveyNumber(), null, srv.getDamageSeverity() + " / Grade " + srv.getGrade(),
                            srv.getFindings(), photos.size()));
                }
            }

            // Estimations & Revisions
            estRepo.findFirstByGateInIdOrderByEstIdDesc(gi.getDgiId()).ifPresent(est -> {
                timeline.add(event(vId, vNo, "ESTIMATION_CREATED", est.getCreatedAt(), est.getInParty(), "Surveyor",
                        gi.getDgiDepotName(), est.getEstimateNo(), null, "Total " + est.getTotalAmount(),
                        est.getRemarks(), 0));
                if (est.getSubmittedAt() != null) {
                    timeline.add(event(vId, vNo, "ESTIMATE_SUBMITTED", est.getSubmittedAt(), est.getSubmittedBy(), "Surveyor",
                            gi.getDgiDepotName(), est.getEstimateNo(), "DRAFT", "SUBMITTED", "Submitted for shipping line approval", 0));
                }
                if (est.getApprovedAt() != null) {
                    timeline.add(event(vId, vNo, "ESTIMATE_DECISION", est.getApprovedAt(), est.getApprovedBy(), "System Admin",
                            gi.getDgiDepotName(), est.getEstimateNo(), "SUBMITTED", est.getWorkflowStatus(),
                            est.getRejectedReason() != null ? est.getRejectedReason() : est.getRevisionReason(), 0));
                }
                for (EstimateRevision rev : estRevRepo.findByEstimationIdOrderByRevisionNoDesc(est.getEstId())) {
                    timeline.add(event(vId, vNo, "ESTIMATE_REVISION", rev.getChangedAt(), rev.getChangedBy(), "M&R",
                            gi.getDgiDepotName(), est.getEstimateNo() + "-R" + rev.getRevisionNo(), null,
                            "Rev " + rev.getRevisionNo() + " (" + rev.getTotalAmount() + ")", rev.getReason(), 0));
                }
            });

            // Work orders
            for (MnrWorkOrder wo : woRepo.findByContainerNumberIgnoreCaseOrderByWoIdDesc(conNo)) {
                if (gi.getDgiId().equals(wo.getGateInId())) {
                    timeline.add(event(vId, vNo, "WORK_ORDER", wo.getCreatedAt(), wo.getAssignedTo(), "M&R Tech",
                            gi.getDgiDepotName(), wo.getWoNumber(), null, wo.getStatus() + " (" + wo.getBayLocation() + ")",
                            wo.getCompletionNotes(), 0));
                    if (wo.getCompletedAt() != null) {
                        timeline.add(event(vId, vNo, "REPAIR_COMPLETION", wo.getCompletedAt(), wo.getAssignedTo(), "M&R Tech",
                                gi.getDgiDepotName(), wo.getWoNumber(), "IN_PROGRESS", "COMPLETED", wo.getCompletionNotes(), photos.size()));
                    }
                }
            }

            // Washings
            for (ContainerWashing ws : washRepo.findByContainerNumberIgnoreCaseOrderByWashIdDesc(conNo)) {
                if (gi.getDgiId().equals(ws.getGateInId())) {
                    timeline.add(event(vId, vNo, "WASHING", ws.getWashedAt(), ws.getPerformedBy(), "M&R",
                            gi.getDgiDepotName(), "WASH-" + ws.getWashId(), null, ws.getWashType(), ws.getRemarks(), 0));
                }
            }

            // Quality Checks
            for (MnrQualityCheck qc : qcRepo.findByContainerNumberIgnoreCaseOrderByQcIdDesc(conNo)) {
                if (gi.getDgiId().equals(qc.getGateInId())) {
                    timeline.add(event(vId, vNo, "QUALITY_CHECK", qc.getCheckedAt(), qc.getInspectorName(), "Inspector",
                            gi.getDgiDepotName(), "QC-" + qc.getQcId(), "QC_PENDING", qc.getResult(), qc.getRemarks(), 0));
                }
            }

            // Holds
            for (ContainerHold h : holdRepo.findByGateInIdOrderByHoldRecordIdDesc(gi.getDgiId())) {
                timeline.add(event(vId, vNo, "HOLD_APPLIED", h.getAppliedAt(), h.getAppliedBy(), "Admin",
                        gi.getDgiDepotName(), h.getHoldRefNo(), "CLEAR", "HOLD: " + h.getHoldType(), h.getReason(), 0));
                if (h.getReleasedAt() != null) {
                    timeline.add(event(vId, vNo, "HOLD_RELEASED", h.getReleasedAt(), h.getReleasedBy(), "Admin",
                            gi.getDgiDepotName(), h.getHoldRefNo(), "HOLD", "RELEASED", h.getReleaseRemarks(), 0));
                }
            }

            // Booking Allocations
            for (ContainerAllocation al : allocRepo.findAllByOrderByAllocationIdDesc()) {
                if (gi.getDgiId().equals(al.getGateInId())) {
                    timeline.add(event(vId, vNo, "BOOKING_ALLOCATION", al.getAllocatedAt(), al.getAllocatedBy(), "Supervisor",
                            gi.getDgiDepotName(), al.getBookingNumber(), "UNALLOCATED", al.getStatus() + " (" + al.getAllocationNo() + ")",
                            al.getCancelReason(), 0));
                }
            }
        }

        // Gate Outs
        for (DepotGateOut go : gateOutRepo.findAllByOrderByDgoIdDesc()) {
            if (conNo.equalsIgnoreCase(go.getDgoContainerNumber())) {
                ContainerVisit v = go.getGateInId() != null ? visitByGateIn.get(go.getGateInId()) : null;
                if (filterVisitId != null && (v == null || !filterVisitId.equals(v.getVisitId()))) continue;
                timeline.add(event(v != null ? v.getVisitId() : null, v != null ? v.getVisitNumber() : "VIS-OUT",
                        "GATE_OUT", go.getDgoOutDateTime(), go.getDgoCheckedBy(), "Gate Officer",
                        go.getDgoDepotName(), go.getDgoEirNumber(), "IN_YARD", "GATED_OUT (" + go.getDgoBookingNumber() + ")",
                        "Released via " + go.getDgoDoNumber() + " to truck " + go.getDgoTruckNumber(), 0));
            }
        }

        // Invoices & Payments
        for (DepotInvoice inv : invoiceRepo.findByContainerNoIgnoreCaseOrderByInvoiceIdDesc(conNo)) {
            if (filterVisitId != null) continue; // Invoices span visit cleanly when unfiltered or show separately
            timeline.add(event(null, "FINANCE", "INVOICE_GENERATION", inv.getCreatedAt(), "Accounts", "Accounts",
                    inv.getDepotName(), inv.getInvoiceNo(), null, inv.getMode() + " / " + inv.getGrandTotal() + " " + inv.getCurrency(),
                    inv.getStatus(), 0));
            for (PaymentReceipt r : receiptRepo.findByInvoiceIdOrderByReceiptIdDesc(inv.getInvoiceId())) {
                timeline.add(event(null, "FINANCE", "PAYMENT_RECEIPT", r.getCreatedAt(), r.getReceivedBy(), "Accounts",
                        inv.getDepotName(), r.getReceiptNo(), "DUE", r.getPaymentMethod() + " " + r.getAmount(), r.getRemarks(), 0));
            }
        }

        timeline.sort((a, b) -> {
            LocalDateTime ta = (LocalDateTime) a.get("timestamp");
            LocalDateTime tb = (LocalDateTime) b.get("timestamp");
            if (ta == null && tb == null) return 0;
            if (ta == null) return 1;
            if (tb == null) return -1;
            return ta.compareTo(tb);
        });

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("containerNumber", conNo);
        out.put("containerMaster", master);
        out.put("visits", visits);
        out.put("gateIns", gateIns);
        out.put("timeline", timeline);
        out.put("photos", photos);
        return out;
    }

    private Map<String, Object> event(Long visitId, String visitNumber, String type, LocalDateTime ts, String user, String role,
                                      String depot, String ref, String prev, String next, String remarks, int attachCount) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("visitId", visitId);
        m.put("visitNumber", visitNumber);
        m.put("eventType", type);
        m.put("timestamp", ts != null ? ts : LocalDateTime.now());
        m.put("user", user != null ? user : "System");
        m.put("role", role != null ? role : "System");
        m.put("depot", depot != null ? depot : "");
        m.put("referenceNumber", ref != null ? ref : "");
        m.put("previousValue", prev);
        m.put("newValue", next);
        m.put("remarks", remarks);
        m.put("attachmentsCount", attachCount);
        return m;
    }

    public static String parseSize(String sizeTypeCode) {
        if (sizeTypeCode == null || sizeTypeCode.isBlank()) return "20FT";
        String s = sizeTypeCode.trim().toUpperCase();
        if (s.startsWith("45")) return "45FT";
        if (s.startsWith("40")) return "40FT";
        return "20FT";
    }

    public static String parseType(String sizeTypeCode) {
        if (sizeTypeCode == null || sizeTypeCode.isBlank()) return "GP";
        String s = sizeTypeCode.trim().toUpperCase();
        if (s.length() >= 4) return s.substring(2, 4);
        if (s.contains("HC")) return "HC";
        if (s.contains("RF")) return "RF";
        if (s.contains("OT")) return "OT";
        if (s.contains("DC")) return "DC";
        return "GP";
    }
}
