package com.wgl.depot.service;

import com.wgl.depot.dto.V103DepotDtos.*;
import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BookingAllocationService {

    private static final List<String> READY_STATUSES = List.of("IN_YARD", "REPAIRED", "READY_FOR_DELIVERY");
    private static final List<String> TERMINAL_BOOKING_STATUSES = List.of("COMPLETED", "CANCELLED", "EXPIRED");

    private final DepotBookingRepository bookingRepo;
    private final BookingAmendmentRepository amendmentRepo;
    private final ContainerAllocationRepository allocationRepo;
    private final DepotGateInRepository gateInRepo;
    private final DepotGateOutRepository gateOutRepo;
    private final DepotEstimationRepository estRepo;
    private final ContainerSurveyRepository surveyRepo;
    private final ContainerHoldRepository holdRepo;
    private final ContainerVisitRepository visitRepo;
    private final DepotMasterRepository depotRepo;
    private final DepotNotificationRepository notifRepo;
    private final RbacService rbacService;
    private final AuditLogService auditLogService;

    public BookingAllocationService(
            DepotBookingRepository bookingRepo,
            BookingAmendmentRepository amendmentRepo,
            ContainerAllocationRepository allocationRepo,
            DepotGateInRepository gateInRepo,
            DepotGateOutRepository gateOutRepo,
            DepotEstimationRepository estRepo,
            ContainerSurveyRepository surveyRepo,
            ContainerHoldRepository holdRepo,
            ContainerVisitRepository visitRepo,
            DepotMasterRepository depotRepo,
            DepotNotificationRepository notifRepo,
            RbacService rbacService,
            AuditLogService auditLogService
    ) {
        this.bookingRepo = bookingRepo;
        this.amendmentRepo = amendmentRepo;
        this.allocationRepo = allocationRepo;
        this.gateInRepo = gateInRepo;
        this.gateOutRepo = gateOutRepo;
        this.estRepo = estRepo;
        this.surveyRepo = surveyRepo;
        this.holdRepo = holdRepo;
        this.visitRepo = visitRepo;
        this.depotRepo = depotRepo;
        this.notifRepo = notifRepo;
        this.rbacService = rbacService;
        this.auditLogService = auditLogService;
    }

    public List<Map<String, Object>> listBookingsWithBalance() {
        refreshExpiredState();
        List<DepotBooking> list = bookingRepo.findAllByOrderByBookingIdDesc();
        List<ContainerAllocation> allAlloc = allocationRepo.findAllByOrderByAllocationIdDesc();

        Map<Long, List<ContainerAllocation>> byBooking = new LinkedHashMap<>();
        for (ContainerAllocation a : allAlloc) {
            if ("RESERVED".equalsIgnoreCase(a.getStatus())) {
                byBooking.computeIfAbsent(a.getBookingId(), k -> new ArrayList<>()).add(a);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (DepotBooking b : list) {
            int booked = b.getBookedQty() != null ? b.getBookedQty() : 0;
            int released = b.getReleasedQty() != null ? b.getReleasedQty() : 0;
            int reserved = byBooking.getOrDefault(b.getBookingId(), List.of()).size();
            int available = Math.max(0, booked - released - reserved);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("bookingId", b.getBookingId());
            row.put("bookingNumber", b.getBookingNumber());
            row.put("containerLine", b.getContainerLine());
            row.put("customerName", b.getCustomerName());
            row.put("sizeTypeCode", b.getSizeTypeCode());
            row.put("containerSize", b.getContainerSize() != null ? b.getContainerSize() : ContainerLifecycleService.parseSize(b.getSizeTypeCode()));
            row.put("containerType", b.getContainerType() != null ? b.getContainerType() : ContainerLifecycleService.parseType(b.getSizeTypeCode()));
            row.put("requiredGrade", b.getRequiredGrade() != null ? b.getRequiredGrade() : "ANY");
            row.put("bookedQty", booked);
            row.put("releasedQty", released);
            row.put("reservedQty", reserved);
            row.put("availableQty", available);
            row.put("bookingDate", b.getBookingDate() != null ? b.getBookingDate().toString() : "");
            row.put("validTill", b.getValidTill() != null ? b.getValidTill().toString() : "");
            row.put("depotId", b.getDepotId());
            row.put("depotName", b.getDepotName());
            row.put("doReference", b.getDoReference());
            row.put("stuffingPoint", b.getStuffingPoint());
            row.put("portOfDischarge", b.getPortOfDischarge());
            row.put("outFor", b.getOutFor());
            row.put("specialInstructions", b.getSpecialInstructions());
            row.put("remarks", b.getRemarks());
            row.put("status", computeBookingStatus(b, reserved));
            row.put("amendedReason", b.getAmendedReason());
            row.put("createdBy", b.getCreatedBy());
            row.put("activeReservations", byBooking.getOrDefault(b.getBookingId(), List.of()));
            result.add(row);
        }
        return result;
    }

    @Transactional
    public void refreshExpiredState() {
        LocalDateTime now = LocalDateTime.now();
        for (ContainerAllocation expired : allocationRepo.findByStatusAndExpiresAtBefore("RESERVED", now)) {
            expired.setStatus("EXPIRED");
            expired.setCancelReason("Automatic reservation expiry");
            allocationRepo.save(expired);
            bookingRepo.findById(expired.getBookingId()).ifPresent(b -> {
                syncBookingCountersAndStatus(b);
            });
            visitRepo.findByGateInId(expired.getGateInId()).ifPresent(v -> {
                v.setAllocationStatus("UNALLOCATED");
                visitRepo.save(v);
            });
        }

        LocalDate today = LocalDate.now();
        for (DepotBooking b : bookingRepo.findAllByOrderByBookingIdDesc()) {
            if (!TERMINAL_BOOKING_STATUSES.contains(b.getStatus()) && !"DRAFT".equalsIgnoreCase(b.getStatus())
                    && b.getValidTill() != null && b.getValidTill().isBefore(today)) {
                b.setStatus("EXPIRED");
                bookingRepo.save(b);
            }
        }
    }

    @Transactional
    public DepotBooking saveOrCreateBooking(BookingRequest req, Authentication auth) {
        if (req.bookingNumber() == null || req.bookingNumber().isBlank()) throw new IllegalArgumentException("Booking number is required");
        if (req.containerLine() == null || req.containerLine().isBlank()) throw new IllegalArgumentException("Shipping line is required");
        if (req.customerName() == null || req.customerName().isBlank()) throw new IllegalArgumentException("Customer name is required");
        if (req.sizeTypeCode() == null || req.sizeTypeCode().isBlank()) throw new IllegalArgumentException("Container size & type is required");
        if (req.bookedQty() == null || req.bookedQty() < 1) throw new IllegalArgumentException("Booked quantity must be at least 1");

        String bNo = req.bookingNumber().trim().toUpperCase();
        DepotBooking b = req.bookingId() != null
                ? bookingRepo.findByIdForUpdate(req.bookingId()).orElse(new DepotBooking())
                : bookingRepo.findByBookingNumberIgnoreCase(bNo).orElse(new DepotBooking());

        boolean isNew = b.getBookingId() == null;
        if (!isNew && b.getReleasedQty() > 0 && !b.getSizeTypeCode().equalsIgnoreCase(req.sizeTypeCode().trim())) {
            throw new IllegalStateException("Use Booking Amendment workflow with mandatory reason to modify locked fields after release/allocation");
        }

        String depotName = req.depotName();
        Long depotId = req.depotId();
        if (depotId != null && (depotName == null || depotName.isBlank())) {
            depotName = depotRepo.findById(depotId).map(DepotMaster::getDepotName).orElse(null);
        } else if (depotId == null && depotName != null && !depotName.isBlank()) {
            final String dn = depotName.trim();
            depotId = depotRepo.findByDepotNameIgnoreCase(dn).map(DepotMaster::getDepotId).orElse(null);
        } else if (depotId == null) {
            DepotMaster first = depotRepo.findByIsActiveTrueOrderByDepotNameAsc().stream().findFirst().orElse(null);
            if (first != null) {
                depotId = first.getDepotId();
                depotName = first.getDepotName();
            }
        }

        b.setBookingNumber(bNo);
        b.setContainerLine(req.containerLine().trim());
        b.setCustomerName(req.customerName().trim());
        b.setSizeTypeCode(req.sizeTypeCode().trim().toUpperCase());
        b.setContainerSize(ContainerLifecycleService.parseSize(req.sizeTypeCode()));
        b.setContainerType(ContainerLifecycleService.parseType(req.sizeTypeCode()));
        b.setRequiredGrade(req.requiredGrade() != null && !req.requiredGrade().isBlank() ? req.requiredGrade().trim().toUpperCase() : "ANY");
        b.setBookedQty(req.bookedQty());
        b.setBookingDate(req.bookingDate() != null && !req.bookingDate().isBlank() ? LocalDate.parse(req.bookingDate().substring(0, 10)) : LocalDate.now());
        b.setValidTill(req.validTill() != null && !req.validTill().isBlank() ? LocalDate.parse(req.validTill().substring(0, 10)) : LocalDate.now().plusDays(14));
        b.setDepotId(depotId);
        b.setDepotName(depotName);
        b.setDoReference(req.doReference());
        b.setStuffingPoint(req.stuffingPoint());
        b.setPortOfDischarge(req.portOfDischarge());
        b.setOutFor(req.outFor() != null && !req.outFor().isBlank() ? req.outFor() : "Export");
        b.setSpecialInstructions(req.specialInstructions());
        b.setRemarks(req.remarks());

        String actor = auth != null ? auth.getName() : "System";
        if (isNew) b.setCreatedBy(actor);
        b.setUpdatedBy(actor);
        b.setUpdatedAt(LocalDateTime.now());
        if ("DRAFT".equalsIgnoreCase(req.status())) {
            b.setStatus("DRAFT");
        } else {
            b.setStatus(computeBookingStatus(b, b.getReservedQty() != null ? b.getReservedQty() : 0));
        }
        DepotBooking saved = bookingRepo.save(b);
        auditLogService.log(auth, "BOOKING", isNew ? "CREATE_BOOKING" : "UPDATE_BOOKING", "DepotBooking",
                saved.getBookingNumber(), "Saved booking " + saved.getBookingNumber() + " (" + saved.getSizeTypeCode() + " x" + saved.getBookedQty() + ")");
        return saved;
    }

    @Transactional
    public DepotBooking amendBooking(Long bookingId, BookingRequest req, Authentication auth) {
        rbacService.requireAction(auth, "booking", "EDIT");
        if (req.reason() == null || req.reason().isBlank()) {
            throw new IllegalArgumentException("Amendment reason is mandatory");
        }
        DepotBooking b = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Booking not found: " + bookingId));
        if ("CANCELLED".equalsIgnoreCase(b.getStatus())) {
            throw new IllegalStateException("Cannot amend a cancelled booking");
        }

        int reserved = (int) allocationRepo.countByBookingIdAndStatus(b.getBookingId(), "RESERVED");
        int used = (b.getReleasedQty() != null ? b.getReleasedQty() : 0) + reserved;
        if (req.bookedQty() != null && req.bookedQty() < used) {
            throw new IllegalStateException("Booked quantity (" + req.bookedQty() + ") cannot be less than released+reserved (" + used + ")");
        }

        String prevJson = String.format("{\"line\":\"%s\",\"customer\":\"%s\",\"sizeType\":\"%s\",\"qty\":%d,\"validTill\":\"%s\",\"depot\":\"%s\"}",
                b.getContainerLine(), b.getCustomerName(), b.getSizeTypeCode(), b.getBookedQty(), b.getValidTill(), b.getDepotName());

        if (req.containerLine() != null && !req.containerLine().isBlank()) b.setContainerLine(req.containerLine().trim());
        if (req.customerName() != null && !req.customerName().isBlank()) b.setCustomerName(req.customerName().trim());
        if (req.sizeTypeCode() != null && !req.sizeTypeCode().isBlank()) {
            if (used > 0 && !req.sizeTypeCode().trim().equalsIgnoreCase(b.getSizeTypeCode())) {
                throw new IllegalStateException("Cannot change Size/Type while active allocations or releases exist");
            }
            b.setSizeTypeCode(req.sizeTypeCode().trim().toUpperCase());
            b.setContainerSize(ContainerLifecycleService.parseSize(req.sizeTypeCode()));
            b.setContainerType(ContainerLifecycleService.parseType(req.sizeTypeCode()));
        }
        if (req.requiredGrade() != null && !req.requiredGrade().isBlank()) b.setRequiredGrade(req.requiredGrade().trim().toUpperCase());
        if (req.bookedQty() != null) b.setBookedQty(req.bookedQty());
        if (req.validTill() != null && !req.validTill().isBlank()) b.setValidTill(LocalDate.parse(req.validTill().substring(0, 10)));
        if (req.portOfDischarge() != null) b.setPortOfDischarge(req.portOfDischarge());
        if (req.stuffingPoint() != null) b.setStuffingPoint(req.stuffingPoint());
        if (req.specialInstructions() != null) b.setSpecialInstructions(req.specialInstructions());
        b.setAmendedReason(req.reason().trim());
        b.setUpdatedBy(auth != null ? auth.getName() : "System");
        b.setUpdatedAt(LocalDateTime.now());
        b.setStatus(computeBookingStatus(b, reserved));
        DepotBooking saved = bookingRepo.save(b);

        String newJson = String.format("{\"line\":\"%s\",\"customer\":\"%s\",\"sizeType\":\"%s\",\"qty\":%d,\"validTill\":\"%s\",\"depot\":\"%s\"}",
                saved.getContainerLine(), saved.getCustomerName(), saved.getSizeTypeCode(), saved.getBookedQty(), saved.getValidTill(), saved.getDepotName());

        BookingAmendment am = new BookingAmendment();
        am.setBookingId(saved.getBookingId());
        am.setBookingNumber(saved.getBookingNumber());
        am.setPreviousSnapshot(prevJson);
        am.setNewSnapshot(newJson);
        am.setReason(req.reason().trim());
        am.setAmendedBy(saved.getUpdatedBy());
        amendmentRepo.save(am);

        auditLogService.logDetailed(auth, saved.getDepotName(), "BOOKING", "AMEND_BOOKING", "DepotBooking",
                saved.getBookingNumber(), prevJson, newJson, req.reason().trim(), null, "SUCCESS",
                "Amended booking " + saved.getBookingNumber());
        return saved;
    }

    @Transactional
    public DepotBooking cancelBooking(Long bookingId, String reason, Authentication auth) {
        rbacService.requireAction(auth, "booking", "CANCEL");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Cancellation reason is mandatory");
        DepotBooking b = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Booking not found: " + bookingId));
        if ("CANCELLED".equalsIgnoreCase(b.getStatus())) throw new IllegalStateException("Booking is already cancelled");
        if (b.getReleasedQty() > 0 && !rbacService.hasAction(auth, "booking", "OVERRIDE")) {
            throw new IllegalStateException("Booking has already released containers; Admin override required to cancel remaining balance");
        }

        for (ContainerAllocation a : allocationRepo.findByBookingIdOrderByAllocationIdDesc(b.getBookingId())) {
            if ("RESERVED".equalsIgnoreCase(a.getStatus())) {
                a.setStatus("CANCELLED");
                a.setCancelReason("Booking cancelled: " + reason.trim());
                allocationRepo.save(a);
                visitRepo.findByGateInId(a.getGateInId()).ifPresent(v -> {
                    v.setAllocationStatus("UNALLOCATED");
                    visitRepo.save(v);
                });
            }
        }
        b.setReservedQty(0);
        b.setStatus("CANCELLED");
        b.setAmendedReason("Cancelled: " + reason.trim());
        b.setUpdatedBy(auth != null ? auth.getName() : "System");
        b.setUpdatedAt(LocalDateTime.now());
        DepotBooking saved = bookingRepo.save(b);

        auditLogService.logDetailed(auth, saved.getDepotName(), "BOOKING", "CANCEL_BOOKING", "DepotBooking",
                saved.getBookingNumber(), "OPEN", "CANCELLED", reason.trim(), null, "SUCCESS",
                "Cancelled booking " + saved.getBookingNumber());
        return saved;
    }

    public List<BookingAmendment> getAmendments(Long bookingId) {
        return amendmentRepo.findByBookingIdOrderByAmendmentIdDesc(bookingId);
    }

    /**
     * Section 1 Strict 11-point Eligibility Engine for a Booking.
     */
    public Map<String, Object> findEligibleContainersForBooking(Long bookingId, String bookingNumber, Authentication auth) {
        refreshExpiredState();
        DepotBooking booking = null;
        if (bookingId != null) {
            booking = bookingRepo.findById(bookingId).orElse(null);
        } else if (bookingNumber != null && !bookingNumber.isBlank()) {
            booking = bookingRepo.findByBookingNumberIgnoreCase(bookingNumber.trim()).orElse(null);
        }
        if (booking == null) {
            throw new EntityNotFoundException("Booking not found");
        }

        final DepotBooking targetBooking = booking;
        Set<Long> allowedDepots = rbacService.getAllowedDepotIds(auth);
        String expectedSizeType = targetBooking.getSizeTypeCode() != null ? targetBooking.getSizeTypeCode().trim().toUpperCase() : "";
        String expectedSize = targetBooking.getContainerSize() != null ? targetBooking.getContainerSize() : ContainerLifecycleService.parseSize(expectedSizeType);
        String expectedType = targetBooking.getContainerType() != null ? targetBooking.getContainerType() : ContainerLifecycleService.parseType(expectedSizeType);

        List<DepotGateIn> candidates = gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT");
        List<Map<String, Object>> eligible = new ArrayList<>();

        for (DepotGateIn g : candidates) {
            if (!allowedDepots.isEmpty() && g.getDgiDpId() != null && !allowedDepots.contains(g.getDgiDpId())) continue;
            if (!isEligibleForBooking(g, targetBooking, expectedSizeType, expectedSize, expectedType)) continue;

            Optional<ContainerAllocation> activeAlloc = allocationRepo.findFirstByGateInIdAndStatus(g.getDgiId(), "RESERVED");
            boolean reservedForThisBooking = activeAlloc.isPresent() && activeAlloc.get().getBookingId().equals(targetBooking.getBookingId());

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("DGI_ID", g.getDgiId());
            item.put("DGI_CON_NUMBER", g.getDgiConNumber());
            item.put("DGI_CON_SIZE_CODE", g.getDgiConSizeCode());
            item.put("DGI_LINE_NAME", g.getDgiLineName());
            item.put("DGI_DEPOT_NAME", g.getDgiDepotName());
            item.put("DGI_DP_ID", g.getDgiDpId());
            item.put("DGI_GRADE", g.getDgiGrade());
            item.put("DGI_STATUS", g.getDgiStatus());
            item.put("DGI_YARD_SLOT", g.getDgiYardSlot());
            item.put("DGI_SEAL_NO", g.getDgiSealNo());
            item.put("DGI_VEHICLE_NO", g.getDgiVehicleNo());
            item.put("DGI_DRIVER_NAME", g.getDgiDriverName());
            item.put("DGI_TRANSPORTER", g.getDgiTransporter());
            item.put("DGI_DATE", g.getDgiDate() != null ? g.getDgiDate().toString() : "");
            item.put("reservedForThisBooking", reservedForThisBooking);
            item.put("allocationNo", reservedForThisBooking ? activeAlloc.get().getAllocationNo() : null);
            eligible.add(item);
        }

        int reserved = (int) allocationRepo.countByBookingIdAndStatus(targetBooking.getBookingId(), "RESERVED");
        int remaining = Math.max(0, (targetBooking.getBookedQty() != null ? targetBooking.getBookedQty() : 0)
                - (targetBooking.getReleasedQty() != null ? targetBooking.getReleasedQty() : 0) - reserved);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("bookingId", targetBooking.getBookingId());
        out.put("bookingNumber", targetBooking.getBookingNumber());
        out.put("sizeTypeCode", expectedSizeType);
        out.put("containerLine", targetBooking.getContainerLine());
        out.put("depotName", targetBooking.getDepotName());
        out.put("remainingAvailableQty", remaining);
        out.put("eligibleContainers", eligible);
        if (eligible.isEmpty()) {
            out.put("emptyMessage", "No eligible " + expectedSizeType + " containers are available for the selected booking and shipping line.");
        }
        return out;
    }

    public boolean isEligibleForBooking(DepotGateIn g, DepotBooking b, String expectedSizeType, String expectedSize, String expectedType) {
        // 1. Physically available in yard
        if (g.getDgiStatus() == null || !READY_STATUSES.contains(g.getDgiStatus().toUpperCase())) return false;
        // 2. Size & type exact match
        String gIso = g.getDgiConSizeCode() != null ? g.getDgiConSizeCode().trim().toUpperCase() : "";
        String gSize = g.getContainerSize() != null ? g.getContainerSize() : ContainerLifecycleService.parseSize(gIso);
        String gType = g.getContainerType() != null ? g.getContainerType() : ContainerLifecycleService.parseType(gIso);
        if (!gIso.equals(expectedSizeType) && !(gSize.equals(expectedSize) && gType.equals(expectedType))) return false;
        // 3. Shipping line match
        if (b.getContainerLine() != null && !b.getContainerLine().isBlank() && !b.getContainerLine().equalsIgnoreCase(g.getDgiLineName())) return false;
        // 4. Depot location match
        if (b.getDepotId() != null && g.getDgiDpId() != null && !b.getDepotId().equals(g.getDgiDpId())) return false;
        if (b.getDepotName() != null && !b.getDepotName().isBlank() && g.getDgiDepotName() != null && !b.getDepotName().equalsIgnoreCase(g.getDgiDepotName())) return false;
        // 5. Required grade satisfaction
        if (!satisfiesGrade(g.getDgiGrade(), b.getRequiredGrade())) return false;
        // 6. Mandatory inspection completed & not failed
        if ("UNDER_SURVEY".equalsIgnoreCase(g.getDgiStatus()) || "PENDING_SURVEY".equalsIgnoreCase(g.getSurveyStatus())) return false;
        if (surveyRepo.findFirstByGateInIdOrderBySurveyIdDesc(g.getDgiId()).map(s -> "PENDING".equalsIgnoreCase(s.getStatus())).orElse(false)) return false;
        // 7. Sound or repaired & QC approved
        if (List.of("UNDER_ESTIMATION", "UNDER_REPAIR", "PENDING_WASHING", "QC_PENDING", "QC_FAILED").contains(g.getDgiStatus().toUpperCase())) return false;
        // 8. No active holds
        if (g.isDgiDoNotLift() || "DO_NOT_LIFT".equalsIgnoreCase(g.getDgiStatus()) || holdRepo.countByGateInIdAndStatus(g.getDgiId(), "ACTIVE") > 0) return false;
        // 9. No pending repair / estimation
        Optional<DepotEstimation> est = estRepo.findFirstByGateInIdOrderByEstIdDesc(g.getDgiId());
        if (est.isPresent() && List.of("DRAFT", "SUBMITTED", "REVISION_REQUIRED", "WORK_ORDER_CREATED", "UNDER_REPAIR", "QC_PENDING", "QC_FAILED", "PARTIALLY_APPROVED").contains(est.get().getWorkflowStatus())) {
            return false;
        }
        // 10. No conflicting active allocation for a DIFFERENT booking
        Optional<ContainerAllocation> activeAlloc = allocationRepo.findFirstByGateInIdAndStatus(g.getDgiId(), "RESERVED");
        if (activeAlloc.isPresent() && !activeAlloc.get().getBookingId().equals(b.getBookingId())) return false;
        // 11. No completed Gate-Out for current visit
        if (gateOutRepo.findFirstByGateInIdOrderByDgoIdDesc(g.getDgiId()).isPresent()) return false;

        return true;
    }

    public static boolean satisfiesGrade(String containerGrade, String requiredGrade) {
        if (requiredGrade == null || requiredGrade.isBlank() || "ANY".equalsIgnoreCase(requiredGrade)) return true;
        int actualRank = gradeRank(containerGrade);
        int reqRank = gradeRank(requiredGrade);
        return actualRank >= reqRank;
    }

    private static int gradeRank(String grade) {
        if (grade == null) return 1;
        return switch (grade.trim().toUpperCase()) {
            case "IICL", "IICL-6" -> 4;
            case "A" -> 3;
            case "B" -> 2;
            case "C/W", "CW" -> 1;
            default -> 0;
        };
    }

    @Transactional
    public ContainerAllocation reserveContainer(ReserveContainerRequest req, Authentication auth) {
        rbacService.requireAction(auth, "booking", "CREATE");
        refreshExpiredState();

        DepotBooking b = req.bookingId() != null
                ? bookingRepo.findByIdForUpdate(req.bookingId()).orElseThrow(() -> new EntityNotFoundException("Booking not found"))
                : bookingRepo.findByBookingNumberForUpdate(req.bookingNumber()).orElseThrow(() -> new EntityNotFoundException("Booking not found"));

        if (TERMINAL_BOOKING_STATUSES.contains(b.getStatus()) || "DRAFT".equalsIgnoreCase(b.getStatus())) {
            throw new IllegalStateException("Booking " + b.getBookingNumber() + " is not open for allocation (status=" + b.getStatus() + ")");
        }
        if (b.getValidTill() != null && b.getValidTill().isBefore(LocalDate.now())) {
            b.setStatus("EXPIRED");
            bookingRepo.save(b);
            throw new IllegalStateException("Booking " + b.getBookingNumber() + " expired on " + b.getValidTill());
        }

        DepotGateIn g = gateInRepo.findByIdForUpdate(req.gateInId())
                .orElseThrow(() -> new EntityNotFoundException("Gate-In container not found"));
        rbacService.assertDepotAccess(auth, g.getDgiDpId(), g.getDgiDepotName());

        Optional<ContainerAllocation> existing = allocationRepo.findFirstByGateInIdAndStatus(g.getDgiId(), "RESERVED");
        if (existing.isPresent()) {
            if (existing.get().getBookingId().equals(b.getBookingId())) {
                return existing.get(); // idempotent re-reserve same booking
            }
            throw new IllegalStateException("Container " + g.getDgiConNumber() + " is already reserved under booking " + existing.get().getBookingNumber());
        }

        int activeReserved = (int) allocationRepo.countByBookingIdAndStatus(b.getBookingId(), "RESERVED");
        int available = (b.getBookedQty() != null ? b.getBookedQty() : 0) - (b.getReleasedQty() != null ? b.getReleasedQty() : 0) - activeReserved;
        if (available < 1) {
            throw new IllegalStateException("Booking " + b.getBookingNumber() + " has zero remaining quantity available for reservation");
        }

        String expST = b.getSizeTypeCode() != null ? b.getSizeTypeCode().trim().toUpperCase() : "";
        if (!isEligibleForBooking(g, b, expST, ContainerLifecycleService.parseSize(expST), ContainerLifecycleService.parseType(expST))) {
            throw new IllegalStateException("Container " + g.getDgiConNumber() + " fails eligibility rules for booking " + b.getBookingNumber());
        }

        String actor = auth != null ? auth.getName() : "Supervisor";
        ContainerAllocation alloc = new ContainerAllocation();
        alloc.setAllocationNo("ALC-" + System.currentTimeMillis());
        alloc.setBookingId(b.getBookingId());
        alloc.setBookingNumber(b.getBookingNumber());
        alloc.setGateInId(g.getDgiId());
        alloc.setContainerNumber(g.getDgiConNumber());
        alloc.setStatus("RESERVED");
        alloc.setAllocatedBy(actor);
        alloc.setExpiresAt(LocalDateTime.now().plusHours(req.expiryHours() != null && req.expiryHours() > 0 ? req.expiryHours() : 24));
        ContainerAllocation saved = allocationRepo.save(alloc);

        visitRepo.findByGateInId(g.getDgiId()).ifPresent(v -> {
            v.setAllocationStatus("RESERVED");
            visitRepo.save(v);
        });
        syncBookingCountersAndStatus(b);

        auditLogService.logDetailed(auth, g.getDgiDepotName(), "BOOKING", "RESERVE_CONTAINER", "ContainerAllocation",
                saved.getAllocationNo(), "UNALLOCATED", "RESERVED (" + b.getBookingNumber() + ")",
                null, saved.getAllocationNo(), "SUCCESS",
                "Reserved " + g.getDgiConNumber() + " for booking " + b.getBookingNumber());

        return saved;
    }

    @Transactional
    public ContainerAllocation cancelReservation(Long allocationId, String reason, Authentication auth) {
        rbacService.requireAction(auth, "booking", "CANCEL");
        ContainerAllocation alloc = allocationRepo.findById(allocationId)
                .orElseThrow(() -> new EntityNotFoundException("Allocation not found"));
        if (!"RESERVED".equalsIgnoreCase(alloc.getStatus())) {
            throw new IllegalStateException("Only RESERVED allocations can be cancelled");
        }
        alloc.setStatus("CANCELLED");
        alloc.setCancelReason(reason != null && !reason.isBlank() ? reason.trim() : "Manual reservation release");
        ContainerAllocation saved = allocationRepo.save(alloc);

        visitRepo.findByGateInId(alloc.getGateInId()).ifPresent(v -> {
            v.setAllocationStatus("UNALLOCATED");
            visitRepo.save(v);
        });
        bookingRepo.findByIdForUpdate(alloc.getBookingId()).ifPresent(this::syncBookingCountersAndStatus);
        auditLogService.log(auth, "BOOKING", "CANCEL_ALLOCATION", "ContainerAllocation", saved.getAllocationNo(),
                "Cancelled reservation for " + saved.getContainerNumber());
        return saved;
    }

    @Transactional
    public void syncBookingCountersAndStatus(DepotBooking b) {
        int activeReserved = (int) allocationRepo.countByBookingIdAndStatus(b.getBookingId(), "RESERVED");
        b.setReservedQty(activeReserved);
        if (!"CANCELLED".equalsIgnoreCase(b.getStatus()) && !"DRAFT".equalsIgnoreCase(b.getStatus())) {
            b.setStatus(computeBookingStatus(b, activeReserved));
        }
        bookingRepo.save(b);
    }

    public static String computeBookingStatus(DepotBooking b, int activeReserved) {
        if ("CANCELLED".equalsIgnoreCase(b.getStatus())) return "CANCELLED";
        if ("DRAFT".equalsIgnoreCase(b.getStatus())) return "DRAFT";
        int booked = b.getBookedQty() != null ? b.getBookedQty() : 0;
        int released = b.getReleasedQty() != null ? b.getReleasedQty() : 0;
        if (released >= booked && booked > 0) return "COMPLETED";
        if (b.getValidTill() != null && b.getValidTill().isBefore(LocalDate.now())) return "EXPIRED";
        if (released > 0) return "PARTIALLY_RELEASED";
        if (activeReserved >= booked && booked > 0) return "FULLY_ALLOCATED";
        if (activeReserved > 0) return "PARTIALLY_ALLOCATED";
        return "OPEN";
    }
}
