package com.wgl.depot.service;

import com.wgl.depot.dto.DepotDtos.*;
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
import java.util.List;
import java.util.Map;

@Service
public class EstimationService {

    private final DepotEstimationRepository estimationRepo;
    private final DepotEstimationItemRepository itemRepo;
    private final DepotGateInRepository gateInRepo;
    private final AuditLogService auditLogService;

    @org.springframework.beans.factory.annotation.Autowired
    private ContainerHoldRepository holdRepo;

    @org.springframework.beans.factory.annotation.Autowired
    private ContainerVisitRepository visitRepo;

    @org.springframework.beans.factory.annotation.Autowired
    private RbacService rbacService;

    public EstimationService(
            DepotEstimationRepository estimationRepo,
            DepotEstimationItemRepository itemRepo,
            DepotGateInRepository gateInRepo,
            AuditLogService auditLogService
    ) {
        this.estimationRepo = estimationRepo;
        this.itemRepo = itemRepo;
        this.gateInRepo = gateInRepo;
        this.auditLogService = auditLogService;
    }

    public List<DepotEstimation> listAllEstimations() {
        return estimationRepo.findAllByOrderByEstIdDesc();
    }

    public List<Map<String, Object>> listMnrContainerOptions() {
        return gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT").stream()
                .map(g -> Map.<String, Object>of(
                        "gateInId", g.getDgiId(),
                        "containerNumber", g.getDgiConNumber(),
                        "sizeType", g.getDgiConSizeCode(),
                        "lineName", g.getDgiLineName() != null ? g.getDgiLineName() : "",
                        "damageStatus", g.getDgiDmgStatusCode(),
                        "status", g.getDgiStatus(),
                        "inDateTime", g.getDgiDate() + " " + g.getDgiTime()
                ))
                .toList();
    }

