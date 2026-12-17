package com.wgl.depot.service;

import com.wgl.depot.dto.DepotDtos.*;
import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class GateOutService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DISPLAY_DT_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
    private static final Set<String> BLOCKED_GATEOUT_STATUSES = Set.of(
            "UNDER_SURVEY", "UNDER_ESTIMATION", "REPAIR_APPROVED", "UNDER_REPAIR", "QC_PENDING", "DO_NOT_LIFT", "HOLD"
    );

    private final DepotGateOutRepository gateOutRepo;
    private final DepotGateInRepository gateInRepo;
    private final DepotMasterRepository depotRepo;
    private final GeneralMasterRepository gmRepo;
    private final DepotMovementLogRepository movementLogRepo;
    private final AppUserRepository userRepo;
    private final DepotBookingRepository bookingRepo;
    private final DepotDeliveryOrderRepository doRepo;
    private final AuditLogService auditLogService;

    @org.springframework.beans.factory.annotation.Autowired
    private V103TransactionGuards v103Guards;

    public GateOutService(
            DepotGateOutRepository gateOutRepo,
            DepotGateInRepository gateInRepo,
            DepotMasterRepository depotRepo,
            GeneralMasterRepository gmRepo,
            DepotMovementLogRepository movementLogRepo,
            AppUserRepository userRepo,
            DepotBookingRepository bookingRepo,
            DepotDeliveryOrderRepository doRepo,
            AuditLogService auditLogService
    ) {
        this.gateOutRepo = gateOutRepo;
        this.gateInRepo = gateInRepo;
        this.depotRepo = depotRepo;
        this.gmRepo = gmRepo;
        this.movementLogRepo = movementLogRepo;
        this.userRepo = userRepo;
        this.bookingRepo = bookingRepo;
        this.doRepo = doRepo;
        this.auditLogService = auditLogService;
    }

    public List<GateOutDto> listGateOut() {
        return gateOutRepo.findAllByOrderByDgoIdDesc().stream().map(this::toDto).toList();
    }

    @Transactional
    public GateOutDto postGateOut(GateOutRequest req, Authentication auth) {
        // Bug 2: Strict Mandatory Delivery Order Validation
        if (req.bookingNumber() == null || req.bookingNumber().isBlank()) {
            throw new IllegalArgumentException("Booking Number is required");
        }
        if (req.containerLine() == null || req.containerLine().isBlank()) {
            throw new IllegalArgumentException("Container Line is required");
        }
        if (req.party() == null || req.party().isBlank()) {
            throw new IllegalArgumentException("Party / Customer is required");
        }
        if (req.doValidTill() == null || req.doValidTill().isBlank()) {
            throw new IllegalArgumentException("DO Validity Date is required");
        }
        LocalDate validTill = LocalDate.parse(req.doValidTill().substring(0, 10));
        if (validTill.isBefore(LocalDate.now())) {
            throw new IllegalStateException("Delivery Order expired on " + validTill + ". Renew DO validity before Gate-Out.");
        }
        if (req.outFor() == null || req.outFor().isBlank()) {
            throw new IllegalArgumentException("Out For purpose is required");
        }
        int requestedQty = req.qty() != null ? req.qty() : 0;
        if (requestedQty < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
        if (req.containerNumber() == null || req.containerNumber().isBlank()) {
            throw new IllegalArgumentException("Container number is required for Gate-Out");
        }
        String containerNo = req.containerNumber().trim().toUpperCase();

        String sizeCode = req.sizeTypeCode();
        Long sizeId = req.sizeTypeId();
        if (sizeId != null && (sizeCode == null || sizeCode.isBlank())) {
            sizeCode = gmRepo.findById(sizeId).map(GeneralMaster::getGmCode).orElse("20DC");
        }

        // V1.0.3 Pessimistic Concurrency Lock + Full 11-point Booking/DO/Eligibility/Financial Clearance Validation
        Map<String, Object> txCtx = v103Guards.validateAndExecuteGateOutTransaction(
                req.bookingNumber(),
                req.gateInId(),
                containerNo,
                sizeCode,
                req.containerLine(),
                req.party(),
                validTill,
                requestedQty,
                auth
        );
        DepotBooking lockedBooking = (DepotBooking) txCtx.get("booking");
        DepotGateIn gateIn = (DepotGateIn) txCtx.get("gateIn");
        ContainerAllocation alloc = (ContainerAllocation) txCtx.get("allocation");

        if (gateIn != null) {
            if ("GATE_OUT".equalsIgnoreCase(gateIn.getDgiStatus())) {
                throw new IllegalStateException("Container " + containerNo + " has already been gated out.");
            }
            if (gateIn.isDgiDoNotLift()) {
                throw new IllegalStateException("Container " + containerNo + " is flagged DO NOT LIFT. Release the hold in Yard Inventory before Gate-Out.");
            }
            if (BLOCKED_GATEOUT_STATUSES.contains(gateIn.getDgiStatus())) {
                throw new IllegalStateException(
                        "Container " + containerNo + " is currently in status " + gateIn.getDgiStatus()
                                + " and is not eligible for Gate-Out until repair/QC is completed."
                );
            }
        }

        DepotGateOut out = new DepotGateOut();
        out.setGateInId(gateIn != null ? gateIn.getDgiId() : null);

        long nextSeq = gateOutRepo.count() + 1;
        long uniq = System.currentTimeMillis() % 900L + 100L;
        String doNo = (req.doNumber() != null && !req.doNumber().isBlank())
                ? req.doNumber().trim().toUpperCase()
                : "DO-" + LocalDate.now().getYear() + "-" + String.format("%04d", nextSeq) + "-" + uniq;
        out.setDgoDoNumber(doNo);
        out.setDgoEirNumber("EIR-" + LocalDate.now().getYear() + "-OUT-" + String.format("%04d", nextSeq) + "-" + uniq);

        out.setDgoBookingNumber(req.bookingNumber().trim().toUpperCase());
        out.setDgoContainerLine(req.containerLine().trim().toUpperCase());
        out.setDgoParty(req.party().trim());
        out.setDgoDoValidTill(validTill);
        out.setDgoStuffingPoint(req.stuffingPoint());
        out.setDgoPortOfDischarge(req.portOfDischarge());
        out.setDgoOutFor(req.outFor().trim());

        if ((sizeCode == null || sizeCode.isBlank()) && gateIn != null) {
            sizeCode = gateIn.getDgiConSizeCode();
            sizeId = gateIn.getDgiConSize();
        }
        if (sizeCode == null || sizeCode.isBlank()) {
            throw new IllegalArgumentException("Container Size & Type is required");
        }
        out.setDgoSizeTypeId(sizeId);
        out.setDgoSizeTypeCode(sizeCode);
        out.setDgoQty(requestedQty);

        out.setDgoContainerNumber(containerNo);
        out.setDgoSealNumber(req.sealNumber());
        out.setDgoContainerType(req.containerType() != null && !req.containerType().isBlank() ? req.containerType() : sizeCode);
        out.setDgoTruckNumber(req.truckNumber() != null && !req.truckNumber().isBlank()
                ? req.truckNumber().trim().toUpperCase()
                : (gateIn != null ? gateIn.getDgiVehicleNo() : "TN88Z2239"));
        out.setDgoDriverName(req.driverName() != null && !req.driverName().isBlank()
                ? req.driverName()
                : (gateIn != null ? gateIn.getDgiDriverName() : "Depot Driver"));
        out.setDgoTransporter(req.transporter() != null && !req.transporter().isBlank()
                ? req.transporter()
                : (gateIn != null ? gateIn.getDgiTransporter() : "SGM"));

        DepotMaster depot = null;
        if (req.depotId() != null) depot = depotRepo.findById(req.depotId()).orElse(null);
        if (depot == null && gateIn != null && gateIn.getDgiDpId() != null) {
            depot = depotRepo.findById(gateIn.getDgiDpId()).orElse(null);
        }
        if (depot == null) {
            depot = depotRepo.findByDepotCode("NPLH").orElse(null);
        }
        out.setDgoDepotId(depot != null ? depot.getDepotId() : 1L);
        out.setDgoDepotName(req.depotName() != null && !req.depotName().isBlank()
                ? req.depotName()
                : (depot != null ? depot.getDepotName() : "North Port Logistics Hub"));

        LocalDateTime outDateTime = parseDateTime(req.gateOutTime());
        out.setDgoOutDateTime(outDateTime);
        out.setDgoCheckedBy(req.checkedBy() != null && !req.checkedBy().isBlank() ? req.checkedBy().trim() : "Admin User");
        out.setDgoRemarks(req.remarks());

        AppUser actor = auth != null && auth.getName() != null ? userRepo.findByIdentifier(auth.getName()).orElse(null) : null;
        out.setDgoCreatedBy(actor != null ? actor.getUserId() : 1L);

        out.setFinancialClearanceStatus(String.valueOf(txCtx.getOrDefault("clearance", "CLEARED")));
        if (gateIn != null) {
            out.setVisitId(gateIn.getVisitId());
        }
        out.setTrailerNo(out.getDgoTruckNumber());
        out.setReleaseAuthorizedBy(actor != null ? actor.getUserName() : out.getDgoCheckedBy());

        DepotGateOut saved = gateOutRepo.save(out);

        // Save/sync Delivery Order record
        doRepo.findByDoNumberIgnoreCase(doNo).ifPresentOrElse(existingDo -> {
            existingDo.setReleasedQty(existingDo.getReleasedQty() + 1);
            existingDo.setStatus(existingDo.getReleasedQty() >= existingDo.getQty() ? "USED" : "ACTIVE");
            doRepo.save(existingDo);
        }, () -> {
            DepotDeliveryOrder ddo = new DepotDeliveryOrder();
            ddo.setDoNumber(doNo);
            ddo.setBookingId(lockedBooking.getBookingId());
            ddo.setBookingNumber(out.getDgoBookingNumber());
            ddo.setContainerLine(out.getDgoContainerLine());
            ddo.setParty(out.getDgoParty());
            ddo.setDoValidTill(validTill);
            ddo.setStuffingPoint(out.getDgoStuffingPoint());
            ddo.setPortOfDischarge(out.getDgoPortOfDischarge());
            ddo.setOutFor(out.getDgoOutFor());
            ddo.setSizeTypeCode(out.getDgoSizeTypeCode());
            ddo.setQty(requestedQty);
            ddo.setReleasedQty(1);
            ddo.setStatus(requestedQty <= 1 ? "USED" : "ACTIVE");
            ddo.setCreatedBy(actor != null ? actor.getUserName() : out.getDgoCheckedBy());
            doRepo.save(ddo);
        });

        if (gateIn != null) {
            gateIn.setDgiStatus("GATE_OUT");
            gateIn.setUpdatedAt(LocalDateTime.now());
            gateInRepo.save(gateIn);
            v103Guards.completeGateOutPostSync(lockedBooking, gateIn, saved, alloc, auth);
        }

        DepotMovementLog log = new DepotMovementLog();
        log.setGateInId(saved.getGateInId());
        log.setGateOutId(saved.getDgoId());
        log.setDepotName(saved.getDgoDepotName());
        log.setGateType("Out");
        log.setTruckNumber(saved.getDgoTruckNumber());
        log.setContainerNumber(saved.getDgoContainerNumber());
        log.setIsoType(saved.getDgoSizeTypeCode());
        log.setDriverName(saved.getDgoDriverName());
        log.setMovementDate(saved.getDgoOutDateTime().toLocalDate());
        log.setMovementTime(saved.getDgoOutDateTime().toLocalTime().format(TIME_FMT));
        log.setEirNumber(saved.getDgoEirNumber());
        log.setStatus("Completed");
        log.setSealNumber(saved.getDgoSealNumber());
        log.setBookingNumber(saved.getDgoBookingNumber());
        log.setLineName(saved.getDgoContainerLine());
        log.setPartyName(saved.getDgoParty());
        log.setRemarks(saved.getDgoRemarks());
        movementLogRepo.save(log);

        auditLogService.log(auth, "GATE_OUT", "CREATE", "DepotGateOut", String.valueOf(saved.getDgoId()),
                "Gate-Out completed for " + saved.getDgoContainerNumber() + " (" + saved.getDgoEirNumber() + ")");

        return toDto(saved);
    }

    private LocalDateTime parseDateTime(String raw) {
        if (raw == null || raw.isBlank()) return LocalDateTime.now();
        try {
            if (raw.length() == 16) return LocalDateTime.parse(raw);
            if (raw.length() == 10) return LocalDate.parse(raw).atTime(LocalDateTime.now().toLocalTime());
            return LocalDateTime.parse(raw);
        } catch (Exception ex) {
            return LocalDateTime.now();
        }
    }

    public GateOutDto toDto(DepotGateOut o) {
        String dateStr = o.getDgoOutDateTime() != null ? o.getDgoOutDateTime().toLocalDate().format(DATE_FMT) : "";
        String dtStr = o.getDgoOutDateTime() != null ? o.getDgoOutDateTime().format(DISPLAY_DT_FMT) : "";
        return new GateOutDto(
                o.getDgoId(),
                o.getGateInId(),
                o.getDgoDoNumber(),
                o.getDgoEirNumber(),
                o.getDgoBookingNumber(),
                o.getDgoContainerLine(),
                o.getDgoParty(),
                o.getDgoDoValidTill() != null ? o.getDgoDoValidTill().toString() : "",
                o.getDgoStuffingPoint(),
                o.getDgoPortOfDischarge(),
                o.getDgoOutFor(),
                o.getDgoSizeTypeCode(),
                o.getDgoQty(),
                o.getDgoContainerNumber(),
                o.getDgoSealNumber(),
                o.getDgoContainerType(),
                o.getDgoTruckNumber(),
                o.getDgoDriverName(),
                o.getDgoTransporter(),
                o.getDgoDepotName(),
                dtStr,
                o.getDgoCheckedBy(),
                o.getDgoRemarks(),
                dateStr,
                o.getDgoContainerNumber(),
                o.getDgoBookingNumber(),
                o.getDgoSizeTypeCode(),
                "GATEOUT"
        );
    }
}
