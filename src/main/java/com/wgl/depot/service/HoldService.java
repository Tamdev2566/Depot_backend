package com.wgl.depot.service;

import com.wgl.depot.dto.V103DepotDtos.HoldApplyRequest;
import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class HoldService {

    public static final Set<String> SUPPORTED_HOLD_TYPES = Set.of(
            "DO_NOT_LIFT", "SHIPPING_LINE_HOLD", "CUSTOMER_HOLD", "DAMAGE_HOLD",
            "FINANCIAL_HOLD", "DOCUMENTATION_HOLD", "CUSTOMS_HOLD", "ADMINISTRATIVE_HOLD"
    );

    private final ContainerHoldRepository holdRepo;
    private final ContainerHoldHistoryRepository historyRepo;
    private final DepotGateInRepository gateInRepo;
    private final ContainerVisitRepository visitRepo;
    private final DepotNotificationRepository notifRepo;
    private final RbacService rbacService;
    private final AuditLogService auditLogService;

    public HoldService(
            ContainerHoldRepository holdRepo,
            ContainerHoldHistoryRepository historyRepo,
            DepotGateInRepository gateInRepo,
            ContainerVisitRepository visitRepo,
            DepotNotificationRepository notifRepo,
            RbacService rbacService,
            AuditLogService auditLogService
    ) {
        this.holdRepo = holdRepo;
        this.historyRepo = historyRepo;
        this.gateInRepo = gateInRepo;
        this.visitRepo = visitRepo;
        this.notifRepo = notifRepo;
        this.rbacService = rbacService;
        this.auditLogService = auditLogService;
    }

    public List<ContainerHold> listAllHolds() {
        return holdRepo.findAllByOrderByHoldRecordIdDesc();
    }

    public List<ContainerHold> listActiveHoldsForContainer(Long gateInId) {
        return holdRepo.findByGateInIdAndStatus(gateInId, "ACTIVE");
    }

    public boolean hasActiveHold(DepotGateIn g) {
        if (g == null) return false;
        if (g.isDgiDoNotLift() || "DO_NOT_LIFT".equalsIgnoreCase(g.getDgiStatus())) return true;
        return holdRepo.countByGateInIdAndStatus(g.getDgiId(), "ACTIVE") > 0;
    }

    public long countActiveHolds(Long gateInId) {
        return holdRepo.countByGateInIdAndStatus(gateInId, "ACTIVE");
    }

    @Transactional
    public ContainerHold applyHold(HoldApplyRequest req, Authentication auth) {
        if (req.gateInId() == null) throw new IllegalArgumentException("Container Gate-In ID is required");
        if (req.holdType() == null || req.holdType().isBlank()) throw new IllegalArgumentException("Hold Type is required");
        if (req.reason() == null || req.reason().isBlank()) throw new IllegalArgumentException("Hold Reason is mandatory");

        DepotGateIn g = gateInRepo.findByIdForUpdate(req.gateInId())
                .orElseThrow(() -> new EntityNotFoundException("Container record not found: " + req.gateInId()));
        if ("GATE_OUT".equalsIgnoreCase(g.getDgiStatus())) {
            throw new IllegalStateException("Cannot apply hold on an already gated-out container");
        }
        rbacService.assertDepotAccess(auth, g.getDgiDpId(), g.getDgiDepotName());

        String normalizedType = req.holdType().trim().toUpperCase().replace(' ', '_');
        if (!SUPPORTED_HOLD_TYPES.contains(normalizedType)) {
            throw new IllegalArgumentException("Unsupported Hold Type: " + req.holdType());
        }

        String actor = auth != null ? auth.getName() : "System";
        ContainerHold hold = new ContainerHold();
        hold.setHoldRefNo("HLD-" + System.currentTimeMillis());
        hold.setGateInId(g.getDgiId());
        hold.setContainerNumber(g.getDgiConNumber());
        hold.setHoldType(normalizedType);
        hold.setReason(req.reason().trim());
        hold.setStatus("ACTIVE");
        hold.setAppliedBy(actor);
        hold.setAppliedAt(LocalDateTime.now());
        hold.setSupportingDocName(req.supportingDocName());
        hold.setSupportingDocData(req.supportingDocData());
        hold.setReleaseAuthority(req.releaseAuthority() != null && !req.releaseAuthority().isBlank() ? req.releaseAuthority() : "System Admin");
        ContainerHold saved = holdRepo.save(hold);

        String prevStatus = g.getDgiStatus();
        g.setDgiDoNotLift(true);
        if ("IN_YARD".equalsIgnoreCase(g.getDgiStatus()) || "REPAIRED".equalsIgnoreCase(g.getDgiStatus())) {
            g.setDgiStatus("DO_NOT_LIFT");
        }
        gateInRepo.save(g);

        long activeCount = holdRepo.countByGateInIdAndStatus(g.getDgiId(), "ACTIVE");
        visitRepo.findByGateInId(g.getDgiId()).ifPresent(v -> {
            v.setHoldCount((int) activeCount);
            visitRepo.save(v);
        });

        ContainerHoldHistory hist = new ContainerHoldHistory();
        hist.setGateInId(g.getDgiId());
        hist.setContainerNumber(g.getDgiConNumber());
        hist.setActionType("HOLD");
        hist.setHoldType(normalizedType);
        hist.setReason("[" + saved.getHoldRefNo() + "] " + req.reason().trim());
        hist.setActionBy(actor);
        historyRepo.save(hist);

        emitHoldNotification("HOLD_APPLIED_" + saved.getHoldRefNo(), "HOLD", "CRITICAL",
                "Hold Applied: " + g.getDgiConNumber(),
                normalizedType + " applied by " + actor + ": " + req.reason().trim(), "/yard-holds");

        auditLogService.logDetailed(auth, g.getDgiDepotName(), "HOLD_MANAGEMENT", "APPLY_HOLD", "ContainerHold",
                saved.getHoldRefNo(), prevStatus, "DO_NOT_LIFT (Active holds: " + activeCount + ")",
                req.reason().trim(), saved.getHoldRefNo(), "SUCCESS",
                "Applied " + normalizedType + " hold on " + g.getDgiConNumber());

        return saved;
    }

    @Transactional
    public ContainerHold releaseHold(Long holdRecordId, String releaseRemarks, Authentication auth) {
        rbacService.requireAction(auth, "inventory", "RELEASE_HOLD");
        if (releaseRemarks == null || releaseRemarks.isBlank()) {
            throw new IllegalArgumentException("Release remarks are mandatory when releasing a container hold");
        }

        ContainerHold hold = holdRepo.findById(holdRecordId)
                .orElseThrow(() -> new EntityNotFoundException("Hold record not found: " + holdRecordId));
        if (!"ACTIVE".equalsIgnoreCase(hold.getStatus())) {
            throw new IllegalStateException("Hold " + hold.getHoldRefNo() + " is already released");
        }

        DepotGateIn g = gateInRepo.findByIdForUpdate(hold.getGateInId())
                .orElseThrow(() -> new EntityNotFoundException("Container record not found: " + hold.getGateInId()));
        rbacService.assertDepotAccess(auth, g.getDgiDpId(), g.getDgiDepotName());

        String actor = auth != null ? auth.getName() : "System Admin";
        hold.setStatus("RELEASED");
        hold.setReleasedBy(actor);
        hold.setReleasedAt(LocalDateTime.now());
        hold.setReleaseRemarks(releaseRemarks.trim());
        ContainerHold saved = holdRepo.save(hold);

        long remainingActive = holdRepo.countByGateInIdAndStatus(g.getDgiId(), "ACTIVE");
        if (remainingActive == 0) {
            g.setDgiDoNotLift(false);
            if ("DO_NOT_LIFT".equalsIgnoreCase(g.getDgiStatus())) {
                g.setDgiStatus(g.isQcApproved() ? "REPAIRED" : ("DAMAGED".equalsIgnoreCase(g.getSurveyStatus()) ? "UNDER_ESTIMATION" : "IN_YARD"));
            }
        } else {
            g.setDgiDoNotLift(true); // Explicitly preserve hold lock while other holds remain!
        }
        gateInRepo.save(g);

        visitRepo.findByGateInId(g.getDgiId()).ifPresent(v -> {
            v.setHoldCount((int) remainingActive);
            visitRepo.save(v);
        });

        ContainerHoldHistory hist = new ContainerHoldHistory();
        hist.setGateInId(g.getDgiId());
        hist.setContainerNumber(g.getDgiConNumber());
        hist.setActionType("RELEASE");
        hist.setHoldType(hold.getHoldType());
        hist.setReason("[" + hold.getHoldRefNo() + "] Released: " + releaseRemarks.trim() + " (Remaining active holds: " + remainingActive + ")");
        hist.setActionBy(actor);
        historyRepo.save(hist);

        emitHoldNotification("HOLD_RELEASED_" + saved.getHoldRefNo(), "HOLD", "INFO",
                "Hold Released: " + g.getDgiConNumber(),
                hold.getHoldType() + " released by " + actor + ". Remaining active holds: " + remainingActive, "/yard-holds");

        auditLogService.logDetailed(auth, g.getDgiDepotName(), "HOLD_MANAGEMENT", "RELEASE_HOLD", "ContainerHold",
                saved.getHoldRefNo(), "ACTIVE", "RELEASED (Remaining active: " + remainingActive + ")",
                releaseRemarks.trim(), saved.getHoldRefNo(), "SUCCESS",
                "Released " + hold.getHoldType() + " on " + g.getDgiConNumber() + " (Remaining active holds: " + remainingActive + ")");

        return saved;
    }

    private void emitHoldNotification(String refKey, String category, String severity, String title, String message, String route) {
        if (notifRepo.existsByReferenceKey(refKey)) return;
        DepotNotification n = new DepotNotification();
        n.setReferenceKey(refKey);
        n.setCategory(category);
        n.setSeverity(severity);
        n.setTitle(title);
        n.setMessage(message);
        n.setRoutePath(route);
        n.setTargetRole("Yard Supervisor");
        notifRepo.save(n);
    }
}