    @Transactional
    public DepotEstimation getOrInitForContainer(Long gateInId, String containerNumber) {
        if (gateInId != null) {
            return estimationRepo.findFirstByGateInIdOrderByEstIdDesc(gateInId)
                    .orElseGet(() -> initFromGateIn(gateInRepo.findById(gateInId)
                            .orElseThrow(() -> new EntityNotFoundException("Container gate-in not found: " + gateInId))));
        }
        if (containerNumber != null && !containerNumber.isBlank()) {
            return estimationRepo.findFirstByContainerNumberIgnoreCaseOrderByEstIdDesc(containerNumber.trim())
                    .orElseGet(() -> {
                        DepotGateIn g = gateInRepo.findFirstByDgiConNumberIgnoreCaseOrderByDgiIdDesc(containerNumber.trim())
                                .orElseThrow(() -> new EntityNotFoundException("Container not found: " + containerNumber));
                        return initFromGateIn(g);
                    });
        }
        return estimationRepo.findAllByOrderByEstIdDesc().stream()
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("No estimations available"));
    }

    @Transactional
    public DepotEstimation saveEstimation(EstimationSaveRequest req, Authentication auth) {
        DepotEstimation est;
        if (req.estId() != null) {
            est = estimationRepo.findById(req.estId())
                    .orElseThrow(() -> new EntityNotFoundException("Estimation not found: " + req.estId()));
        } else if (req.gateInId() != null) {
            est = estimationRepo.findFirstByGateInIdOrderByEstIdDesc(req.gateInId())
                    .orElseGet(() -> initFromGateIn(gateInRepo.findById(req.gateInId())
                            .orElseThrow(() -> new EntityNotFoundException("Gate-In not found: " + req.gateInId()))));
        } else {
            throw new IllegalArgumentException("Estimation ID or Gate-In ID is required");
        }

        if (List.of("APPROVED", "PARTIALLY_APPROVED", "WORK_ORDER_CREATED", "UNDER_REPAIR", "QC_PASSED", "BILLED", "CLOSED").contains(est.getWorkflowStatus().toUpperCase())) {
            throw new IllegalStateException("Cannot edit estimation " + est.getEstimateNo() + " after approval/work order creation");
        }
        if (req.containerStatus() != null && !req.containerStatus().isBlank()) {
            est.setContainerStatus(req.containerStatus().trim().toUpperCase());
        }
        if (req.workflowStatus() != null && !req.workflowStatus().isBlank()) {
            String nextWf = req.workflowStatus().trim().toUpperCase();
            if (List.of("APPROVED", "PARTIALLY_APPROVED", "REJECTED").contains(nextWf) && rbacService != null) {
                rbacService.require(auth, "approval", "FULL");
            }
            est.setWorkflowStatus(nextWf);
        }
        if (req.remarks() != null) {
            est.setRemarks(req.remarks());
        }

        if (req.items() != null) {
            est.getItems().clear();
            for (EstimationItemRequest itemReq : req.items()) {
                DepotEstimationItem item = buildItem(est, itemReq);
                est.getItems().add(item);
            }
        }

        recalculateTotals(est);
        est.setUpdatedAt(LocalDateTime.now());
        DepotEstimation saved = estimationRepo.save(est);
        syncGateInStatus(saved);
        auditLogService.log(auth, "ESTIMATION", "SAVE", "DepotEstimation", saved.getEstimateNo(),
                "Saved estimation " + saved.getEstimateNo() + " ($" + saved.getTotalAmount() + ")");
        return saved;
    }

    @Transactional
    public DepotEstimation addOrUpdateItem(Long estId, EstimationItemRequest itemReq, Authentication auth) {
        DepotEstimation est = estimationRepo.findById(estId)
                .orElseThrow(() -> new EntityNotFoundException("Estimation not found: " + estId));
        if (List.of("APPROVED", "PARTIALLY_APPROVED", "WORK_ORDER_CREATED", "UNDER_REPAIR", "QC_PASSED", "BILLED", "CLOSED").contains(est.getWorkflowStatus().toUpperCase())) {
            throw new IllegalStateException("Cannot modify approved/active repair estimation " + est.getEstimateNo() + ". Create a revision first.");
        }

        DepotEstimationItem item;
        if (itemReq.itemId() != null) {
            item = est.getItems().stream()
                    .filter(i -> i.getItemId().equals(itemReq.itemId()))
                    .findFirst()
                    .orElseThrow(() -> new EntityNotFoundException("Item not found: " + itemReq.itemId()));
            applyItemFields(item, itemReq);
        } else {
            item = buildItem(est, itemReq);
            est.getItems().add(item);
        }

        recalculateTotals(est);
        est.setUpdatedAt(LocalDateTime.now());
        DepotEstimation saved = estimationRepo.save(est);
        auditLogService.log(auth, "ESTIMATION", itemReq.itemId() != null ? "UPDATE_ITEM" : "ADD_ITEM",
                "DepotEstimation", saved.getEstimateNo(),
                "Updated line " + item.getCom() + "/" + item.getRpr() + " on " + saved.getEstimateNo());
        return saved;
    }

    @Transactional
    public DepotEstimation deleteItem(Long itemId, Authentication auth) {
        DepotEstimationItem item = itemRepo.findById(itemId)
                .orElseThrow(() -> new EntityNotFoundException("Estimation item not found: " + itemId));
        DepotEstimation est = item.getEstimation();
        if (List.of("APPROVED", "PARTIALLY_APPROVED", "WORK_ORDER_CREATED", "UNDER_REPAIR", "QC_PASSED", "BILLED", "CLOSED").contains(est.getWorkflowStatus().toUpperCase())) {
            throw new IllegalStateException("Cannot delete items from an approved estimation " + est.getEstimateNo());
        }
        est.getItems().remove(item);
        itemRepo.delete(item);
        recalculateTotals(est);
        est.setUpdatedAt(LocalDateTime.now());
        DepotEstimation saved = estimationRepo.save(est);
        auditLogService.log(auth, "ESTIMATION", "DELETE_ITEM", "DepotEstimation", saved.getEstimateNo(),
                "Deleted repair line from " + saved.getEstimateNo());
        return saved;
    }

    @Transactional
    public DepotEstimation updateStatus(Long estId, String workflowStatus, String reason, String approvedBy, Authentication auth) {
        DepotEstimation est = estimationRepo.findById(estId)
                .orElseThrow(() -> new EntityNotFoundException("Estimation not found: " + estId));
        if (List.of("APPROVED", "PARTIALLY_APPROVED", "WORK_ORDER_CREATED", "UNDER_REPAIR", "QC_PASSED", "BILLED", "CLOSED").contains(est.getWorkflowStatus().toUpperCase())) {
            throw new IllegalStateException("Cannot modify approved/active repair estimation " + est.getEstimateNo() + ". Create a revision first.");
        }
        String nextStatus = workflowStatus.trim().toUpperCase();
        est.setWorkflowStatus(nextStatus);
        if ("APPROVED".equals(nextStatus) || "PARTIALLY_APPROVED".equals(nextStatus)) {
            est.setApprovedBy(approvedBy != null ? approvedBy : "Admin User");
            est.setApprovedAt(LocalDateTime.now());
            est.setRejectedReason(null);
            est.setContainerStatus("REP");
        } else if ("REJECTED".equals(nextStatus)) {
            est.setRejectedReason(reason != null ? reason : "Returned for revision");
            est.setContainerStatus("DMG");
        } else if ("REVISION".equals(nextStatus) || "REVISION_REQUIRED".equals(nextStatus) || "DRAFT".equals(nextStatus)) {
            est.setRevisionNo((est.getRevisionNo() != null ? est.getRevisionNo() : 1) + 1);
            est.setRevisionReason(reason);
            est.setWorkflowStatus("DRAFT");
            est.setContainerStatus("EST");
        } else if ("COMPLETED".equals(nextStatus)) {
            est.setContainerStatus("AV");
        } else if ("SUBMITTED".equals(nextStatus)) {
            est.setSubmittedBy(approvedBy != null ? approvedBy : "Surveyor");
            est.setSubmittedAt(LocalDateTime.now());
            est.setContainerStatus("EST");
        }
        est.setUpdatedAt(LocalDateTime.now());
        DepotEstimation saved = estimationRepo.save(est);
        syncGateInStatus(saved);
        auditLogService.log(auth, "ESTIMATION", nextStatus, "DepotEstimation", saved.getEstimateNo(),
                "Estimation " + saved.getEstimateNo() + " transitioned to " + saved.getWorkflowStatus());
        return saved;
    }

    private DepotEstimation initFromGateIn(DepotGateIn g) {
        DepotEstimation est = new DepotEstimation();
        est.setEstimateNo("EST-" + LocalDate.now().getYear() + "-" + String.format("%03d", estimationRepo.count() + 1));
        est.setGateInId(g.getDgiId());
        est.setContainerNumber(g.getDgiConNumber());
        est.setSizeType(g.getDgiConSizeCode());
        est.setLineName(g.getDgiLineName());
        est.setInDateTime(g.getDgiDate() + " " + g.getDgiTime());
        est.setInParty(g.getDgiCustomerName());
        est.setInGrade(g.getDgiGrade());
        est.setInDamage(g.getDgiDmgStatusCode());
        est.setContainerStatus("NODMG".equalsIgnoreCase(g.getDgiDmgStatusCode()) ? "AV" : "DMG");
        est.setWorkflowStatus("DRAFT");
        return estimationRepo.save(est);
    }

    private DepotEstimationItem buildItem(DepotEstimation est, EstimationItemRequest req) {
        DepotEstimationItem item = new DepotEstimationItem();
        item.setEstimation(est);
        applyItemFields(item, req);
        return item;
    }

    private void applyItemFields(DepotEstimationItem item, EstimationItemRequest req) {
        item.setCom(req.com() != null ? req.com().trim().toUpperCase() : "WWW");
        item.setRpr(req.rpr() != null ? req.rpr().trim().toUpperCase() : "PA");
        item.setLoc(req.loc() != null ? req.loc().trim().toUpperCase() : "DT");
        item.setDmg(req.dmg() != null && !req.dmg().isBlank() ? req.dmg().trim().toUpperCase() : "DT");
        item.setLng(req.lng() != null ? req.lng() : BigDecimal.ZERO);
        item.setWdh(req.wdh() != null ? req.wdh() : BigDecimal.ZERO);
        int qty = req.qty() != null && req.qty() > 0 ? req.qty() : 1;
        item.setQty(qty);
        item.setMhr(req.mhr() != null ? req.mhr() : BigDecimal.ONE);
        BigDecimal lct = req.lct() != null ? req.lct() : BigDecimal.ZERO;
        BigDecimal mct = req.mct() != null ? req.mct() : BigDecimal.ZERO;
        item.setLct(lct);
        item.setMct(mct);
        BigDecimal computedTot = lct.add(mct).multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
        item.setTot(req.tot() != null && req.tot().compareTo(BigDecimal.ZERO) > 0 && qty == 1 ? req.tot() : computedTot);
        item.setRp(req.rp() != null && !req.rp().isBlank() ? req.rp().trim().toUpperCase() : "U");
        item.setRemarks(req.remarks());
    }

    private void recalculateTotals(DepotEstimation est) {
        BigDecimal user = BigDecimal.ZERO;
        BigDecimal owner = BigDecimal.ZERO;
        BigDecimal xdmg = BigDecimal.ZERO;
        BigDecimal cleaning = BigDecimal.ZERO;

        for (DepotEstimationItem item : est.getItems()) {
            BigDecimal tot = item.getTot() != null ? item.getTot() : BigDecimal.ZERO;
            String rp = item.getRp() != null ? item.getRp().toUpperCase() : "U";
            switch (rp) {
                case "O" -> owner = owner.add(tot);
                case "X" -> xdmg = xdmg.add(tot);
                case "C" -> cleaning = cleaning.add(tot);
                default -> user = user.add(tot);
            }
        }
        est.setUserCost(user.setScale(2, RoundingMode.HALF_UP));
        est.setOwnerCost(owner.setScale(2, RoundingMode.HALF_UP));
        est.setXdmgCost(xdmg.setScale(2, RoundingMode.HALF_UP));
        est.setCleaningCost(cleaning.setScale(2, RoundingMode.HALF_UP));
        est.setTotalAmount(user.add(owner).add(xdmg).add(cleaning)
                .add(est.getAdditionalCharges() != null ? est.getAdditionalCharges() : BigDecimal.ZERO)
                .add(est.getTaxAmount() != null ? est.getTaxAmount() : BigDecimal.ZERO)
                .subtract(est.getDiscountAmount() != null ? est.getDiscountAmount() : BigDecimal.ZERO)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP));
    }

    private void syncGateInStatus(DepotEstimation est) {
        gateInRepo.findById(est.getGateInId()).ifPresent(g -> {
            if (!"GATE_OUT".equals(g.getDgiStatus())) {
                boolean hasHold = g.isDgiDoNotLift() || (holdRepo != null && holdRepo.countByGateInIdAndStatus(g.getDgiId(), "ACTIVE") > 0);
                if (hasHold) {
                    g.setDgiStatus("DO_NOT_LIFT");
                } else {
                    switch (est.getWorkflowStatus()) {
                        case "COMPLETED", "QC_PASSED" -> { g.setDgiStatus("REPAIRED"); g.setQcApproved(true); }
                        case "APPROVED", "PARTIALLY_APPROVED" -> g.setDgiStatus("REPAIR_APPROVED");
                        default -> g.setDgiStatus("UNDER_ESTIMATION");
                    }
                }
                g.setUpdatedAt(LocalDateTime.now());
                gateInRepo.save(g);
                if (visitRepo != null) {
                    visitRepo.findByGateInId(g.getDgiId()).ifPresent(v -> {
                        v.setRepairStatus(est.getWorkflowStatus());
                        visitRepo.save(v);
                    });
                }
            }
        });
    }
}
