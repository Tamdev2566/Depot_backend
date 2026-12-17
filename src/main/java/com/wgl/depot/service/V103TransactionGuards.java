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
import java.util.*;

@Service
public class V103TransactionGuards {

    private final DepotGateInRepository gateInRepo;
    private final DepotBookingRepository bookingRepo;
    private final ContainerAllocationRepository allocationRepo;
    private final DepotGateOutRepository gateOutRepo;
    private final ContainerHoldRepository holdRepo;
    private final ContainerSurveyRepository surveyRepo;
    private final CustomerMasterRepository customerRepo;
    private final PaymentTermsMasterRepository paymentTermsRepo;
    private final DepotInvoiceRepository invoiceRepo;
    private final YardSlotRepository yardSlotRepo;
    private final DepotMasterRepository depotRepo;
    private final ContainerVisitRepository visitRepo;
    private final ContainerMasterRepository containerRepo;
    private final DepotNotificationRepository notifRepo;
    private final ContainerLifecycleService lifecycleService;
    private final BookingAllocationService bookingAllocationService;
    private final YardService yardService;
    private final HoldService holdService;
    private final RbacService rbacService;

    public V103TransactionGuards(
            DepotGateInRepository gateInRepo,
            DepotBookingRepository bookingRepo,
            ContainerAllocationRepository allocationRepo,
            DepotGateOutRepository gateOutRepo,
            ContainerHoldRepository holdRepo,
            ContainerSurveyRepository surveyRepo,
            CustomerMasterRepository customerRepo,
            PaymentTermsMasterRepository paymentTermsRepo,
            DepotInvoiceRepository invoiceRepo,
            YardSlotRepository yardSlotRepo,
            DepotMasterRepository depotRepo,
            ContainerVisitRepository visitRepo,
            ContainerMasterRepository containerRepo,
            DepotNotificationRepository notifRepo,
            ContainerLifecycleService lifecycleService,
            BookingAllocationService bookingAllocationService,
            YardService yardService,
            HoldService holdService,
            RbacService rbacService
    ) {
        this.gateInRepo = gateInRepo;
        this.bookingRepo = bookingRepo;
        this.allocationRepo = allocationRepo;
        this.gateOutRepo = gateOutRepo;
        this.holdRepo = holdRepo;
        this.surveyRepo = surveyRepo;
        this.customerRepo = customerRepo;
        this.paymentTermsRepo = paymentTermsRepo;
        this.invoiceRepo = invoiceRepo;
        this.yardSlotRepo = yardSlotRepo;
        this.depotRepo = depotRepo;
        this.visitRepo = visitRepo;
        this.containerRepo = containerRepo;
        this.notifRepo = notifRepo;
        this.lifecycleService = lifecycleService;
        this.bookingAllocationService = bookingAllocationService;
        this.yardService = yardService;
        this.holdService = holdService;
        this.rbacService = rbacService;
    }

