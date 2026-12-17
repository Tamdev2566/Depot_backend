package com.wgl.depot.controller;

import com.wgl.depot.dto.DepotDtos.*;
import com.wgl.depot.entity.*;
import com.wgl.depot.service.AuditLogService;
import com.wgl.depot.service.MasterService;
import com.wgl.depot.service.RbacService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class MasterController {

    private final MasterService masterService;
    private final RbacService rbacService;
    private final AuditLogService auditLogService;

    public MasterController(MasterService masterService, RbacService rbacService, AuditLogService auditLogService) {
        this.masterService = masterService;
        this.rbacService = rbacService;
        this.auditLogService = auditLogService;
    }

    @RequestMapping(value = "/api/GeneralMaster/ListGeneralMaster", method = {RequestMethod.GET, RequestMethod.POST})
    public List<GeneralMasterDto> listGeneralMaster(
            @RequestParam(value = "GM_REFERENCE_CODE", required = false) String refParam,
            @RequestBody(required = false) GeneralMasterRequest body
    ) {
        String ref = body != null && body.gmReferenceCode() != null ? body.gmReferenceCode() : refParam;
        return masterService.listGeneralMaster(ref);
    }

    @PostMapping("/api/GeneralMaster/SaveGeneralMaster")
    public GeneralMasterDto saveGeneralMaster(@RequestBody GeneralMaster payload, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        GeneralMasterDto saved = masterService.saveGeneralMaster(payload);
        auditLogService.log(auth, "MASTERS", "SAVE_GENERAL_MASTER", "GeneralMaster", saved.gmCode(),
                "Saved General Master " + saved.gmReferenceCode() + "/" + saved.gmCode());
        return saved;
    }

    @DeleteMapping("/api/GeneralMaster/DeleteGeneralMaster/{id}")
    public Map<String, Object> deleteGeneralMaster(@PathVariable Long id, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        masterService.deleteGeneralMaster(id);
        auditLogService.log(auth, "MASTERS", "DELETE_GENERAL_MASTER", "GeneralMaster", String.valueOf(id),
                "Deleted General Master #" + id);
        return Map.of("success", true);
    }

    @RequestMapping(value = "/api/Depot/GetDepot", method = {RequestMethod.GET, RequestMethod.POST})
    public List<DepotMaster> getDepots() {
        return masterService.listDepots();
    }

    @PostMapping("/api/Depot/SaveDepot")
    public DepotMaster saveDepot(@RequestBody DepotMaster depot, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        DepotMaster saved = masterService.saveDepot(depot);
        auditLogService.log(auth, "MASTERS", "SAVE_DEPOT", "DepotMaster", saved.getDepotCode(),
                "Saved Depot " + saved.getDepotName());
        return saved;
    }

    @RequestMapping(value = {"/api/Customer/ListCustomer", "/api/Customer/GetCustomer"}, method = {RequestMethod.GET, RequestMethod.POST})
    public List<CustomerMaster> listCustomers(@RequestParam(required = false) String type) {
        return masterService.listCustomers(type);
    }

    @PostMapping("/api/Customer/SaveCustomer")
    public CustomerMaster saveCustomer(@RequestBody CustomerMaster customer, Authentication auth) {
        rbacService.require(auth, "masters", "FULL", "LIMITED");
        CustomerMaster saved = masterService.saveCustomer(customer);
        auditLogService.log(auth, "MASTERS", "SAVE_CUSTOMER", "CustomerMaster", saved.getCustomerCode(),
                "Saved Customer/Line " + saved.getCustomerName());
        return saved;
    }

    @RequestMapping(value = "/api/Master/GetCarrier", method = {RequestMethod.GET, RequestMethod.POST})
    public List<CustomerMaster> getCarriers() {
        return masterService.listCustomers("LINE");
    }

    @RequestMapping(value = "/api/Charge/GetChargeCode", method = {RequestMethod.GET, RequestMethod.POST})
    public List<ChargeCodeMaster> getChargeCodes() {
        return masterService.listChargeCodes();
    }

    @PostMapping("/api/Charge/SaveChargeCode")
    public ChargeCodeMaster saveChargeCode(@RequestBody ChargeCodeMaster charge, Authentication auth) {
        rbacService.require(auth, "masters", "FULL", "LIMITED");
        ChargeCodeMaster saved = masterService.saveChargeCode(charge);
        auditLogService.log(auth, "MASTERS", "SAVE_CHARGE_CODE", "ChargeCodeMaster", saved.getChargeCode(),
                "Saved Charge Code " + saved.getChargeCode());
        return saved;
    }

    @GetMapping("/api/DepotOnline/GetTransporter")
    public List<TransporterMaster> getTransporters() {
        return masterService.listTransporters();
    }

    @PostMapping("/api/DepotOnline/SaveTransporter")
    public TransporterMaster saveTransporter(@RequestBody TransporterMaster transporter, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        TransporterMaster saved = masterService.saveTransporter(transporter);
        auditLogService.log(auth, "MASTERS", "SAVE_TRANSPORTER", "TransporterMaster", saved.getTransporterCode(),
                "Saved Transporter " + saved.getTransporterName());
        return saved;
    }

    @RequestMapping(value = "/api/DepotOnline/GetComponentMaster", method = {RequestMethod.GET, RequestMethod.POST})
    public List<MnrComponentMaster> getComponents() {
        return masterService.listComponents();
    }

    @RequestMapping(value = "/api/DepotOnline/GetContainerLocation", method = {RequestMethod.GET, RequestMethod.POST})
    public List<MnrLocationMaster> getLocations() {
        return masterService.listLocations();
    }

    @RequestMapping(value = "/api/DepotOnline/GetDamageMaster", method = {RequestMethod.GET, RequestMethod.POST})
    public List<MnrDamageMaster> getDamages() {
        return masterService.listDamages();
    }

    @RequestMapping(value = "/api/DepotOnline/GetRepairMaster", method = {RequestMethod.GET, RequestMethod.POST})
    public List<MnrRepairMaster> getRepairs() {
        return masterService.listRepairs();
    }

    @RequestMapping(value = "/api/DepotOnline/GetTariffMaster", method = {RequestMethod.GET, RequestMethod.POST})
    public List<MnrTariffMaster> getTariffs() {
        return masterService.listTariffs();
    }

    @PostMapping("/api/DepotOnline/SaveTariffMaster")
    public MnrTariffMaster saveTariff(@RequestBody MnrTariffMaster tariff, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        MnrTariffMaster saved = masterService.saveTariff(tariff);
        auditLogService.log(auth, "MASTERS", "SAVE_TARIFF", "MnrTariffMaster", saved.getComponentCode() + "-" + saved.getRepairCode(),
                "Saved MNR Tariff " + saved.getComponentCode() + "/" + saved.getRepairCode());
        return saved;
    }

    @GetMapping("/api/DepotOnline/GetAllMnrMasters")
    public Map<String, Object> getAllMnrMasters() {
        return masterService.getAllMnrMasters();
    }

    // --- Section 13 Enterprise Extended Masters ---
    @GetMapping("/api/Master/GetCompanies")
    public List<CompanyMaster> getCompanies() { return masterService.listCompanies(); }
    @PostMapping("/api/Master/SaveCompany")
    public CompanyMaster saveCompany(@RequestBody CompanyMaster c, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        CompanyMaster saved = masterService.saveCompany(c);
        auditLogService.log(auth, "MASTERS", "SAVE_COMPANY", "CompanyMaster", saved.getCompanyCode(), "Saved Company " + saved.getCompanyName());
        return saved;
    }

    @GetMapping("/api/Master/GetDrivers")
    public List<DriverMaster> getDrivers() { return masterService.listDrivers(); }
    @PostMapping("/api/Master/SaveDriver")
    public DriverMaster saveDriver(@RequestBody DriverMaster d, Authentication auth) {
        rbacService.require(auth, "masters", "FULL", "LIMITED");
        DriverMaster saved = masterService.saveDriver(d);
        auditLogService.log(auth, "MASTERS", "SAVE_DRIVER", "DriverMaster", saved.getDriverCode(), "Saved Driver " + saved.getDriverName());
        return saved;
    }

    @GetMapping("/api/Master/GetVehicles")
    public List<VehicleMaster> getVehicles() { return masterService.listVehicles(); }
    @PostMapping("/api/Master/SaveVehicle")
    public VehicleMaster saveVehicle(@RequestBody VehicleMaster v, Authentication auth) {
        rbacService.require(auth, "masters", "FULL", "LIMITED");
        VehicleMaster saved = masterService.saveVehicle(v);
        auditLogService.log(auth, "MASTERS", "SAVE_VEHICLE", "VehicleMaster", saved.getVehicleNo(), "Saved Vehicle " + saved.getVehicleNo());
        return saved;
    }

    @GetMapping("/api/Master/GetPorts")
    public List<PortMaster> getPorts() { return masterService.listPorts(); }
    @PostMapping("/api/Master/SavePort")
    public PortMaster savePort(@RequestBody PortMaster p, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        PortMaster saved = masterService.savePort(p);
        auditLogService.log(auth, "MASTERS", "SAVE_PORT", "PortMaster", saved.getPortCode(), "Saved Port " + saved.getPortName());
        return saved;
    }

    @GetMapping("/api/Master/GetTaxes")
    public List<TaxMaster> getTaxes() { return masterService.listTaxes(); }
    @PostMapping("/api/Master/SaveTax")
    public TaxMaster saveTax(@RequestBody TaxMaster t, Authentication auth) {
        rbacService.require(auth, "masters", "FULL", "LIMITED");
        TaxMaster saved = masterService.saveTax(t);
        auditLogService.log(auth, "MASTERS", "SAVE_TAX", "TaxMaster", saved.getTaxCode(), "Saved Tax " + saved.getTaxName());
        return saved;
    }

    @GetMapping("/api/Master/GetCurrencies")
    public List<CurrencyMaster> getCurrencies() { return masterService.listCurrencies(); }
    @PostMapping("/api/Master/SaveCurrency")
    public CurrencyMaster saveCurrency(@RequestBody CurrencyMaster c, Authentication auth) {
        rbacService.require(auth, "masters", "FULL", "LIMITED");
        CurrencyMaster saved = masterService.saveCurrency(c);
        auditLogService.log(auth, "MASTERS", "SAVE_CURRENCY", "CurrencyMaster", saved.getCurrencyCode(), "Saved Currency " + saved.getCurrencyCode());
        return saved;
    }

    @GetMapping("/api/Master/GetPaymentTerms")
    public List<PaymentTermsMaster> getPaymentTerms() { return masterService.listPaymentTerms(); }
    @PostMapping("/api/Master/SavePaymentTerm")
    public PaymentTermsMaster savePaymentTerm(@RequestBody PaymentTermsMaster t, Authentication auth) {
        rbacService.require(auth, "masters", "FULL", "LIMITED");
        PaymentTermsMaster saved = masterService.savePaymentTerm(t);
        auditLogService.log(auth, "MASTERS", "SAVE_PAYMENT_TERM", "PaymentTermsMaster", saved.getTermCode(), "Saved Payment Term " + saved.getTermCode());
        return saved;
    }

    @GetMapping("/api/Master/GetHoldReasons")
    public List<HoldReasonMaster> getHoldReasons() { return masterService.listHoldReasons(); }
    @PostMapping("/api/Master/SaveHoldReason")
    public HoldReasonMaster saveHoldReason(@RequestBody HoldReasonMaster h, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        HoldReasonMaster saved = masterService.saveHoldReason(h);
        auditLogService.log(auth, "MASTERS", "SAVE_HOLD_REASON", "HoldReasonMaster", saved.getReasonCode(), "Saved Hold Reason " + saved.getReasonCode());
        return saved;
    }

    @PostMapping("/api/Master/SaveComponent")
    public MnrComponentMaster saveComponent(@RequestBody MnrComponentMaster c, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        return masterService.saveComponent(c);
    }
    @PostMapping("/api/Master/SaveDamage")
    public MnrDamageMaster saveDamage(@RequestBody MnrDamageMaster d, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        return masterService.saveDamage(d);
    }
    @PostMapping("/api/Master/SaveRepair")
    public MnrRepairMaster saveRepair(@RequestBody MnrRepairMaster r, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        return masterService.saveRepair(r);
    }
    @PostMapping("/api/Master/SaveLocation")
    public MnrLocationMaster saveLocation(@RequestBody MnrLocationMaster l, Authentication auth) {
        rbacService.require(auth, "masters", "FULL");
        return masterService.saveLocation(l);
    }
}
