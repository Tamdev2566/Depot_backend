package com.wgl.depot.service;

import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class YardService {

    private final YardBlockRepository blockRepo;
    private final YardSlotRepository slotRepo;
    private final DepotMasterRepository depotRepo;
    private final DepotGateInRepository gateInRepo;
    private final YardShiftLogRepository shiftRepo;
    private final ContainerAllocationRepository allocationRepo;
    private final DepotEstimationRepository estimationRepo;
    private final ContainerHoldRepository holdRepo;
    private final AuditLogService auditLogService;
    private final RbacService rbacService;

    public YardService(
            YardBlockRepository blockRepo,
            YardSlotRepository slotRepo,
            DepotMasterRepository depotRepo,
            DepotGateInRepository gateInRepo,
            YardShiftLogRepository shiftRepo,
            ContainerAllocationRepository allocationRepo,
            DepotEstimationRepository estimationRepo,
            ContainerHoldRepository holdRepo,
            AuditLogService auditLogService,
            RbacService rbacService
    ) {
        this.blockRepo = blockRepo;
        this.slotRepo = slotRepo;
        this.depotRepo = depotRepo;
        this.gateInRepo = gateInRepo;
        this.shiftRepo = shiftRepo;
        this.allocationRepo = allocationRepo;
        this.estimationRepo = estimationRepo;
        this.holdRepo = holdRepo;
        this.auditLogService = auditLogService;
        this.rbacService = rbacService;
    }

    public List<YardBlock> listBlocks(Long depotId) {
        return depotId != null
                ? blockRepo.findByDepotIdOrderByZoneCodeAscBlockCodeAsc(depotId)
                : blockRepo.findAllByOrderByDepotCodeAscZoneCodeAscBlockCodeAsc();
    }

    @Transactional
    public YardBlock saveBlock(YardBlock req, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        DepotMaster depot = depotRepo.findById(req.getDepotId())
                .orElseThrow(() -> new EntityNotFoundException("Depot not found: " + req.getDepotId()));

        String zone = req.getZoneCode().trim().toUpperCase();
        String blockCode = req.getBlockCode().trim().toUpperCase();

        YardBlock block = req.getBlockId() != null
                ? blockRepo.findById(req.getBlockId()).orElse(new YardBlock())
                : blockRepo.findByDepotIdAndZoneCodeIgnoreCaseAndBlockCodeIgnoreCase(depot.getDepotId(), zone, blockCode)
                .orElse(new YardBlock());

        block.setDepotId(depot.getDepotId());
        block.setDepotCode(depot.getDepotCode());
        block.setZoneCode(zone);
        block.setBlockCode(blockCode);
        block.setMaxBays(req.getMaxBays() != null ? Math.max(1, req.getMaxBays()) : 4);
        block.setMaxRows(req.getMaxRows() != null ? Math.max(1, req.getMaxRows()) : 3);
        block.setMaxTiers(req.getMaxTiers() != null ? Math.max(1, req.getMaxTiers()) : 2);
        block.setAllowedLine(req.getAllowedLine());
        block.setAllowedSize(req.getAllowedSize());
        block.setReeferEnabled(req.isReeferEnabled());
        block.setActive(req.isActive());
        YardBlock saved = blockRepo.save(block);

        // Auto-generate missing slots for the configured block
        for (int b = 1; b <= saved.getMaxBays(); b++) {
            for (int r = 1; r <= saved.getMaxRows(); r++) {
                for (int t = 1; t <= saved.getMaxTiers(); t++) {
                    String bay = String.format("%02d", b);
                    String row = String.format("%02d", r);
                    String tier = String.format("%02d", t);
                    String fullCode = depot.getDepotCode() + "-" + zone + "-" + blockCode + "-" + bay + "-" + row + "-" + tier;
                    if (slotRepo.findFirstBySlotCodeIgnoreCaseOrderBySlotIdAsc(fullCode).isEmpty()) {
                        YardSlot s = new YardSlot();
                        s.setBlockId(saved.getBlockId());
                        s.setDepotId(depot.getDepotId());
                        s.setDepotCode(depot.getDepotCode());
                        s.setZoneCode(zone);
                        s.setBlockCode(blockCode);
                        s.setBayNo(bay);
                        s.setRowNo(row);
                        s.setTierNo(tier);
                        s.setSlotCode(fullCode);
                        s.setShortCode(zone + "-" + bay + "-" + r);
                        s.setReeferPlug(saved.isReeferEnabled());
                        s.setPreferredLine(saved.getAllowedLine());
                        s.setAllowedSize(saved.getAllowedSize() != null ? saved.getAllowedSize() : "ANY");
                        s.setActive(true);
                        slotRepo.save(s);
                    }
                }
            }
        }
        auditLogService.log(auth, "YARD_MANAGEMENT", "SAVE_BLOCK", "YardBlock", depot.getDepotCode() + "-" + zone + "-" + blockCode,
                "Saved yard block configuration and generated slots");
        return saved;
    }

    public List<YardSlot> listSlots(Long depotId) {
        return depotId != null ? slotRepo.findByDepotIdOrderBySlotCodeAsc(depotId) : slotRepo.findAllByOrderBySlotCodeAsc();
    }

    public Map<String, Object> getInteractiveYardMap(Long depotId, String search) {
        DepotMaster targetDepot = depotId != null
                ? depotRepo.findById(depotId).orElse(null)
                : depotRepo.findByIsActiveTrueOrderByDepotNameAsc().stream().findFirst().orElse(null);

        Long resolvedDepotId = targetDepot != null ? targetDepot.getDepotId() : 1L;
        List<YardSlot> slots = slotRepo.findByDepotIdOrderBySlotCodeAsc(resolvedDepotId);
        List<DepotGateIn> inYard = gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT").stream()
                .filter(g -> resolvedDepotId.equals(g.getDgiDpId()))
                .toList();

        Map<Long, DepotGateIn> byId = new LinkedHashMap<>();
        for (DepotGateIn g : inYard) byId.put(g.getDgiId(), g);

        Map<Long, String> estStatusByGateIn = new LinkedHashMap<>();
        for (DepotEstimation e : estimationRepo.findAllByOrderByEstIdDesc()) {
            if (e.getGateInId() != null) {
                estStatusByGateIn.putIfAbsent(e.getGateInId(), e.getWorkflowStatus());
            }
        }

        String q = search != null ? search.trim().toUpperCase() : "";
        List<Map<String, Object>> slotViews = new ArrayList<>();
        Map<String, Map<String, Object>> blockStats = new LinkedHashMap<>();

        int emptyCount = 0;
        int occupiedCount = 0;
        double occupiedTeu = 0.0;

        for (YardSlot s : slots) {
            DepotGateIn container = s.getOccupiedGateInId() != null ? byId.get(s.getOccupiedGateInId()) : null;
            String visualColor = "GREY";
            String visualLabel = "Empty Slot";
            boolean reserved = false;

            if (container != null) {
                occupiedCount++;
                occupiedTeu += ReportDashboardService.calculateTeu(container.getDgiConSizeCode());
                long activeHolds = holdRepo.countByGateInIdAndStatus(container.getDgiId(), "ACTIVE");
                String estStatus = estStatusByGateIn.get(container.getDgiId());
                reserved = allocationRepo.findFirstByGateInIdAndStatus(container.getDgiId(), "RESERVED").isPresent();

                if (container.isDgiDoNotLift() || "DO_NOT_LIFT".equalsIgnoreCase(container.getDgiStatus()) || activeHolds > 0) {
                    visualColor = "RED";
                    visualLabel = "Do Not Lift / Hold";
                } else if ("SUBMITTED".equalsIgnoreCase(estStatus) || "REVISION_REQUIRED".equalsIgnoreCase(estStatus) || "QC_PENDING".equalsIgnoreCase(container.getDgiStatus())) {
                    visualColor = "PURPLE";
                    visualLabel = "Pending Approval";
                } else if (List.of("UNDER_ESTIMATION", "UNDER_REPAIR", "PENDING_WASHING", "QC_FAILED").contains(container.getDgiStatus())) {
                    visualColor = "ORANGE";
                    visualLabel = "Under Repair";
                } else if ("UNDER_SURVEY".equalsIgnoreCase(container.getDgiStatus()) || "PENDING_SURVEY".equalsIgnoreCase(container.getSurveyStatus())) {
                    visualColor = "YELLOW";
                    visualLabel = "Pending Survey";
                } else if (reserved) {
                    visualColor = "BLUE";
                    visualLabel = "Reserved";
                } else {
                    visualColor = "GREEN";
                    visualLabel = "Available / Sound";
                }
            } else {
                emptyCount++;
            }

            boolean highlighted = !q.isBlank() && (
                    s.getSlotCode().toUpperCase().contains(q)
                            || (container != null && container.getDgiConNumber().toUpperCase().contains(q))
            );

            Map<String, Object> slotItem = new LinkedHashMap<>();
            slotItem.put("slotId", s.getSlotId());
            slotItem.put("slotCode", s.getSlotCode());
            slotItem.put("shortCode", s.getShortCode());
            slotItem.put("zoneCode", s.getZoneCode());
            slotItem.put("blockCode", s.getBlockCode());
            slotItem.put("bayNo", s.getBayNo());
            slotItem.put("rowNo", s.getRowNo());
            slotItem.put("tierNo", s.getTierNo());
            slotItem.put("reeferPlug", s.isReeferPlug());
            slotItem.put("preferredLine", s.getPreferredLine());
            slotItem.put("allowedSize", s.getAllowedSize());
            slotItem.put("occupied", container != null);
            slotItem.put("visualColor", visualColor);
            slotItem.put("visualLabel", visualLabel);
            slotItem.put("reserved", reserved);
            slotItem.put("highlighted", highlighted);
            if (container != null) {
                slotItem.put("gateInId", container.getDgiId());
                slotItem.put("containerNumber", container.getDgiConNumber());
                slotItem.put("sizeType", container.getDgiConSizeCode());
                slotItem.put("lineName", container.getDgiLineName());
                slotItem.put("grade", container.getDgiGrade());
                slotItem.put("status", container.getDgiStatus());
                slotItem.put("teu", ReportDashboardService.calculateTeu(container.getDgiConSizeCode()));
            }
            slotViews.add(slotItem);

            String bKey = s.getZoneCode() + "-" + s.getBlockCode();
            Map<String, Object> bs = blockStats.computeIfAbsent(bKey, k -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("blockKey", k);
                m.put("totalSlots", 0);
                m.put("occupiedSlots", 0);
                m.put("emptySlots", 0);
                m.put("occupiedTeu", 0.0);
                return m;
            });
            bs.put("totalSlots", ((Integer) bs.get("totalSlots")) + 1);
            if (container != null) {
                bs.put("occupiedSlots", ((Integer) bs.get("occupiedSlots")) + 1);
                double prevTeu = (Double) bs.get("occupiedTeu");
                bs.put("occupiedTeu", Math.round((prevTeu + ReportDashboardService.calculateTeu(container.getDgiConSizeCode())) * 100.0) / 100.0);
            } else {
                bs.put("emptySlots", ((Integer) bs.get("emptySlots")) + 1);
            }
        }

        long depotTeuCap = targetDepot != null && targetDepot.getCapacity() != null ? targetDepot.getCapacity() : 250;
        double roundedOccTeu = Math.round(occupiedTeu * 100.0) / 100.0;
        double physicalYardTeu = Math.round(inYard.stream().mapToDouble(g -> ReportDashboardService.calculateTeu(g.getDgiConSizeCode())).sum() * 100.0) / 100.0;

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("depotId", resolvedDepotId);
        out.put("depotCode", targetDepot != null ? targetDepot.getDepotCode() : "NPLH");
        out.put("depotName", targetDepot != null ? targetDepot.getDepotName() : "North Port Logistics Hub");
        out.put("totalSlots", slots.size());
        out.put("occupiedSlots", occupiedCount);
        out.put("emptySlots", emptyCount);
        out.put("physicalContainerCount", inYard.size());
        out.put("occupiedTeu", physicalYardTeu);
        out.put("slottedTeu", roundedOccTeu);
        out.put("totalTeuCapacity", depotTeuCap);
        out.put("availableTeu", Math.max(0.0, Math.round((depotTeuCap - physicalYardTeu) * 100.0) / 100.0));
        out.put("blockSummary", new ArrayList<>(blockStats.values()));
        out.put("slots", slotViews);
        return out;
    }

    public YardSlot suggestBestSlot(Long gateInId) {
        DepotGateIn g = gateInRepo.findById(gateInId)
                .orElseThrow(() -> new EntityNotFoundException("Container record not found: " + gateInId));
        return findBestEmptySlot(g.getDgiDpId(), g.getDgiLineName(), g.getContainerSize(), g.getDgiConSizeCode());
    }

    public YardSlot findBestEmptySlot(Long depotId, String lineName, String containerSize, String isoCode) {
        Long dId = depotId != null ? depotId : 1L;
        boolean isReefer = isoCode != null && isoCode.toUpperCase().contains("RF");
        String normSize = normalizeContainerSize(containerSize, isoCode);

        return slotRepo.findByDepotIdOrderBySlotCodeAsc(dId).stream()
                .filter(s -> s.isActive() && s.getOccupiedGateInId() == null)
                .filter(s -> !isReefer || s.isReeferPlug())
                .filter(s -> "ANY".equalsIgnoreCase(s.getAllowedSize()) || normSize.equalsIgnoreCase(s.getAllowedSize()))
                .min(Comparator
                        .comparingInt((YardSlot s) -> (lineName != null && lineName.equalsIgnoreCase(s.getPreferredLine())) ? 0 : 1)
                        .thenComparing(YardSlot::getTierNo)
                        .thenComparing(YardSlot::getBayNo)
                        .thenComparing(YardSlot::getRowNo))
                .orElse(null);
    }

    @Transactional
    public YardSlot allocateOrShiftSlot(Long gateInId, String slotCodeOrShort, String reason, Authentication auth) {
        if (slotCodeOrShort == null || slotCodeOrShort.isBlank()) {
            throw new IllegalArgumentException("Target yard slot is required");
        }
        DepotGateIn g = gateInRepo.findByIdForUpdate(gateInId)
                .orElseThrow(() -> new EntityNotFoundException("Container record not found: " + gateInId));
        if ("GATE_OUT".equalsIgnoreCase(g.getDgiStatus())) {
            throw new IllegalStateException("Cannot allocate/shift slot for a gated-out container");
        }
        rbacService.assertDepotAccess(auth, g.getDgiDpId(), g.getDgiDepotName());

        String cleaned = slotCodeOrShort.trim().toUpperCase();
        Long dpId = g.getDgiDpId() != null ? g.getDgiDpId() : 1L;
        YardSlot target = slotRepo.findFirstBySlotCodeIgnoreCaseOrderBySlotIdAsc(cleaned)
                .or(() -> slotRepo.findFirstByDepotIdAndShortCodeIgnoreCaseAndOccupiedGateInIdIsNullOrderBySlotIdAsc(dpId, cleaned))
                .or(() -> slotRepo.findFirstByDepotIdAndShortCodeIgnoreCaseOrderBySlotIdAsc(dpId, cleaned))
                .orElse(null);

        if (target == null) {
            throw new EntityNotFoundException("Yard slot not found in depot master: " + slotCodeOrShort);
        }
        target = slotRepo.findByIdForUpdate(target.getSlotId()).orElse(target);

        if (!target.isActive()) {
            throw new IllegalStateException("Target yard slot " + target.getSlotCode() + " is inactive");
        }
        if (g.getDgiDpId() != null && !g.getDgiDpId().equals(target.getDepotId())) {
            throw new IllegalStateException("Slot " + target.getSlotCode() + " belongs to a different depot than container " + g.getDgiConNumber());
        }
        if (target.getOccupiedGateInId() != null && !target.getOccupiedGateInId().equals(g.getDgiId())) {
            throw new IllegalStateException("Yard slot " + target.getSlotCode() + " is already occupied by " + target.getOccupiedContainerNo());
        }

        boolean isReefer = g.getDgiConSizeCode() != null && g.getDgiConSizeCode().toUpperCase().contains("RF");
        if (isReefer && !target.isReeferPlug()) {
            throw new IllegalStateException("Reefer container " + g.getDgiConNumber() + " requires a reefer-enabled slot");
        }
        String normSize = normalizeContainerSize(g.getContainerSize(), g.getDgiConSizeCode());
        if (!"ANY".equalsIgnoreCase(target.getAllowedSize()) && !normSize.equalsIgnoreCase(target.getAllowedSize())) {
            throw new IllegalStateException("Slot " + target.getSlotCode() + " restricts size to " + target.getAllowedSize() + " (container is " + normSize + ")");
        }

        String previousSlot = g.getDgiYardSlot();
        vacateSlotForGateIn(g.getDgiId());

        target.setOccupiedGateInId(g.getDgiId());
        target.setOccupiedContainerNo(g.getDgiConNumber());
        slotRepo.save(target);

        g.setDgiYardSlot(target.getSlotCode());
        gateInRepo.save(g);

        YardShiftLog log = new YardShiftLog();
        log.setGateInId(g.getDgiId());
        log.setContainerNumber(g.getDgiConNumber());
        log.setDepotId(g.getDgiDpId());
        log.setFromSlot(previousSlot != null ? previousSlot : "UNASSIGNED");
        log.setToSlot(target.getSlotCode());
        log.setPreviousSlot(previousSlot);
        log.setNewSlot(target.getSlotCode());
        log.setReason(reason != null && !reason.isBlank() ? reason : "Yard operational allocation");
        log.setShiftedBy(auth != null ? auth.getName() : "Yard Supervisor");
        shiftRepo.save(log);

        auditLogService.logDetailed(auth, g.getDgiDepotName(), "YARD_MANAGEMENT", "SLOT_ALLOCATE_SHIFT", "DepotGateIn",
                g.getDgiConNumber(), previousSlot, target.getSlotCode(), reason, null, "SUCCESS",
                "Moved " + g.getDgiConNumber() + " from " + (previousSlot != null ? previousSlot : "UNASSIGNED") + " to " + target.getSlotCode());
        return target;
    }

    @Transactional
    public void vacateSlotForGateIn(Long gateInId) {
        slotRepo.findFirstByOccupiedGateInId(gateInId).ifPresent(existing -> {
            existing.setOccupiedGateInId(null);
            existing.setOccupiedContainerNo(null);
            slotRepo.save(existing);
        });
    }

    public static String normalizeContainerSize(String storedSize, String isoCode) {
        if (storedSize != null && !storedSize.isBlank()) return storedSize.trim().toUpperCase();
        String s = isoCode != null ? isoCode.trim().toUpperCase() : "20";
        if (s.startsWith("45")) return "45FT";
        if (s.startsWith("40")) return "40FT";
        return "20FT";
    }
}
