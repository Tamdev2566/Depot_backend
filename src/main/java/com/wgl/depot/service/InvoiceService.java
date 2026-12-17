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
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class InvoiceService {

    private final DepotInvoiceRepository invoiceRepo;
    private final DepotMasterRepository depotRepo;
    private final CustomerMasterRepository customerRepo;
    private final AppUserRepository userRepo;
    private final PaymentReceiptRepository receiptRepo;
    private final CreditNoteRepository creditNoteRepo;
    private final SystemSettingRepository settingRepo;
    private final DepotGateInRepository gateInRepo;
    private final AuditLogService auditLogService;

    @org.springframework.beans.factory.annotation.Autowired
    private FinanceV103Service financeV103Service;

    @org.springframework.beans.factory.annotation.Autowired
    private CurrencyMasterRepository currencyRepo;

    @org.springframework.beans.factory.annotation.Autowired
    private DepotEstimationRepository estRepo;

    @org.springframework.beans.factory.annotation.Autowired
    private RbacService rbacService;

    public InvoiceService(
            DepotInvoiceRepository invoiceRepo,
            DepotMasterRepository depotRepo,
            CustomerMasterRepository customerRepo,
            AppUserRepository userRepo,
            PaymentReceiptRepository receiptRepo,
            CreditNoteRepository creditNoteRepo,
            SystemSettingRepository settingRepo,
            DepotGateInRepository gateInRepo,
            AuditLogService auditLogService
    ) {
        this.invoiceRepo = invoiceRepo;
        this.depotRepo = depotRepo;
        this.customerRepo = customerRepo;
        this.userRepo = userRepo;
        this.receiptRepo = receiptRepo;
        this.creditNoteRepo = creditNoteRepo;
        this.settingRepo = settingRepo;
        this.gateInRepo = gateInRepo;
        this.auditLogService = auditLogService;
    }

    public Map<String, String> getNextInvoiceNumber() {
        long next = invoiceRepo.count() + 1;
        String invNo = "INV-" + LocalDate.now().getYear() + "-" + String.format("%03d", next);
        return Map.of("invoiceNo", invNo);
    }

    public List<DepotInvoice> listInvoices(String mode, String status, String search) {
        return invoiceRepo.findAllByOrderByInvoiceIdDesc().stream()
                .filter(inv -> mode == null || mode.isBlank() || mode.equalsIgnoreCase(inv.getMode()))
                .filter(inv -> status == null || status.isBlank() || status.equalsIgnoreCase(inv.getStatus()))
                .filter(inv -> search == null || search.isBlank()
                        || inv.getInvoiceNo().toUpperCase().contains(search.trim().toUpperCase())
                        || inv.getContainerNo().toUpperCase().contains(search.trim().toUpperCase())
                        || inv.getCustomerName().toUpperCase().contains(search.trim().toUpperCase()))
                .toList();
    }

    public DepotInvoice getById(Long id) {
        return invoiceRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Invoice not found: " + id));
    }

    public List<Map<String, Object>> listContainerBillingOptions(boolean includeGatedOut) {
        List<DepotGateIn> list = includeGatedOut
                ? gateInRepo.findAllByOrderByDgiDateDescDgiIdDesc()
                : gateInRepo.findByDgiStatusNotOrderByDgiDateDescDgiIdDesc("GATE_OUT");
        return list.stream().map(g -> {
            List<DepotInvoice> invs = invoiceRepo.findByContainerNoIgnoreCaseOrderByInvoiceIdDesc(g.getDgiConNumber());
            String billedModes = invs.stream().map(i -> i.getMode() + ":" + i.getInvoiceNo()).reduce((a, b) -> a + ", " + b).orElse("Unbilled");
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("DGI_ID", g.getDgiId());
            m.put("DGI_CON_NUMBER", g.getDgiConNumber());
            m.put("DGI_CON_SIZE_CODE", g.getDgiConSizeCode());
            m.put("DGI_CUSTOMER_NAME", g.getDgiCustomerName());
            m.put("DGI_BKG_NUMBER", g.getDgiBkgNumber());
            m.put("DGI_DP_ID", g.getDgiDpId());
            m.put("DGI_DEPOT_NAME", g.getDgiDepotName());
            m.put("DGI_EIR_NUMBER", g.getDgiEirNumber());
            m.put("DGI_MOVE_CODE", g.getDgiMoveCode());
            m.put("DGI_SEAL_NO", g.getDgiSealNo());
            m.put("DGI_VEHICLE_NO", g.getDgiVehicleNo());
            m.put("DGI_TRANSPORTER", g.getDgiTransporter());
            m.put("DGI_DMG_STATUS_CODE", g.getDgiDmgStatusCode());
            m.put("DGI_STATUS", g.getDgiStatus());
            m.put("DGI_DATE", g.getDgiDate() != null ? g.getDgiDate().toString() : "");
            m.put("billingSummary", billedModes);
            m.put("hasInvoices", !invs.isEmpty());
            return m;
        }).toList();
    }

    @Transactional
    public DepotInvoice saveInvoice(InvoiceRequest req, Authentication auth) {
        String containerNo = req.containerNo() != null ? req.containerNo().trim().toUpperCase() : "";
        String mode = req.mode() != null && !req.mode().isBlank() ? req.mode().trim() : "Gate-In";

        // Bug 7: Duplicate billing prevention for same container + operation mode
        if (req.invoiceId() == null && !containerNo.isBlank()) {
            Optional<DepotInvoice> dup = invoiceRepo.findFirstByContainerNoIgnoreCaseAndModeIgnoreCaseAndStatusNot(
                    containerNo, mode, "CANCELLED"
            );
            if (dup.isPresent()) {
                throw new IllegalStateException(
                        "Duplicate billing prevented: Invoice " + dup.get().getInvoiceNo()
                                + " already exists for " + containerNo + " (" + mode + ")."
                );
            }
        }

        DepotInvoice inv = req.invoiceId() != null
                ? invoiceRepo.findById(req.invoiceId()).orElse(new DepotInvoice())
                : new DepotInvoice();

        if (req.invoiceId() != null && List.of("FINALIZED", "PAID", "PARTIALLY_PAID", "CANCELLED").contains(inv.getStatus().toUpperCase())) {
            throw new IllegalStateException("Cannot edit invoice in " + inv.getStatus() + " status. Issue a Credit/Debit Note or cancel draft.");
        }

        if (req.invoiceId() == null && !containerNo.isBlank()) {
            String billingKey = mode.toUpperCase() + ":" + containerNo + ":" + (req.reference() != null && !req.reference().isBlank() ? req.reference().trim().toUpperCase() : "DEFAULT");
            if (invoiceRepo.existsByBillingKeyAndStatusNot(billingKey, "CANCELLED")) {
                throw new IllegalStateException("Duplicate billing prevented: Active invoice already exists for billing key " + billingKey);
            }
            inv.setBillingKey(billingKey);
        }

        // Prevent double billing of repair estimates
        if ("Repair".equalsIgnoreCase(mode) && req.invoiceId() == null && !containerNo.isBlank()) {
            estRepo.findFirstByContainerNumberIgnoreCaseOrderByEstIdDesc(containerNo).ifPresent(est -> {
                if (est.getBilledInvoiceNo() != null && !est.getBilledInvoiceNo().isBlank()) {
                    throw new IllegalStateException("Repair estimate " + est.getEstimateNo() + " already billed under invoice " + est.getBilledInvoiceNo());
                }
            });
        }

        String invNo = (req.invoiceNo() != null && !req.invoiceNo().isBlank())
                ? req.invoiceNo().trim().toUpperCase()
                : getNextInvoiceNumber().get("invoiceNo");
        inv.setInvoiceNo(invNo);
        inv.setMode(mode);

        DepotMaster depot = req.depotId() != null ? depotRepo.findById(req.depotId()).orElse(null) : null;
        if (depot == null && req.depotName() != null) {
            depot = depotRepo.findByIsActiveTrueOrderByDepotNameAsc().stream()
                    .filter(d -> d.getDepotName().equalsIgnoreCase(req.depotName()) || d.getDepotCode().equalsIgnoreCase(req.depotName()))
                    .findFirst().orElse(null);
        }
        inv.setDepotId(depot != null ? depot.getDepotId() : 1L);
        inv.setDepotName(req.depotName() != null && !req.depotName().isBlank()
                ? req.depotName()
                : (depot != null ? depot.getDepotName() : "North Port Logistics Hub"));

        inv.setInvoiceDate(req.date() != null && !req.date().isBlank() ? LocalDate.parse(req.date().substring(0, 10)) : LocalDate.now());
        inv.setInvoiceTime(req.time() != null && !req.time().isBlank() ? req.time() : "09:30");
        inv.setBookingNo(req.bookingNo());

        CustomerMaster cust = req.customerId() != null ? customerRepo.findById(req.customerId()).orElse(null) : null;
        inv.setCustomerId(cust != null ? cust.getCustomerId() : null);
        inv.setCustomerName(req.customer() != null && !req.customer().isBlank() ? req.customer().trim() : "Maersk Logistics Ltd.");
        inv.setAccountId(req.accountId() != null ? req.accountId() : (cust != null ? cust.getAccountId() : "CUST-8821"));
        inv.setCreditTerm(req.creditTerm() != null ? req.creditTerm() : (cust != null ? cust.getCreditTerm() : "30 Days"));
        inv.setTaxId(req.taxId() != null ? req.taxId() : (cust != null ? cust.getTaxId() : "VAT-9921002"));
        inv.setReferenceNo(req.reference());

        inv.setContainerNo(containerNo);
        inv.setIsoCode(req.isoCode());
        inv.setContainerSize(req.size());
        inv.setContainerStatus(req.containerStatus());
        inv.setSealNo(req.sealNo());
        inv.setTruckNo(req.truckNo());
        inv.setTransporter(req.transporter());
        inv.setContainerCondition(req.condition());
        inv.setRemarks(req.remarks());

        inv.getCharges().clear();
        BigDecimal subtotal = BigDecimal.ZERO;
        if (req.charges() != null) {
            for (InvoiceChargeRequest cReq : req.charges()) {
                DepotInvoiceCharge line = new DepotInvoiceCharge();
                line.setInvoice(inv);
                line.setChargeCode(cReq.chargeCode());
                line.setDescription(cReq.description() != null && !cReq.description().isBlank() ? cReq.description() : "Depot Charge");
                BigDecimal qty = cReq.qty() != null ? cReq.qty() : BigDecimal.ONE;
                BigDecimal rate = cReq.rate() != null ? cReq.rate() : BigDecimal.ZERO;
                BigDecimal amount = qty.multiply(rate).setScale(2, RoundingMode.HALF_UP);
                line.setQty(qty);
                line.setRate(rate);
                line.setCurrency(cReq.currency() != null && !cReq.currency().isBlank() ? cReq.currency() : "USD");
                line.setAmount(amount);
                subtotal = subtotal.add(amount);
                inv.getCharges().add(line);
            }
        }

        BigDecimal taxRate = req.taxRate() != null ? req.taxRate() : BigDecimal.TEN;
        BigDecimal taxAmount = subtotal.multiply(taxRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal discount = inv.getDiscountAmount() != null ? inv.getDiscountAmount() : BigDecimal.ZERO;
        BigDecimal rawTotal = subtotal.add(taxAmount).subtract(discount).max(BigDecimal.ZERO);
        BigDecimal grandTotal = rawTotal.setScale(2, RoundingMode.HALF_UP);

        String cur = (req.charges() != null && !req.charges().isEmpty() && req.charges().get(0).currency() != null)
                ? req.charges().get(0).currency().toUpperCase() : "INR";
        BigDecimal exRate = currencyRepo != null
                ? currencyRepo.findByCurrencyCodeIgnoreCase(cur).map(CurrencyMaster::getExchangeRateToInr).orElse(BigDecimal.ONE)
                : BigDecimal.ONE;

        inv.setCurrency(cur);
        inv.setExchangeRate(exRate);
        inv.setEirNumber(req.reference());
        inv.setDueDate(inv.getInvoiceDate().plusDays(parseCreditDays(inv.getCreditTerm())));
        inv.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        inv.setTaxRate(taxRate);
        inv.setTaxAmount(taxAmount);
        inv.setGrandTotal(grandTotal);
        inv.setAmountInWords(FinanceV103Service.convertAmountToWords(grandTotal, cur));
        if (inv.getPaidAmount() == null) inv.setPaidAmount(BigDecimal.ZERO);
        inv.setBalanceAmount(grandTotal.subtract(inv.getPaidAmount()).max(BigDecimal.ZERO));
        inv.setStatus(req.status() != null && !req.status().isBlank() ? req.status().trim().toUpperCase() : "DRAFT");
        inv.setUpdatedAt(LocalDateTime.now());

        AppUser actor = auth != null && auth.getName() != null ? userRepo.findByIdentifier(auth.getName()).orElse(null) : null;
        if (inv.getCreatedBy() == null) {
            inv.setCreatedBy(actor != null ? actor.getUserId() : 1L);
        }

        DepotInvoice saved = invoiceRepo.save(inv);
        if ("Repair".equalsIgnoreCase(mode) && !containerNo.isBlank()) {
            estRepo.findFirstByContainerNumberIgnoreCaseOrderByEstIdDesc(containerNo).ifPresent(est -> {
                est.setBilledInvoiceNo(saved.getInvoiceNo());
                est.setWorkflowStatus("BILLED");
                estRepo.save(est);
            });
        }
        auditLogService.log(auth, "FINANCE", req.invoiceId() != null ? "UPDATE_INVOICE" : "CREATE_INVOICE",
                "DepotInvoice", saved.getInvoiceNo(),
                "Invoice " + saved.getInvoiceNo() + " (" + saved.getMode() + ") for " + saved.getContainerNo() + " - $" + saved.getGrandTotal());
        return saved;
    }

    @Transactional
    public DepotInvoice markPaid(Long id, Authentication auth) {
        DepotInvoice inv = getById(id);
        BigDecimal remaining = inv.getGrandTotal().subtract(inv.getPaidAmount() != null ? inv.getPaidAmount() : BigDecimal.ZERO).max(BigDecimal.ZERO);
        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            recordPayment(inv.getInvoiceId(), remaining, "NEFT", "AUTO-SETTLE", "Full invoice settlement", auth);
            return getById(id);
        }
        inv.setStatus("PAID");
        inv.setPaidAmount(inv.getGrandTotal());
        inv.setBalanceAmount(BigDecimal.ZERO);
        inv.setPaidAt(LocalDateTime.now());
        inv.setUpdatedAt(LocalDateTime.now());
        return invoiceRepo.save(inv);
    }

    @Transactional
    public PaymentReceipt recordPayment(Long invoiceId, BigDecimal amount, String method, String refNo, String remarks, Authentication auth) {
        DepotInvoice inv = getById(invoiceId);
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than 0");
        }
        BigDecimal balance = inv.getGrandTotal().subtract(inv.getPaidAmount() != null ? inv.getPaidAmount() : BigDecimal.ZERO);
        if (amount.compareTo(balance) > 0) {
            throw new IllegalArgumentException("Payment amount ($" + amount + ") exceeds remaining balance ($" + balance + ")");
        }

        AppUser actor = auth != null && auth.getName() != null ? userRepo.findByIdentifier(auth.getName()).orElse(null) : null;
        PaymentReceipt receipt = new PaymentReceipt();
        receipt.setReceiptNo("RCPT-" + LocalDate.now().getYear() + "-" + String.format("%03d", receiptRepo.count() + 1));
        receipt.setInvoiceId(inv.getInvoiceId());
        receipt.setInvoiceNo(inv.getInvoiceNo());
        receipt.setCustomerName(inv.getCustomerName());
        receipt.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        receipt.setPaymentMethod(method != null && !method.isBlank() ? method.toUpperCase() : "NEFT");
        receipt.setReferenceNo(refNo);
        receipt.setPaymentDate(LocalDate.now());
        receipt.setRemarks(remarks);
        receipt.setReceivedBy(actor != null ? actor.getUserName() : "Accounts");
        PaymentReceipt savedReceipt = receiptRepo.save(receipt);

        BigDecimal newPaid = (inv.getPaidAmount() != null ? inv.getPaidAmount() : BigDecimal.ZERO).add(amount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newBalance = inv.getGrandTotal().subtract(newPaid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        inv.setPaidAmount(newPaid);
        inv.setBalanceAmount(newBalance);
        if (newBalance.compareTo(BigDecimal.ZERO) <= 0) {
            inv.setStatus("PAID");
            inv.setPaidAt(LocalDateTime.now());
        } else {
            inv.setStatus("PARTIAL");
        }
        inv.setUpdatedAt(LocalDateTime.now());
        invoiceRepo.save(inv);

        auditLogService.log(auth, "FINANCE", "PAYMENT_RECEIPT", "PaymentReceipt", savedReceipt.getReceiptNo(),
                "Received $" + savedReceipt.getAmount() + " against " + inv.getInvoiceNo() + " (" + savedReceipt.getPaymentMethod() + ")");
        return savedReceipt;
    }

    public List<PaymentReceipt> listReceipts() {
        return receiptRepo.findAllByOrderByReceiptIdDesc();
    }

    @Transactional
    public CreditNote issueCreditNote(Long invoiceId, String customerName, BigDecimal amount, String reason, Authentication auth) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Credit note amount must be greater than 0");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Credit note reason is required");
        }
        DepotInvoice inv = invoiceId != null ? getById(invoiceId) : null;
        AppUser actor = auth != null && auth.getName() != null ? userRepo.findByIdentifier(auth.getName()).orElse(null) : null;

        CreditNote cn = new CreditNote();
        cn.setCreditNoteNo("CN-" + LocalDate.now().getYear() + "-" + String.format("%03d", creditNoteRepo.count() + 1));
        cn.setInvoiceId(inv != null ? inv.getInvoiceId() : null);
        cn.setInvoiceNo(inv != null ? inv.getInvoiceNo() : null);
        cn.setCustomerName(inv != null ? inv.getCustomerName() : customerName);
        cn.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        cn.setReason(reason.trim());
        cn.setStatus(inv != null ? "APPLIED" : "ISSUED");
        cn.setIssuedBy(actor != null ? actor.getUserName() : "Accounts");
        CreditNote saved = creditNoteRepo.save(cn);

        if (inv != null) {
            BigDecimal newPaid = (inv.getPaidAmount() != null ? inv.getPaidAmount() : BigDecimal.ZERO).add(amount);
            BigDecimal newBal = inv.getGrandTotal().subtract(newPaid).max(BigDecimal.ZERO);
            inv.setPaidAmount(newPaid);
            inv.setBalanceAmount(newBal);
            if (newBal.compareTo(BigDecimal.ZERO) <= 0) {
                inv.setStatus("PAID");
                inv.setPaidAt(LocalDateTime.now());
            }
            invoiceRepo.save(inv);
        }

        auditLogService.log(auth, "FINANCE", "CREDIT_NOTE", "CreditNote", saved.getCreditNoteNo(),
                "Issued Credit Note " + saved.getCreditNoteNo() + " ($" + saved.getAmount() + ") for " + saved.getCustomerName());
        return saved;
    }

    public List<CreditNote> listCreditNotes() {
        return creditNoteRepo.findAllByOrderByCreditNoteIdDesc();
    }

    public Map<String, Object> previewStorageCalculation(Long gateInId, Integer freeDaysOverride) {
        DepotGateIn g = gateInRepo.findById(gateInId)
                .orElseThrow(() -> new EntityNotFoundException("Container not found: " + gateInId));
        int defaultFree = Integer.parseInt(settingRepo.findById("DEFAULT_FREE_DAYS").map(SystemSetting::getSettingValue).orElse("5"));
        int freeDays = freeDaysOverride != null ? freeDaysOverride : defaultFree;
        long dwellDays = g.getDgiDate() != null ? Math.max(0, ChronoUnit.DAYS.between(g.getDgiDate(), LocalDate.now())) : 0;
        long chargeableDays = Math.max(0, dwellDays - freeDays);

        String size = g.getDgiConSizeCode() != null ? g.getDgiConSizeCode() : "20GP";
        String rateKey = size.startsWith("45") ? "STORAGE_RATE_45FT" : (size.startsWith("40") ? "STORAGE_RATE_40FT" : "STORAGE_RATE_20FT");
        BigDecimal dailyRate = new BigDecimal(settingRepo.findById(rateKey).map(SystemSetting::getSettingValue).orElse("12.00"));
        BigDecimal storageAmount = dailyRate.multiply(BigDecimal.valueOf(chargeableDays)).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("gateInId", g.getDgiId());
        result.put("containerNumber", g.getDgiConNumber());
        result.put("sizeType", size);
        result.put("customerName", g.getDgiCustomerName());
        result.put("inDate", g.getDgiDate() != null ? g.getDgiDate().toString() : "");
        result.put("dwellDays", dwellDays);
        result.put("freeDays", freeDays);
        result.put("chargeableDays", chargeableDays);
        result.put("dailyRate", dailyRate);
        result.put("storageAmount", storageAmount);
        return result;
    }

    @Transactional
    public DepotInvoice generateStorageInvoice(Long gateInId, Integer freeDaysOverride, Authentication auth) {
        Map<String, Object> calc = financeV103Service.calculateProgressiveStorage(gateInId, freeDaysOverride, null);
        DepotGateIn g = gateInRepo.findById(gateInId).orElseThrow();
        long chargeable = ((Number) calc.get("chargeableDays")).longValue();
        int freeDays = ((Number) calc.get("freeDays")).intValue();
        String cur = String.valueOf(calc.getOrDefault("currency", "INR"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> slabs = (List<Map<String, Object>>) calc.getOrDefault("slabBreakdown", List.of());
        List<InvoiceChargeRequest> lines = new ArrayList<>();
        for (Map<String, Object> s : slabs) {
            lines.add(new InvoiceChargeRequest(
                    "STORAGE",
                    s.get("slabName") + " (Days " + s.get("dayFrom") + "-" + s.get("dayTo") + ")",
                    new BigDecimal(String.valueOf(s.get("days"))),
                    new BigDecimal(String.valueOf(s.get("dailyRate"))),
                    String.valueOf(s.getOrDefault("currency", cur)),
                    new BigDecimal(String.valueOf(s.get("amount")))
            ));
        }
        if (lines.isEmpty()) {
            lines.add(new InvoiceChargeRequest("STORAGE", "Yard Storage within Free Days (" + freeDays + " free)", BigDecimal.ONE, BigDecimal.ZERO, cur, BigDecimal.ZERO));
        }

        InvoiceRequest req = new InvoiceRequest(
                null,
                null,
                "Storage",
                g.getDgiDpId(),
                g.getDgiDepotName(),
                LocalDate.now().toString(),
                "12:00",
                g.getDgiBkgNumber(),
                null,
                g.getDgiCustomerName(),
                null,
                "30 Days",
                null,
                g.getDgiEirNumber(),
                g.getDgiConNumber(),
                g.getDgiConSizeCode(),
                g.getDgiConSizeCode(),
                "Empty",
                g.getDgiSealNo(),
                g.getDgiVehicleNo(),
                g.getDgiTransporter(),
                g.getDgiDmgStatusCode(),
                BigDecimal.ZERO,
                "FINALIZED",
                "Progressive storage billing: " + calc.get("dwellDays") + " dwell days (" + freeDays + " free, " + chargeable + " chargeable)",
                lines
        );
        DepotInvoice saved = saveInvoice(req, auth);
        saved.setFreeDays(freeDays);
        saved.setChargeableDays((int) chargeable);
        return invoiceRepo.save(saved);
    }

    public List<DepotInvoice> listOutstanding() {
        return invoiceRepo.findAllByOrderByInvoiceIdDesc().stream()
                .filter(i -> !"PAID".equalsIgnoreCase(i.getStatus()) && !"CANCELLED".equalsIgnoreCase(i.getStatus()))
                .toList();
    }

    public Map<String, Object> getCustomerStatement(String customerName) {
        List<DepotInvoice> invoices = invoiceRepo.findAllByOrderByInvoiceIdDesc().stream()
                .filter(i -> customerName == null || customerName.isBlank() || i.getCustomerName().equalsIgnoreCase(customerName))
                .toList();
        List<PaymentReceipt> receipts = (customerName == null || customerName.isBlank())
                ? receiptRepo.findAllByOrderByReceiptIdDesc()
                : receiptRepo.findByCustomerNameIgnoreCaseOrderByReceiptIdDesc(customerName);
        List<CreditNote> creditNotes = (customerName == null || customerName.isBlank())
                ? creditNoteRepo.findAllByOrderByCreditNoteIdDesc()
                : creditNoteRepo.findByCustomerNameIgnoreCaseOrderByCreditNoteIdDesc(customerName);

        BigDecimal totalBilled = invoices.stream().map(DepotInvoice::getGrandTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPaid = receipts.stream().map(PaymentReceipt::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCredits = creditNotes.stream().map(CreditNote::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = invoices.stream().map(DepotInvoice::getBalanceAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> statement = new LinkedHashMap<>();
        statement.put("customerName", customerName != null && !customerName.isBlank() ? customerName : "All Customers");
        statement.put("totalBilled", totalBilled);
        statement.put("totalPaid", totalPaid);
        statement.put("totalCredits", totalCredits);
        statement.put("outstandingBalance", outstanding);
        statement.put("invoices", invoices);
        statement.put("receipts", receipts);
        statement.put("creditNotes", creditNotes);
        return statement;
    }

    @Transactional
    public void deleteInvoice(Long id, Authentication auth) {
        DepotInvoice inv = getById(id);
        if (!"DRAFT".equalsIgnoreCase(inv.getStatus())) {
            throw new IllegalStateException("Only DRAFT invoices can be deleted. Use Cancel Invoice with reason for " + inv.getStatus() + " invoices.");
        }
        auditLogService.log(auth, "FINANCE", "DELETE_INVOICE", "DepotInvoice", inv.getInvoiceNo(),
                "Deleted draft invoice " + inv.getInvoiceNo());
        invoiceRepo.delete(inv);
    }

    private int parseCreditDays(String creditTerm) {
        if (creditTerm == null || creditTerm.isBlank()) return 30;
        String u = creditTerm.toUpperCase();
        if (u.contains("CASH") || u.contains("ADVANCE")) return 0;
        String digits = u.replaceAll("[^0-9]", "");
        if (!digits.isBlank()) {
            try { return Integer.parseInt(digits); } catch (NumberFormatException ignored) {}
        }
        return 30;
    }
}
