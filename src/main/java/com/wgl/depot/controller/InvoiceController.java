package com.wgl.depot.controller;

import com.wgl.depot.dto.DepotDtos.InvoiceRequest;
import com.wgl.depot.dto.V103DepotDtos.*;
import com.wgl.depot.entity.*;
import com.wgl.depot.service.FinanceV103Service;
import com.wgl.depot.service.InvoiceService;
import com.wgl.depot.service.RbacService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final RbacService rbacService;
    private final FinanceV103Service financeV103Service;

    public InvoiceController(InvoiceService invoiceService, RbacService rbacService, FinanceV103Service financeV103Service) {
        this.invoiceService = invoiceService;
        this.rbacService = rbacService;
        this.financeV103Service = financeV103Service;
    }

    @GetMapping("/api/Invoice/GetNextInvoiceNumber")
    public Map<String, String> getNextInvoiceNumber(Authentication auth) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        return invoiceService.getNextInvoiceNumber();
    }

    @RequestMapping(value = "/api/Invoice/ListInvoices", method = {RequestMethod.GET, RequestMethod.POST})
    public List<DepotInvoice> listInvoices(
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            Authentication auth
    ) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        return invoiceService.listInvoices(mode, status, search);
    }

    @GetMapping("/api/Invoice/GetContainerBillingOptions")
    public List<Map<String, Object>> getContainerBillingOptions(
            @RequestParam(defaultValue = "false") boolean includeGatedOut,
            Authentication auth
    ) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        return invoiceService.listContainerBillingOptions(includeGatedOut);
    }

    @GetMapping("/api/Invoice/GetInvoice/{id}")
    public DepotInvoice getInvoice(@PathVariable Long id, Authentication auth) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        return invoiceService.getById(id);
    }

    @PostMapping("/api/Invoice/SaveInvoice")
    public DepotInvoice saveInvoice(@RequestBody InvoiceRequest req, Authentication auth) {
        rbacService.require(auth, "invoice", "FULL");
        return invoiceService.saveInvoice(req, auth);
    }

    @PostMapping("/api/Invoice/MarkPaid/{id}")
    public DepotInvoice markPaid(@PathVariable Long id, Authentication auth) {
        rbacService.require(auth, "invoice", "FULL");
        return invoiceService.markPaid(id, auth);
    }

    @DeleteMapping("/api/Invoice/DeleteInvoice/{id}")
    public Map<String, Object> deleteInvoice(@PathVariable Long id, Authentication auth) {
        rbacService.requireAction(auth, "invoice", "DELETE_DRAFT");
        DepotInvoice existing = invoiceService.getById(id);
        if (!"DRAFT".equalsIgnoreCase(existing.getStatus())) {
            throw new IllegalStateException("Only DRAFT invoices can be deleted. Use Cancel Invoice with a reason or issue a Credit Note for " + existing.getStatus() + " invoices.");
        }
        invoiceService.deleteInvoice(id, auth);
        return Map.of("success", true, "message", "Draft invoice deleted");
    }

    @PostMapping("/api/Invoice/FinalizeInvoice/{id}")
    public DepotInvoice finalizeInvoice(@PathVariable Long id, Authentication auth) {
        return financeV103Service.finalizeInvoice(id, auth);
    }

    @PostMapping("/api/Invoice/CancelInvoice/{id}")
    public DepotInvoice cancelInvoice(@PathVariable Long id, @RequestBody InvoiceCancelRequest req, Authentication auth) {
        return financeV103Service.cancelInvoiceWithReason(id, req.reason(), auth);
    }

    // --- Finance Extensions: Storage, Payment Receipts, Credit Notes, Outstanding, Statements ---
    @GetMapping("/api/Invoice/PreviewStorage")
    public Map<String, Object> previewStorage(
            @RequestParam Long gateInId,
            @RequestParam(required = false) Integer freeDays,
            @RequestParam(required = false) String asOfDate,
            Authentication auth
    ) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        LocalDate end = asOfDate != null && !asOfDate.isBlank() ? LocalDate.parse(asOfDate.substring(0, 10)) : null;
        return financeV103Service.calculateProgressiveStorage(gateInId, freeDays, end);
    }

    @PostMapping("/api/Invoice/GenerateStorageInvoice")
    public DepotInvoice generateStorageInvoice(@RequestBody Map<String, Object> body, Authentication auth) {
        rbacService.require(auth, "invoice", "FULL");
        Long gateInId = Long.valueOf(String.valueOf(body.get("gateInId")));
        Integer freeDays = body.get("freeDays") != null ? Integer.valueOf(String.valueOf(body.get("freeDays"))) : null;
        return invoiceService.generateStorageInvoice(gateInId, freeDays, auth);
    }

    @GetMapping("/api/Invoice/ListReceipts")
    public List<PaymentReceipt> listReceipts(Authentication auth) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        return invoiceService.listReceipts();
    }

    @PostMapping("/api/Invoice/RecordPayment")
    public PaymentReceipt recordPayment(@RequestBody Map<String, Object> body, Authentication auth) {
        rbacService.require(auth, "invoice", "FULL");
        Long invoiceId = Long.valueOf(String.valueOf(body.get("invoiceId")));
        BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
        String method = body.get("paymentMethod") != null ? String.valueOf(body.get("paymentMethod")) : "NEFT";
        String refNo = body.get("referenceNo") != null ? String.valueOf(body.get("referenceNo")) : "";
        String remarks = body.get("remarks") != null ? String.valueOf(body.get("remarks")) : "";
        return invoiceService.recordPayment(invoiceId, amount, method, refNo, remarks, auth);
    }

    @GetMapping("/api/Invoice/ListCreditNotes")
    public List<CreditNote> listCreditNotes(Authentication auth) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        return invoiceService.listCreditNotes();
    }

    @PostMapping("/api/Invoice/IssueCreditNote")
    public CreditNote issueCreditNote(@RequestBody Map<String, Object> body, Authentication auth) {
        rbacService.require(auth, "invoice", "FULL");
        Long invoiceId = body.get("invoiceId") != null && !String.valueOf(body.get("invoiceId")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("invoiceId"))) : null;
        String customerName = body.get("customerName") != null ? String.valueOf(body.get("customerName")) : "";
        BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
        String reason = body.get("reason") != null ? String.valueOf(body.get("reason")) : "";
        return invoiceService.issueCreditNote(invoiceId, customerName, amount, reason, auth);
    }

    @GetMapping("/api/Invoice/ListOutstanding")
    public List<DepotInvoice> listOutstanding(Authentication auth) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        return invoiceService.listOutstanding();
    }

    @GetMapping("/api/Invoice/CustomerStatement")
    public Map<String, Object> getCustomerStatement(@RequestParam(required = false) String customerName, Authentication auth) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        return financeV103Service.getCustomerFullLedger(customerName);
    }

    @GetMapping("/api/Invoice/ListStorageTariffs")
    public List<StorageTariff> listStorageTariffs(Authentication auth) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        return financeV103Service.listStorageTariffs();
    }

    @PostMapping("/api/Invoice/SaveStorageTariff")
    public StorageTariff saveStorageTariff(@RequestBody StorageTariff req, Authentication auth) {
        return financeV103Service.saveStorageTariff(req, auth);
    }

    @PostMapping("/api/Invoice/RecordAllocatedPayment")
    public Map<String, Object> recordAllocatedPayment(@RequestBody MultiPaymentRequest req, Authentication auth) {
        return financeV103Service.recordAllocatedPayment(req, auth);
    }

    @GetMapping("/api/Invoice/ListDebitNotes")
    public List<DebitNote> listDebitNotes(Authentication auth) {
        rbacService.require(auth, "invoice", "FULL", "VIEW");
        return financeV103Service.listDebitNotes();
    }

    @PostMapping("/api/Invoice/IssueDebitNote")
    public DebitNote issueDebitNote(@RequestBody Map<String, Object> body, Authentication auth) {
        Long invoiceId = body.get("invoiceId") != null && !String.valueOf(body.get("invoiceId")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("invoiceId"))) : null;
        String customerName = body.get("customerName") != null ? String.valueOf(body.get("customerName")) : "";
        BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
        String currency = body.get("currency") != null ? String.valueOf(body.get("currency")) : "INR";
        String reason = body.get("reason") != null ? String.valueOf(body.get("reason")) : "";
        return financeV103Service.issueDebitNote(invoiceId, customerName, amount, currency, reason, auth);
    }
}