    public static boolean isValidIso6346(String rawContainer) {
        if (rawContainer == null) return false;
        String code = rawContainer.trim().toUpperCase();
        if (!code.matches("^[A-Z]{4}[0-9]{7}$")) return false;
        final String alphabet = "0123456789A?BCDEFGHIJK?LMNOPQRSTU?VWXYZ";
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            char ch = code.charAt(i);
            int val = (i < 4) ? alphabet.indexOf(ch) : (ch - '0');
            if (val < 0) return false;
            sum += val * (1 << i);
        }
        int checkDigit = (sum % 11) % 10;
        return checkDigit == (code.charAt(10) - '0');
    }

    public void validateGateInPreSave(DepotGateIn g, boolean isNew, boolean nonIsoOverride, String nonIsoReason, Authentication auth) {
        if (g.getDgiConNumber() == null || g.getDgiConNumber().isBlank()) {
            throw new IllegalArgumentException("Container number is mandatory");
        }
        String conNo = g.getDgiConNumber().trim().toUpperCase();
        g.setDgiConNumber(conNo);

        // ISO 6346 check with authorized override gate
        if (!isValidIso6346(conNo)) {
            if (!nonIsoOverride) {
                throw new IllegalArgumentException("Invalid ISO 6346 container check digit for " + conNo + ". Authorized Non-ISO override with reason required.");
            }
            rbacService.requireAction(auth, "gateIn", "OVERRIDE");
            if (nonIsoReason == null || nonIsoReason.isBlank()) {
                throw new IllegalArgumentException("Mandatory reason is required for Non-ISO container registration");
            }
            g.setNonIsoOverride(true);
            g.setNonIsoReason(nonIsoReason.trim());
        }

        if (g.getDgiDate() != null && g.getDgiDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Arrival date cannot be in the future (" + g.getDgiDate() + ")");
        }

        BigDecimal tare = g.getDgiTareWgt() != null ? g.getDgiTareWgt() : BigDecimal.ZERO;
        BigDecimal gross = g.getDgiGrossWgt() != null ? g.getDgiGrossWgt() : BigDecimal.ZERO;
        if (tare.compareTo(BigDecimal.ZERO) <= 0 || gross.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Tare and Gross weight must be positive values");
        }
        if (gross.compareTo(tare) < 0) {
            throw new IllegalArgumentException("Gross weight (" + gross + ") cannot be lower than Tare weight (" + tare + ")");
        }
        g.setDgiPayload(gross.subtract(tare).max(BigDecimal.ZERO));

        if (isNew) {
            gateInRepo.findFirstByDgiConNumberIgnoreCaseAndDgiStatusNotOrderByDgiIdDesc(conNo, "GATE_OUT")
                    .ifPresent(active -> {
                        throw new IllegalStateException("Container " + conNo + " is already active in yard (" + active.getDgiDepotName() + ", slot " + active.getDgiYardSlot() + "). Duplicate Gate-In rejected.");
                    });
        }

        // Depot capacity & access verification
        rbacService.assertDepotAccess(auth, g.getDgiDpId(), g.getDgiDepotName());
        if (isNew && g.getDgiDpId() != null) {
            DepotMaster depot = depotRepo.findById(g.getDgiDpId()).orElse(null);
            if (depot != null && depot.getCapacity() != null) {
                double currentTeu = gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT").stream()
                        .filter(x -> depot.getDepotId().equals(x.getDgiDpId()))
                        .mapToDouble(x -> ReportDashboardService.calculateTeu(x.getDgiConSizeCode()))
                        .sum();
                double incomingTeu = ReportDashboardService.calculateTeu(g.getDgiConSizeCode());
                if (currentTeu + incomingTeu > depot.getCapacity()) {
                    throw new IllegalStateException("Depot " + depot.getDepotName() + " capacity (" + depot.getCapacity() + " TEU) exceeded");
                }
            }
        }

        // Validate explicit yard slot availability & equipment compatibility
        if (g.getDgiYardSlot() != null && !g.getDgiYardSlot().isBlank()) {
            String slotKey = g.getDgiYardSlot().trim().toUpperCase();
            Long dpId = g.getDgiDpId() != null ? g.getDgiDpId() : 1L;
            Optional<YardSlot> slotOpt = yardSlotRepo.findFirstBySlotCodeIgnoreCaseOrderBySlotIdAsc(slotKey)
                    .or(() -> yardSlotRepo.findFirstByDepotIdAndShortCodeIgnoreCaseAndOccupiedGateInIdIsNullOrderBySlotIdAsc(dpId, slotKey))
                    .or(() -> yardSlotRepo.findFirstByDepotIdAndShortCodeIgnoreCaseOrderBySlotIdAsc(dpId, slotKey));
            if (slotOpt.isPresent()) {
                YardSlot slot = slotOpt.get();
                if (!slot.isActive()) {
                    throw new IllegalStateException("Yard slot " + slot.getSlotCode() + " is inactive");
                }
                if (slot.getOccupiedGateInId() != null && !slot.getOccupiedGateInId().equals(g.getDgiId())) {
                    throw new IllegalStateException("Yard slot " + slot.getSlotCode() + " is already occupied by " + slot.getOccupiedContainerNo());
                }
                if (g.getDgiConSizeCode() != null && g.getDgiConSizeCode().toUpperCase().contains("RF") && !slot.isReeferPlug()) {
                    throw new IllegalStateException("Reefer container requires a slot with reefer plug");
                }
                g.setDgiYardSlot(slot.getSlotCode());
            }
        }
    }

    @Transactional
    public void postGateInSync(DepotGateIn saved, boolean isNew, Authentication auth) {
        if (saved.getDgiYardSlot() != null && !saved.getDgiYardSlot().isBlank()) {
            Long dpId = saved.getDgiDpId() != null ? saved.getDgiDpId() : 1L;
            yardSlotRepo.findFirstBySlotCodeIgnoreCaseOrderBySlotIdAsc(saved.getDgiYardSlot())
                    .or(() -> yardSlotRepo.findFirstByDepotIdAndShortCodeIgnoreCaseAndOccupiedGateInIdIsNullOrderBySlotIdAsc(dpId, saved.getDgiYardSlot()))
                    .or(() -> yardSlotRepo.findFirstByDepotIdAndShortCodeIgnoreCaseOrderBySlotIdAsc(dpId, saved.getDgiYardSlot()))
                    .ifPresent(slot -> {
                        if (slot.getOccupiedGateInId() == null || slot.getOccupiedGateInId().equals(saved.getDgiId())) {
                            yardService.vacateSlotForGateIn(saved.getDgiId());
                            slot.setOccupiedGateInId(saved.getDgiId());
                            slot.setOccupiedContainerNo(saved.getDgiConNumber());
                            yardSlotRepo.save(slot);
                        }
                    });
        }

        lifecycleService.upsertOnGateIn(saved, auth);

        if (isNew) {
            boolean needsInspection = !"NODMG".equalsIgnoreCase(saved.getDgiDmgStatusCode())
                    || "UNDER_SURVEY".equalsIgnoreCase(saved.getDgiStatus())
                    || "PENDING_SURVEY".equalsIgnoreCase(saved.getSurveyStatus());

            if (needsInspection && surveyRepo.findFirstByGateInIdOrderBySurveyIdDesc(saved.getDgiId()).isEmpty()) {
                ContainerSurvey srv = new ContainerSurvey();
                srv.setSurveyNumber("SRV-" + LocalDate.now().getYear() + "-" + String.format("%05d", saved.getDgiId()));
                srv.setGateInId(saved.getDgiId());
                srv.setContainerNumber(saved.getDgiConNumber());
                srv.setSizeType(saved.getDgiConSizeCode());
                srv.setLineName(saved.getDgiLineName());
                srv.setCustomerName(saved.getDgiCustomerName());
                srv.setSurveyorName("Pending Assignment");
                srv.setSurveyDate(saved.getDgiDate() != null ? saved.getDgiDate() : LocalDate.now());
                srv.setGrade(saved.getDgiGrade());
                srv.setDamageSeverity(saved.getDgiDmgStatusCode());
                srv.setStatus("PENDING");
                srv.setWorkflowOutcome("PENDING_SURVEY");
                srv.setFindings("Auto-created inspection task upon Gate-In (" + saved.getDgiEirNumber() + ")");
                surveyRepo.save(srv);

                emitNotification("PENDING_SURVEY_GI_" + saved.getDgiId(), "SURVEY", "WARNING",
                        "Pending Survey Task: " + saved.getDgiConNumber(),
                        "New arrival " + saved.getDgiConNumber() + " (" + saved.getDgiConSizeCode() + ") requires damage survey", "/survey-inspection");
            }

            emitNotification("NEW_GATE_IN_" + saved.getDgiId(), "GATE_IN", "INFO",
                    "New Gate-In: " + saved.getDgiConNumber(),
                    "Checked in at " + saved.getDgiDepotName() + " (" + saved.getDgiEirNumber() + ")", "/gatein");
        }
    }

    /**
     * Complete Section 1 & Section 3 Gate-Out Concurrency & Eligibility Enforcement.
     */
    @Transactional
    public Map<String, Object> validateAndExecuteGateOutTransaction(
            String bookingNumber,
            Long requestedGateInId,
            String requestedContainerNo,
            String sizeTypeCode,
            String containerLine,
            String partyName,
            LocalDate doValidTill,
            int requestedQty,
            Authentication auth
    ) {
        bookingAllocationService.refreshExpiredState();

        if (doValidTill != null && doValidTill.isBefore(LocalDate.now())) {
            throw new IllegalStateException("Delivery Order expired on " + doValidTill + " and cannot dispatch");
        }
        if (requestedQty <= 0) {
            throw new IllegalArgumentException("Dispatch quantity must be positive");
        }

        // 1. Lock Booking (required when booking exists, or validate against booking master)
        Optional<DepotBooking> bookingOpt = (bookingNumber != null && !bookingNumber.isBlank())
                ? bookingRepo.findByBookingNumberForUpdate(bookingNumber.trim())
                : Optional.empty();
        if (bookingOpt.isEmpty()) {
            throw new IllegalStateException("Valid Booking Master record is required for Gate-Out (" + bookingNumber + " not found)");
        }
        DepotBooking booking = bookingOpt.get();
        if (List.of("CANCELLED", "EXPIRED", "COMPLETED", "DRAFT").contains(booking.getStatus().toUpperCase())) {
            throw new IllegalStateException("Booking " + booking.getBookingNumber() + " is not open for Gate-Out (status: " + booking.getStatus() + ")");
        }
        if (booking.getValidTill() != null && booking.getValidTill().isBefore(LocalDate.now())) {
            booking.setStatus("EXPIRED");
            bookingRepo.save(booking);
            throw new IllegalStateException("Booking " + booking.getBookingNumber() + " expired on " + booking.getValidTill());
        }

        // 2. Lock Container Gate-In
        DepotGateIn gateIn = requestedGateInId != null
                ? gateInRepo.findByIdForUpdate(requestedGateInId).orElseThrow(() -> new EntityNotFoundException("Gate-In container not found: " + requestedGateInId))
                : gateInRepo.findFirstByDgiConNumberIgnoreCaseAndDgiStatusNotOrderByDgiIdDesc(requestedContainerNo.trim(), "GATE_OUT")
                .flatMap(g -> gateInRepo.findByIdForUpdate(g.getDgiId()))
                .orElseThrow(() -> new IllegalStateException("Container " + requestedContainerNo + " does not have an active Gate-In visit"));

        rbacService.assertDepotAccess(auth, gateIn.getDgiDpId(), gateIn.getDgiDepotName());

        if ("GATE_OUT".equalsIgnoreCase(gateIn.getDgiStatus()) || gateOutRepo.findFirstByGateInIdOrderByDgoIdDesc(gateIn.getDgiId()).isPresent()) {
            throw new IllegalStateException("Duplicate Gate-Out blocked: Container " + gateIn.getDgiConNumber() + " has already gated out");
        }

        // 3. Size / Type / Line / Depot mismatch checks
        String bookedIso = booking.getSizeTypeCode() != null ? booking.getSizeTypeCode().trim().toUpperCase() : "";
        String reqIso = sizeTypeCode != null ? sizeTypeCode.trim().toUpperCase() : "";
        String actualIso = gateIn.getDgiConSizeCode() != null ? gateIn.getDgiConSizeCode().trim().toUpperCase() : "";
        if (!reqIso.isBlank() && !reqIso.equals(bookedIso)) {
            throw new IllegalStateException("Requested size/type " + reqIso + " does not match Booking " + booking.getBookingNumber() + " size " + bookedIso);
        }
        if (!actualIso.equals(bookedIso) && !(ContainerLifecycleService.parseSize(actualIso).equals(ContainerLifecycleService.parseSize(bookedIso))
                && ContainerLifecycleService.parseType(actualIso).equals(ContainerLifecycleService.parseType(bookedIso)))) {
            throw new IllegalStateException("Wrong-size release blocked: Container " + gateIn.getDgiConNumber() + " is " + actualIso + ", but Booking " + booking.getBookingNumber() + " requires " + bookedIso);
        }
        if (booking.getContainerLine() != null && gateIn.getDgiLineName() != null && !booking.getContainerLine().equalsIgnoreCase(gateIn.getDgiLineName())) {
            throw new IllegalStateException("Shipping line mismatch: Container belongs to " + gateIn.getDgiLineName() + ", Booking belongs to " + booking.getContainerLine());
        }
        if (booking.getDepotId() != null && gateIn.getDgiDpId() != null && !booking.getDepotId().equals(gateIn.getDgiDpId())) {
            throw new IllegalStateException("Depot mismatch: Container is at " + gateIn.getDgiDepotName() + ", Booking is scoped to " + booking.getDepotName());
        }

        // 4. Holds & M&R & Condition checks
        if (holdService.hasActiveHold(gateIn)) {
            throw new IllegalStateException("Active Hold / DO NOT LIFT on container " + gateIn.getDgiConNumber() + " blocks Gate-Out dispatch");
        }
        if (!List.of("IN_YARD", "REPAIRED", "READY_FOR_DELIVERY").contains(gateIn.getDgiStatus().toUpperCase())) {
            throw new IllegalStateException("Container " + gateIn.getDgiConNumber() + " is not eligible for release (status: " + gateIn.getDgiStatus() + ")");
        }
        if (!BookingAllocationService.satisfiesGrade(gateIn.getDgiGrade(), booking.getRequiredGrade())) {
            throw new IllegalStateException("Container grade " + gateIn.getDgiGrade() + " does not satisfy Booking required grade " + booking.getRequiredGrade());
        }

        // 5. Reservation & Booking Quantity Check
        Optional<ContainerAllocation> activeAlloc = allocationRepo.findFirstByGateInIdAndStatus(gateIn.getDgiId(), "RESERVED");
        if (activeAlloc.isPresent() && !activeAlloc.get().getBookingId().equals(booking.getBookingId())) {
            throw new IllegalStateException("Container " + gateIn.getDgiConNumber() + " is reserved for another booking (" + activeAlloc.get().getBookingNumber() + ")");
        }
        int totalReservedOnBooking = (int) allocationRepo.countByBookingIdAndStatus(booking.getBookingId(), "RESERVED");
        int released = booking.getReleasedQty() != null ? booking.getReleasedQty() : 0;
        int booked = booking.getBookedQty() != null ? booking.getBookedQty() : 0;

        boolean consumesOwnReservation = activeAlloc.isPresent() && activeAlloc.get().getBookingId().equals(booking.getBookingId());
        int unreservedAvailable = booked - released - totalReservedOnBooking;
        int hardRemaining = booked - released;
        if (hardRemaining < 1 || requestedQty > hardRemaining || (!consumesOwnReservation && unreservedAvailable < 1)) {
            throw new IllegalStateException("Booking quantity exceeded for " + booking.getBookingNumber()
                    + " (Available unreserved: " + Math.max(0, unreservedAvailable) + ", Reserved: " + totalReservedOnBooking + ")");
        }

        // 6. Financial Clearance Check (per customer credit terms)
        String clearance = "CLEARED";
        String custTarget = partyName != null && !partyName.isBlank() ? partyName.trim() : booking.getCustomerName();
        Optional<CustomerMaster> custOpt = customerRepo.findAll().stream()
                .filter(c -> c.getCustomerName().equalsIgnoreCase(custTarget)).findFirst();
        if (custOpt.isPresent()) {
            String term = custOpt.get().getCreditTerm();
            boolean requireAdvance = term != null && (term.equalsIgnoreCase("CASH") || term.equalsIgnoreCase("ADVANCE")
                    || paymentTermsRepo.findByTermCodeIgnoreCase(term).map(PaymentTermsMaster::isRequireAdvance).orElse(false));
            if (requireAdvance) {
                BigDecimal unpaid = invoiceRepo.findByContainerNoIgnoreCaseOrderByInvoiceIdDesc(gateIn.getDgiConNumber()).stream()
                        .filter(i -> !List.of("PAID", "CANCELLED").contains(i.getStatus()))
                        .map(i -> i.getBalanceAmount() != null ? i.getBalanceAmount() : i.getGrandTotal())
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (unpaid.compareTo(BigDecimal.ZERO) > 0) {
                    if (!rbacService.hasAction(auth, "gateOut", "OVERRIDE")) {
                        throw new IllegalStateException("Financial clearance required: " + custTarget + " has unpaid invoice balance " + unpaid + " under " + term + " terms");
                    }
                    clearance = "ADMIN_OVERRIDE";
                }
            }
        }

        Map<String, Object> ctx = new LinkedHashMap<>();
        ctx.put("booking", booking);
        ctx.put("gateIn", gateIn);
        ctx.put("allocation", activeAlloc.orElse(null));
        ctx.put("clearance", clearance);
        return ctx;
    }

    @Transactional
    public void completeGateOutPostSync(DepotBooking booking, DepotGateIn gateIn, DepotGateOut gateOut, ContainerAllocation alloc, Authentication auth) {
        if (alloc != null) {
            alloc.setStatus("RELEASED");
            alloc.setReleasedAt(LocalDateTime.now());
            allocationRepo.save(alloc);
            gateOut.setAllocationId(alloc.getAllocationId());
            gateOutRepo.save(gateOut);
        }
        booking.setReleasedQty((booking.getReleasedQty() != null ? booking.getReleasedQty() : 0) + 1);
        bookingAllocationService.syncBookingCountersAndStatus(booking);

        yardService.vacateSlotForGateIn(gateIn.getDgiId());

        visitRepo.findByGateInId(gateIn.getDgiId()).ifPresent(v -> {
            v.setGateOutId(gateOut.getDgoId());
            v.setGateOutAt(gateOut.getDgoOutDateTime());
            v.setVisitStatus("GATED_OUT");
            v.setAllocationStatus("RELEASED");
            v.setUpdatedBy(auth != null ? auth.getName() : "System");
            v.setUpdatedAt(LocalDateTime.now());
            visitRepo.save(v);
        });

        containerRepo.findByContainerNumberIgnoreCase(gateIn.getDgiConNumber()).ifPresent(c -> {
            c.setCurrentStatus("OUTSIDE");
            c.setUpdatedAt(LocalDateTime.now());
            containerRepo.save(c);
        });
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
