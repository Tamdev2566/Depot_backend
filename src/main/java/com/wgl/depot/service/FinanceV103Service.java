package com.wgl.depot.service;

import com.wgl.depot.dto.V103DepotDtos.*;
import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class FinanceV103Service {

    public static final List<String> INVOICE_TYPES = List.of(
            "Gate-In", "Gate-Out", "Lift-On", "Lift-Off", "Handling",
            "Repair", "Cleaning", "Storage", "Reefer", "Additional-Service"
    );

    private final DepotInvoiceRepository invoiceRepo;
    private final StorageTariffRepository storageTariffRepo;
    private final CurrencyMasterRepository currencyRepo;
    private final PaymentReceiptRepository receiptRepo;
    private final PaymentAllocationRepository allocRepo;
    private final CreditNoteRepository creditNoteRepo;
    private final DebitNoteRepository debitNoteRepo;
    private final DepotGateInRepository gateInRepo;
    private final DepotGateOutRepository gateOutRepo;
    private final RbacService rbacService;
    private final AuditLogService auditLogService;

    public FinanceV103Service(
            DepotInvoiceRepository invoiceRepo,
            StorageTariffRepository storageTariffRepo,
            CurrencyMasterRepository currencyRepo,
            PaymentReceiptRepository receiptRepo,
            PaymentAllocationRepository allocRepo,
            CreditNoteRepository creditNoteRepo,
            DebitNoteRepository debitNoteRepo,
            DepotGateInRepository gateInRepo,
            DepotGateOutRepository gateOutRepo,
            RbacService rbacService,
            AuditLogService auditLogService
    ) {
        this.invoiceRepo = invoiceRepo;
        this.storageTariffRepo = storageTariffRepo;
        this.currencyRepo = currencyRepo;
        this.receiptRepo = receiptRepo;
        this.allocRepo = allocRepo;
        this.creditNoteRepo = creditNoteRepo;
        this.debitNoteRepo = debitNoteRepo;
        this.gateInRepo = gateInRepo;
        this.gateOutRepo = gateOutRepo;
        this.rbacService = rbacService;
        this.auditLogService = auditLogService;
    }

    public List<StorageTariff> listStorageTariffs() {
        return storageTariffRepo.findAllByOrderByTariffIdAsc();
    }

    @Transactional
    public StorageTariff saveStorageTariff(StorageTariff req, Authentication auth) {
        rbacService.require(auth, "masters", "FULL", "LIMITED");
        if (req.getDayFrom() == null || req.getDayFrom() < 1) throw new IllegalArgumentException("Day From must be >= 1");
        if (req.getDayTo() != null && req.getDayTo() < req.getDayFrom()) throw new IllegalArgumentException("Day To cannot be less than Day From");
        if (req.getDailyRate() == null || req.getDailyRate().compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Daily rate must be >= 0");

        // Overlap validation for matching customer/line/size/type
        for (StorageTariff ex : storageTariffRepo.findByIsActiveTrueOrderByDayFromAsc()) {
            if (req.getTariffId() != null && req.getTariffId().equals(ex.getTariffId())) continue;
            if (!Objects.equals(safeUpper(req.getCustomerName()), safeUpper(ex.getCustomerName()))) continue;
            if (!Objects.equals(safeUpper(req.getShippingLine()), safeUpper(ex.getShippingLine()))) continue;
            if (!Objects.equals(safeUpper(req.getContainerSize()), safeUpper(ex.getContainerSize()))) continue;
            int exTo = ex.getDayTo() != null ? ex.getDayTo() : Integer.MAX_VALUE;
            int reqTo = req.getDayTo() != null ? req.getDayTo() : Integer.MAX_VALUE;
            if (req.getDayFrom() <= exTo && ex.getDayFrom() <= reqTo) {
                throw new IllegalStateException("Overlapping storage slab period with existing tariff: " + ex.getTariffName());
            }
        }

        StorageTariff entity = req.getTariffId() != null
                ? storageTariffRepo.findById(req.getTariffId()).orElse(new StorageTariff())
                : new StorageTariff();
        entity.setTariffName(req.getTariffName());
        entity.setCustomerName(req.getCustomerName());
        entity.setShippingLine(req.getShippingLine());
        entity.setContainerSize(req.getContainerSize() != null ? req.getContainerSize().toUpperCase() : "ALL");
        entity.setContainerType(req.getContainerType() != null ? req.getContainerType().toUpperCase() : "ALL");
        entity.setFreeDays(req.getFreeDays() != null ? req.getFreeDays() : 5);
        entity.setDayFrom(req.getDayFrom());
        entity.setDayTo(req.getDayTo());
        entity.setDailyRate(req.getDailyRate());
        entity.setCurrency(req.getCurrency() != null ? req.getCurrency() : "INR");
        entity.setEffectiveFrom(req.getEffectiveFrom() != null ? req.getEffectiveFrom() : LocalDate.now());
        entity.setEffectiveTo(req.getEffectiveTo());
        entity.setIncludeGateInDay(req.isIncludeGateInDay());
        entity.setIncludeGateOutDay(req.isIncludeGateOutDay());
        entity.setExcludeWeekends(req.isExcludeWeekends());
        entity.setActive(req.isActive());

        StorageTariff saved = storageTariffRepo.save(entity);
        auditLogService.log(auth, "MASTERS", "SAVE_STORAGE_TARIFF", "StorageTariff", String.valueOf(saved.getTariffId()),
                "Saved storage tariff slab " + saved.getTariffName());
        return saved;
    }

    /**
     * Progressive slab calculation e.g. Days 1-5 Free, 6-10 INR 100, 11-20 INR 150, 21+ INR 200.
     */
    public Map<String, Object> calculateProgressiveStorage(Long gateInId, Integer overrideFreeDays, LocalDate asOfDate) {
        DepotGateIn g = gateInRepo.findById(gateInId)
                .orElseThrow(() -> new EntityNotFoundException("Container Gate-In not found: " + gateInId));

        LocalDate inDate = g.getDgiDate() != null ? g.getDgiDate() : LocalDate.now();
        LocalDate endDate = asOfDate != null ? asOfDate
                : gateOutRepo.findFirstByGateInIdOrderByDgoIdDesc(gateInId)
                .map(go -> go.getDgoOutDateTime().toLocalDate())
                .orElse(LocalDate.now());

        String normSize = YardService.normalizeContainerSize(g.getContainerSize(), g.getDgiConSizeCode());
        List<StorageTariff> allSlabs = storageTariffRepo.findByIsActiveTrueOrderByDayFromAsc();

        // Pick best matching contract slabs (Customer > Line > Size > Generic ALL)
        List<StorageTariff> slabs = allSlabs.stream()
                .filter(s -> s.getCustomerName() == null || s.getCustomerName().isBlank() || s.getCustomerName().equalsIgnoreCase(g.getDgiCustomerName()))
                .filter(s -> s.getShippingLine() == null || s.getShippingLine().isBlank() || s.getShippingLine().equalsIgnoreCase(g.getDgiLineName()))
                .filter(s -> "ALL".equalsIgnoreCase(s.getContainerSize()) || normSize.equalsIgnoreCase(s.getContainerSize()))
                .sorted(Comparator
                        .comparingInt((StorageTariff s) -> (s.getCustomerName() != null && !s.getCustomerName().isBlank()) ? 0 : 1)
                        .thenComparingInt(s -> (s.getShippingLine() != null && !s.getShippingLine().isBlank()) ? 0 : 1)
                        .thenComparingInt(s -> !"ALL".equalsIgnoreCase(s.getContainerSize()) ? 0 : 1)
                        .thenComparing(StorageTariff::getDayFrom))
                .toList();

        boolean includeIn = slabs.isEmpty() || slabs.get(0).isIncludeGateInDay();
        boolean excludeWknd = !slabs.isEmpty() && slabs.get(0).isExcludeWeekends();
        int freeDays = overrideFreeDays != null ? overrideFreeDays : (!slabs.isEmpty() ? slabs.get(0).getFreeDays() : 5);

        int dwellDays = countBillableDays(inDate, endDate, includeIn, excludeWknd);
        int chargeableDays = Math.max(0, dwellDays - freeDays);

        BigDecimal totalCharge = BigDecimal.ZERO;
        List<Map<String, Object>> breakdown = new ArrayList<>();

        if (chargeableDays > 0) {
            for (StorageTariff slab : slabs) {
                int slabStart = Math.max(slab.getDayFrom(), freeDays + 1);
                int slabEnd = slab.getDayTo() != null ? Math.min(slab.getDayTo(), dwellDays) : dwellDays;
                if (slabEnd >= slabStart) {
                    int daysInSlab = (slabEnd - slabStart) + 1;
                    BigDecimal slabAmt = slab.getDailyRate().multiply(BigDecimal.valueOf(daysInSlab)).setScale(2, RoundingMode.HALF_UP);
                    totalCharge = totalCharge.add(slabAmt);
                    Map<String, Object> b = new LinkedHashMap<>();
                    b.put("slabName", slab.getTariffName());
                    b.put("dayFrom", slabStart);
                    b.put("dayTo", slabEnd);
                    b.put("days", daysInSlab);
                    b.put("dailyRate", slab.getDailyRate());
                    b.put("amount", slabAmt);
                    b.put("currency", slab.getCurrency());
                    breakdown.add(b);
                }
            }
            if (breakdown.isEmpty()) {
                // Fallback flat daily rate if custom slabs missing
                BigDecimal fallbackRate = normSize.startsWith("40") ? new BigDecimal("200") : (normSize.startsWith("45") ? new BigDecimal("225") : new BigDecimal("100"));
                totalCharge = fallbackRate.multiply(BigDecimal.valueOf(chargeableDays));
                breakdown.add(Map.of("slabName", "Default Storage Rate", "dayFrom", freeDays + 1, "dayTo", dwellDays, "days", chargeableDays, "dailyRate", fallbackRate, "amount", totalCharge, "currency", "INR"));
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("gateInId", g.getDgiId());
        out.put("containerNumber", g.getDgiConNumber());
        out.put("sizeType", g.getDgiConSizeCode());
        out.put("inDate", inDate.toString());
        out.put("asOfDate", endDate.toString());
        out.put("dwellDays", dwellDays);
        out.put("freeDays", freeDays);
        out.put("chargeableDays", chargeableDays);
        out.put("currency", !slabs.isEmpty() ? slabs.get(0).getCurrency() : "INR");
        out.put("subtotal", totalCharge.setScale(2, RoundingMode.HALF_UP));
        out.put("slabBreakdown", breakdown);
        return out;
    }

    private int countBillableDays(LocalDate start, LocalDate end, boolean includeStart, boolean excludeWeekends) {
        if (end.isBefore(start)) return 0;
        LocalDate cur = includeStart ? start : start.plusDays(1);
        int count = 0;
        while (!cur.isAfter(end)) {
            if (!excludeWeekends || (cur.getDayOfWeek() != DayOfWeek.SATURDAY && cur.getDayOfWeek() != DayOfWeek.SUNDAY)) {
                count++;
            }
            cur = cur.plusDays(1);
        }
        return Math.max(1, count);
    }

    @Transactional
    public DepotInvoice finalizeInvoice(Long invoiceId, Authentication auth) {
        rbacService.requireAction(auth, "invoice", "APPROVE");
        DepotInvoice inv = invoiceRepo.findById(invoiceId)
                .orElseThrow(() -> new EntityNotFoundException("Invoice not found"));
        if ("CANCELLED".equalsIgnoreCase(inv.getStatus())) throw new IllegalStateException("Cannot finalize a cancelled invoice");
        inv.setStatus("FINALIZED");
        inv.setFinalizedBy(auth != null ? auth.getName() : "Accounts");
        inv.setFinalizedAt(LocalDateTime.now());
        if (inv.getAmountInWords() == null || inv.getAmountInWords().isBlank()) {
            inv.setAmountInWords(convertAmountToWords(inv.getGrandTotal(), inv.getCurrency()));
        }
        DepotInvoice saved = invoiceRepo.save(inv);
        auditLogService.log(auth, "FINANCE", "FINALIZE_INVOICE", "DepotInvoice", saved.getInvoiceNo(),
                "Finalized invoice " + saved.getInvoiceNo());
        return saved;
    }

    @Transactional
    public DepotInvoice cancelInvoiceWithReason(Long invoiceId, String reason, Authentication auth) {
        rbacService.requireAction(auth, "invoice", "CANCEL");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Cancellation reason is mandatory");
        DepotInvoice inv = invoiceRepo.findById(invoiceId)
                .orElseThrow(() -> new EntityNotFoundException("Invoice not found"));
        if ("PAID".equalsIgnoreCase(inv.getStatus()) || "PARTIALLY_PAID".equalsIgnoreCase(inv.getStatus())) {
            throw new IllegalStateException("Cannot cancel invoice with payments recorded; issue a Credit Note instead");
        }
        if ("CANCELLED".equalsIgnoreCase(inv.getStatus())) throw new IllegalStateException("Invoice is already cancelled");

        String prevStatus = inv.getStatus();
        inv.setStatus("CANCELLED");
        inv.setCancelReason(reason.trim());
        inv.setCancelledBy(auth != null ? auth.getName() : "Accounts");
        inv.setCancelledAt(LocalDateTime.now());
        inv.setUpdatedAt(LocalDateTime.now());
        DepotInvoice saved = invoiceRepo.save(inv);

        auditLogService.logDetailed(auth, inv.getDepotName(), "FINANCE", "CANCEL_INVOICE", "DepotInvoice",
                saved.getInvoiceNo(), prevStatus, "CANCELLED", reason.trim(), null, "SUCCESS",
                "Cancelled invoice " + saved.getInvoiceNo() + " (" + reason.trim() + ")");
        return saved;
    }

    @Transactional
    public Map<String, Object> recordAllocatedPayment(MultiPaymentRequest req, Authentication auth) {
        rbacService.require(auth, "invoice", "FULL");
        if (req.customerName() == null || req.customerName().isBlank()) throw new IllegalArgumentException("Customer name is required");
        if (req.totalAmount() == null || req.totalAmount().compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Payment amount must be positive");

        PaymentReceipt receipt = new PaymentReceipt();
        receipt.setReceiptNo("RCPT-" + LocalDate.now().getYear() + "-" + String.format("%05d", System.currentTimeMillis() % 100000));
        receipt.setCustomerName(req.customerName().trim());
        receipt.setAmount(req.totalAmount().setScale(2, RoundingMode.HALF_UP));
        receipt.setCurrency(req.currency() != null ? req.currency() : "INR");
        receipt.setPaymentMethod(req.paymentMethod() != null ? req.paymentMethod() : "NEFT");
        receipt.setReferenceNo(req.referenceNo());
        receipt.setRemarks(req.remarks());
        receipt.setPaymentDate(LocalDate.now());
        receipt.setReceivedBy(auth != null ? auth.getName() : "Accounts");

        BigDecimal allocatedSum = BigDecimal.ZERO;
        Long primaryInvId = 0L;
        String primaryInvNo = "ADVANCE";
        if (req.allocations() != null && !req.allocations().isEmpty()) {
            for (PaymentInvoiceAllocationItem item : req.allocations()) {
                allocatedSum = allocatedSum.add(item.amount());
                primaryInvId = item.invoiceId();
            }
        }
        if (allocatedSum.compareTo(req.totalAmount()) > 0) {
            throw new IllegalArgumentException("Total allocated amount exceeds receipt amount");
        }

        if (primaryInvId > 0) {
            DepotInvoice first = invoiceRepo.findById(primaryInvId).orElse(null);
            if (first != null) primaryInvNo = first.getInvoiceNo();
        }
        receipt.setInvoiceId(primaryInvId);
        receipt.setInvoiceNo(primaryInvNo);
        receipt.setUnallocatedAmount(req.totalAmount().subtract(allocatedSum).max(BigDecimal.ZERO));
        PaymentReceipt savedReceipt = receiptRepo.save(receipt);

        List<PaymentAllocation> savedAllocs = new ArrayList<>();
        if (req.allocations() != null) {
            for (PaymentInvoiceAllocationItem item : req.allocations()) {
                if (item.amount() == null || item.amount().compareTo(BigDecimal.ZERO) <= 0) continue;
                DepotInvoice inv = invoiceRepo.findById(item.invoiceId())
                        .orElseThrow(() -> new EntityNotFoundException("Invoice not found: " + item.invoiceId()));
                if ("CANCELLED".equalsIgnoreCase(inv.getStatus())) {
                    throw new IllegalStateException("Cannot allocate payment to cancelled invoice " + inv.getInvoiceNo());
                }
                BigDecimal currentBal = inv.getBalanceAmount() != null ? inv.getBalanceAmount() : inv.getGrandTotal();
                BigDecimal applyAmt = item.amount().min(currentBal);

                PaymentAllocation pa = new PaymentAllocation();
                pa.setReceiptId(savedReceipt.getReceiptId());
                pa.setInvoiceId(inv.getInvoiceId());
                pa.setAllocatedAmount(applyAmt);
                pa.setAdvance(Boolean.TRUE.equals(req.isAdvance()));
                savedAllocs.add(allocRepo.save(pa));

                BigDecimal newPaid = (inv.getPaidAmount() != null ? inv.getPaidAmount() : BigDecimal.ZERO).add(applyAmt);
                BigDecimal newBal = inv.getGrandTotal().subtract(newPaid).max(BigDecimal.ZERO);
                inv.setPaidAmount(newPaid);
                inv.setBalanceAmount(newBal);
                if (newBal.compareTo(BigDecimal.ZERO) <= 0) {
                    inv.setStatus("PAID");
                    inv.setPaidAt(LocalDateTime.now());
                } else {
                    inv.setStatus("PARTIALLY_PAID");
                }
                invoiceRepo.save(inv);
            }
        }

        auditLogService.log(auth, "FINANCE", "RECORD_ALLOCATED_PAYMENT", "PaymentReceipt", savedReceipt.getReceiptNo(),
                "Recorded receipt " + savedReceipt.getReceiptNo() + " of " + savedReceipt.getAmount() + " " + savedReceipt.getCurrency());
        return Map.of("receipt", savedReceipt, "allocations", savedAllocs);
    }

    public List<DebitNote> listDebitNotes() {
        return debitNoteRepo.findAllByOrderByDebitNoteIdDesc();
    }

    @Transactional
    public DebitNote issueDebitNote(Long invoiceId, String customerName, BigDecimal amount, String currency, String reason, Authentication auth) {
        rbacService.require(auth, "invoice", "FULL");
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Debit note amount must be positive");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Debit note reason is mandatory");

        DepotInvoice inv = invoiceId != null ? invoiceRepo.findById(invoiceId).orElse(null) : null;
        DebitNote dn = new DebitNote();
        dn.setDebitNoteNo("DN-" + LocalDate.now().getYear() + "-" + String.format("%05d", System.currentTimeMillis() % 100000));
        dn.setInvoiceId(inv != null ? inv.getInvoiceId() : null);
        dn.setInvoiceNo(inv != null ? inv.getInvoiceNo() : null);
        dn.setCustomerName(inv != null ? inv.getCustomerName() : customerName);
        dn.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        dn.setCurrency(currency != null ? currency : (inv != null ? inv.getCurrency() : "INR"));
        dn.setReason(reason.trim());
        dn.setIssuedBy(auth != null ? auth.getName() : "Accounts");
        DebitNote saved = debitNoteRepo.save(dn);

        if (inv != null && !"CANCELLED".equalsIgnoreCase(inv.getStatus())) {
            inv.setGrandTotal(inv.getGrandTotal().add(saved.getAmount()));
            inv.setBalanceAmount(inv.getBalanceAmount().add(saved.getAmount()));
            if ("PAID".equalsIgnoreCase(inv.getStatus())) inv.setStatus("PARTIALLY_PAID");
            invoiceRepo.save(inv);
        }

        auditLogService.log(auth, "FINANCE", "ISSUE_DEBIT_NOTE", "DebitNote", saved.getDebitNoteNo(),
                "Issued debit note " + saved.getDebitNoteNo() + " for " + saved.getAmount());
        return saved;
    }

    public Map<String, Object> getCustomerFullLedger(String customerName) {
        String match = customerName != null ? customerName.trim() : "";
        List<DepotInvoice> invs = invoiceRepo.findAllByOrderByInvoiceIdDesc().stream()
                .filter(i -> match.isBlank() || match.equalsIgnoreCase(i.getCustomerName()))
                .toList();
        List<PaymentReceipt> rcpts = receiptRepo.findAllByOrderByReceiptIdDesc().stream()
                .filter(r -> match.isBlank() || match.equalsIgnoreCase(r.getCustomerName()))
                .toList();
        List<CreditNote> credits = creditNoteRepo.findAllByOrderByCreditNoteIdDesc().stream()
                .filter(c -> match.isBlank() || match.equalsIgnoreCase(c.getCustomerName()))
                .toList();
        List<DebitNote> debits = debitNoteRepo.findAllByOrderByDebitNoteIdDesc().stream()
                .filter(d -> match.isBlank() || match.equalsIgnoreCase(d.getCustomerName()))
                .toList();

        BigDecimal totalInvoiced = invs.stream().filter(i -> !"CANCELLED".equalsIgnoreCase(i.getStatus()))
                .map(DepotInvoice::getGrandTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPaid = rcpts.stream().map(PaymentReceipt::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCredits = credits.stream().map(CreditNote::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDebits = debits.stream().map(DebitNote::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("customerName", match.isBlank() ? "ALL CUSTOMERS" : match);
        out.put("totalInvoiced", totalInvoiced);
        out.put("totalDebitNotes", totalDebits);
        out.put("totalPaid", totalPaid);
        out.put("totalCreditNotes", totalCredits);
        out.put("netOutstanding", totalInvoiced.add(totalDebits).subtract(totalPaid).subtract(totalCredits).max(BigDecimal.ZERO));
        out.put("invoices", invs);
        out.put("receipts", rcpts);
        out.put("creditNotes", credits);
        out.put("debitNotes", debits);
        return out;
    }

    public List<CurrencyMaster> listCurrencies() {
        return currencyRepo.findAllByOrderByCurrencyCodeAsc();
    }

    public static String convertAmountToWords(BigDecimal amount, String currency) {
        if (amount == null) return "Zero";
        long whole = amount.longValue();
        long fraction = amount.remainder(BigDecimal.ONE).movePointRight(2).abs().longValue();
        String curLabel = "USD".equalsIgnoreCase(currency) ? "Dollars" : "Rupees";
        String subLabel = "USD".equalsIgnoreCase(currency) ? "Cents" : "Paise";
        String words = numberToWords(whole) + " " + curLabel;
        if (fraction > 0) words += " and " + numberToWords(fraction) + " " + subLabel;
        return words + " Only";
    }

    private static String numberToWords(long n) {
        if (n == 0) return "Zero";
        final String[] units = {"", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
                "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"};
        final String[] tens = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"};
        if (n < 20) return units[(int) n];
        if (n < 100) return tens[(int) (n / 10)] + (n % 10 != 0 ? " " + units[(int) (n % 10)] : "");
        if (n < 1000) return units[(int) (n / 100)] + " Hundred" + (n % 100 != 0 ? " " + numberToWords(n % 100) : "");
        if (n < 100000) return numberToWords(n / 1000) + " Thousand" + (n % 1000 != 0 ? " " + numberToWords(n % 1000) : "");
        if (n < 10000000) return numberToWords(n / 100000) + " Lakh" + (n % 100000 != 0 ? " " + numberToWords(n % 100000) : "");
        return numberToWords(n / 10000000) + " Crore" + (n % 10000000 != 0 ? " " + numberToWords(n % 10000000) : "");
    }

    private static String safeUpper(String s) {
        return s == null ? "" : s.trim().toUpperCase();
    }
}
