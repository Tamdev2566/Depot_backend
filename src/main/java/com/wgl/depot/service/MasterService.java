package com.wgl.depot.service;

import com.wgl.depot.dto.DepotDtos.GeneralMasterDto;
import com.wgl.depot.entity.*;
import com.wgl.depot.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class MasterService {

    private final GeneralMasterRepository generalMasterRepo;
    private final DepotMasterRepository depotRepo;
    private final CustomerMasterRepository customerRepo;
    private final ChargeCodeMasterRepository chargeRepo;
    private final MnrComponentMasterRepository componentRepo;
    private final MnrLocationMasterRepository locationRepo;
    private final MnrDamageMasterRepository damageRepo;
    private final MnrRepairMasterRepository repairRepo;
    private final MnrTariffMasterRepository tariffRepo;
    private final TransporterMasterRepository transporterRepo;
    private final CompanyMasterRepository companyRepo;
    private final DriverMasterRepository driverRepo;
    private final VehicleMasterRepository vehicleRepo;
    private final PortMasterRepository portRepo;
    private final TaxMasterRepository taxRepo;
    private final CurrencyMasterRepository currencyRepo;
    private final PaymentTermsMasterRepository paymentTermsRepo;
    private final HoldReasonMasterRepository holdReasonRepo;
    private final DepotGateInRepository gateInRepo;

    public MasterService(
            GeneralMasterRepository generalMasterRepo,
            DepotMasterRepository depotRepo,
            CustomerMasterRepository customerRepo,
            ChargeCodeMasterRepository chargeRepo,
            MnrComponentMasterRepository componentRepo,
            MnrLocationMasterRepository locationRepo,
            MnrDamageMasterRepository damageRepo,
            MnrRepairMasterRepository repairRepo,
            MnrTariffMasterRepository tariffRepo,
            TransporterMasterRepository transporterRepo,
            CompanyMasterRepository companyRepo,
            DriverMasterRepository driverRepo,
            VehicleMasterRepository vehicleRepo,
            PortMasterRepository portRepo,
            TaxMasterRepository taxRepo,
            CurrencyMasterRepository currencyRepo,
            PaymentTermsMasterRepository paymentTermsRepo,
            HoldReasonMasterRepository holdReasonRepo,
            DepotGateInRepository gateInRepo
    ) {
        this.generalMasterRepo = generalMasterRepo;
        this.depotRepo = depotRepo;
        this.customerRepo = customerRepo;
        this.chargeRepo = chargeRepo;
        this.componentRepo = componentRepo;
        this.locationRepo = locationRepo;
        this.damageRepo = damageRepo;
        this.repairRepo = repairRepo;
        this.tariffRepo = tariffRepo;
        this.transporterRepo = transporterRepo;
        this.companyRepo = companyRepo;
        this.driverRepo = driverRepo;
        this.vehicleRepo = vehicleRepo;
        this.portRepo = portRepo;
        this.taxRepo = taxRepo;
        this.currencyRepo = currencyRepo;
        this.paymentTermsRepo = paymentTermsRepo;
        this.holdReasonRepo = holdReasonRepo;
        this.gateInRepo = gateInRepo;
    }

    public List<GeneralMasterDto> listGeneralMaster(String referenceCode) {
        List<GeneralMaster> list = (referenceCode == null || referenceCode.isBlank())
                ? generalMasterRepo.findAllByOrderByGmReferenceCodeAscSortOrderAsc()
                : generalMasterRepo.findByGmReferenceCodeAndIsActiveTrueOrderBySortOrderAscGmNameAsc(referenceCode.trim());
        return list.stream().map(this::toDto).toList();
    }

    @Transactional
    public GeneralMasterDto saveGeneralMaster(GeneralMaster payload) {
        GeneralMaster entity = payload.getGmId() != null
                ? generalMasterRepo.findById(payload.getGmId()).orElse(new GeneralMaster())
                : new GeneralMaster();
        entity.setGmReferenceCode(payload.getGmReferenceCode().trim().toUpperCase());
        entity.setGmCode(payload.getGmCode().trim().toUpperCase());
        entity.setGmName(payload.getGmName().trim());
        entity.setGmDescription(payload.getGmDescription());
        entity.setSortOrder(payload.getSortOrder() != null ? payload.getSortOrder() : 0);
        entity.setActive(payload.isActive());
        return toDto(generalMasterRepo.save(entity));
    }

    @Transactional
    public void deleteGeneralMaster(Long id) {
        GeneralMaster gm = generalMasterRepo.findById(id).orElse(null);
        if (gm != null && gateInRepo.findAll().stream().anyMatch(g ->
                gm.getGmCode().equalsIgnoreCase(g.getDgiConSizeCode()) || gm.getGmCode().equalsIgnoreCase(g.getDgiMoveCode()))) {
            gm.setActive(false);
            generalMasterRepo.save(gm);
            return;
        }
        generalMasterRepo.deleteById(id);
    }

    public List<DepotMaster> listDepots() {
        return depotRepo.findByIsActiveTrueOrderByDepotNameAsc();
    }

    @Transactional
    public DepotMaster saveDepot(DepotMaster depot) {
        DepotMaster entity = depot.getDepotId() != null
                ? depotRepo.findById(depot.getDepotId()).orElse(new DepotMaster())
                : new DepotMaster();
        entity.setDepotCode(depot.getDepotCode().trim().toUpperCase());
        entity.setDepotName(depot.getDepotName().trim());
        entity.setAddress(depot.getAddress());
        entity.setCity(depot.getCity());
        entity.setCapacity(depot.getCapacity() != null ? depot.getCapacity() : 250);
        entity.setActive(true);
        return depotRepo.save(entity);
    }

    public List<CustomerMaster> listCustomers(String type) {
        if (type != null && !type.isBlank()) {
            return customerRepo.findByCustomerTypeAndIsActiveTrueOrderByCustomerNameAsc(type.trim().toUpperCase());
        }
        return customerRepo.findByIsActiveTrueOrderByCustomerNameAsc();
    }

    @Transactional
    public CustomerMaster saveCustomer(CustomerMaster customer) {
        CustomerMaster entity = customer.getCustomerId() != null
                ? customerRepo.findById(customer.getCustomerId()).orElse(new CustomerMaster())
                : new CustomerMaster();
        entity.setCustomerCode(customer.getCustomerCode().trim().toUpperCase());
        entity.setCustomerName(customer.getCustomerName().trim());
        entity.setAccountId(customer.getAccountId() != null && !customer.getAccountId().isBlank()
                ? customer.getAccountId()
                : "CUST-" + (1000 + Math.abs(entity.getCustomerCode().hashCode() % 9000)));
        entity.setCustomerType(customer.getCustomerType() != null ? customer.getCustomerType() : "CUSTOMER");
        entity.setCreditTerm(customer.getCreditTerm() != null ? customer.getCreditTerm() : "30 Days");
        entity.setTaxId(customer.getTaxId());
        entity.setEmail(customer.getEmail());
        entity.setPhone(customer.getPhone());
        entity.setAddress(customer.getAddress());
        entity.setActive(true);
        return customerRepo.save(entity);
    }

    public List<ChargeCodeMaster> listChargeCodes() {
        return chargeRepo.findByIsActiveTrueOrderByDescriptionAsc();
    }

    @Transactional
    public ChargeCodeMaster saveChargeCode(ChargeCodeMaster charge) {
        ChargeCodeMaster entity = charge.getChargeId() != null
                ? chargeRepo.findById(charge.getChargeId()).orElse(new ChargeCodeMaster())
                : new ChargeCodeMaster();
        entity.setChargeCode(charge.getChargeCode().trim().toUpperCase());
        entity.setDescription(charge.getDescription().trim());
        entity.setDefaultRate(charge.getDefaultRate());
        entity.setCurrency(charge.getCurrency() != null ? charge.getCurrency() : "USD");
        entity.setApplicableMode(charge.getApplicableMode() != null ? charge.getApplicableMode() : "BOTH");
        entity.setActive(true);
        return chargeRepo.save(entity);
    }

    public List<MnrComponentMaster> listComponents() {
        return componentRepo.findByIsActiveTrueOrderByComponentCodeAsc();
    }

    public List<MnrLocationMaster> listLocations() {
        return locationRepo.findByIsActiveTrueOrderByLocationCodeAsc();
    }

    public List<MnrDamageMaster> listDamages() {
        return damageRepo.findByIsActiveTrueOrderByDamageCodeAsc();
    }

    public List<MnrRepairMaster> listRepairs() {
        return repairRepo.findByIsActiveTrueOrderByRepairCodeAsc();
    }

    public List<MnrTariffMaster> listTariffs() {
        return tariffRepo.findByIsActiveTrueOrderByComponentCodeAscRepairCodeAsc();
    }

    public List<TransporterMaster> listTransporters() {
        return transporterRepo.findByIsActiveTrueOrderByTransporterNameAsc();
    }

    @Transactional
    public TransporterMaster saveTransporter(TransporterMaster payload) {
        TransporterMaster entity = payload.getTransporterId() != null
                ? transporterRepo.findById(payload.getTransporterId()).orElse(new TransporterMaster())
                : new TransporterMaster();
        entity.setTransporterCode(payload.getTransporterCode().trim().toUpperCase());
        entity.setTransporterName(payload.getTransporterName().trim());
        entity.setContactPerson(payload.getContactPerson());
        entity.setPhone(payload.getPhone());
        entity.setFleetSize(payload.getFleetSize() != null ? payload.getFleetSize() : 10);
        entity.setActive(true);
        return transporterRepo.save(entity);
    }

    @Transactional
    public MnrTariffMaster saveTariff(MnrTariffMaster tariff) {
        MnrTariffMaster entity = tariff.getTariffId() != null
                ? tariffRepo.findById(tariff.getTariffId()).orElse(new MnrTariffMaster())
                : tariffRepo.findFirstByComponentCodeAndRepairCodeAndSizeCode(
                        tariff.getComponentCode().trim().toUpperCase(),
                        tariff.getRepairCode().trim().toUpperCase(),
                        tariff.getSizeCode() != null ? tariff.getSizeCode().trim().toUpperCase() : "ALL"
                ).orElse(new MnrTariffMaster());
        entity.setComponentCode(tariff.getComponentCode().trim().toUpperCase());
        entity.setRepairCode(tariff.getRepairCode().trim().toUpperCase());
        entity.setSizeCode(tariff.getSizeCode() != null && !tariff.getSizeCode().isBlank() ? tariff.getSizeCode().trim().toUpperCase() : "ALL");
        entity.setStdMhr(tariff.getStdMhr());
        entity.setLaborCost(tariff.getLaborCost());
        entity.setMaterialCost(tariff.getMaterialCost());
        entity.setDefaultRp(tariff.getDefaultRp() != null ? tariff.getDefaultRp() : "U");
        entity.setActive(true);
        return tariffRepo.save(entity);
    }

    public Map<String, Object> getAllMnrMasters() {
        return Map.of(
                "components", listComponents(),
                "locations", listLocations(),
                "damages", listDamages(),
                "repairs", listRepairs(),
                "tariffs", listTariffs()
        );
    }

    // --- Section 13 Enterprise Extended Masters CRUD & Deactivation ---
    public List<CompanyMaster> listCompanies() { return companyRepo.findAllByOrderByCompanyIdAsc(); }
    @Transactional
    public CompanyMaster saveCompany(CompanyMaster c) {
        CompanyMaster entity = c.getCompanyId() != null ? companyRepo.findById(c.getCompanyId()).orElse(new CompanyMaster())
                : companyRepo.findByCompanyCodeIgnoreCase(c.getCompanyCode().trim()).orElse(new CompanyMaster());
        entity.setCompanyCode(c.getCompanyCode().trim().toUpperCase());
        entity.setCompanyName(c.getCompanyName().trim());
        entity.setGstin(c.getGstin());
        entity.setPan(c.getPan());
        entity.setEmail(c.getEmail());
        entity.setPhone(c.getPhone());
        entity.setAddress(c.getAddress());
        entity.setBaseCurrency(c.getBaseCurrency() != null ? c.getBaseCurrency() : "INR");
        entity.setTimezone(c.getTimezone() != null ? c.getTimezone() : "Asia/Kolkata");
        entity.setActive(c.isActive());
        return companyRepo.save(entity);
    }

    public List<DriverMaster> listDrivers() { return driverRepo.findAllByOrderByDriverNameAsc(); }
    @Transactional
    public DriverMaster saveDriver(DriverMaster d) {
        DriverMaster entity = d.getDriverId() != null ? driverRepo.findById(d.getDriverId()).orElse(new DriverMaster())
                : driverRepo.findByDriverCodeIgnoreCase(d.getDriverCode().trim()).orElse(new DriverMaster());
        entity.setDriverCode(d.getDriverCode().trim().toUpperCase());
        entity.setDriverName(d.getDriverName().trim());
        entity.setLicenseNo(d.getLicenseNo().trim().toUpperCase());
        entity.setPhone(d.getPhone().trim());
        entity.setTransporterName(d.getTransporterName());
        entity.setActive(d.isActive());
        return driverRepo.save(entity);
    }

    public List<VehicleMaster> listVehicles() { return vehicleRepo.findAllByOrderByVehicleNoAsc(); }
    @Transactional
    public VehicleMaster saveVehicle(VehicleMaster v) {
        VehicleMaster entity = v.getVehicleId() != null ? vehicleRepo.findById(v.getVehicleId()).orElse(new VehicleMaster())
                : vehicleRepo.findByVehicleNoIgnoreCase(v.getVehicleNo().trim()).orElse(new VehicleMaster());
        entity.setVehicleNo(v.getVehicleNo().trim().toUpperCase());
        entity.setTrailerNo(v.getTrailerNo() != null ? v.getTrailerNo().trim().toUpperCase() : null);
        entity.setVehicleType(v.getVehicleType() != null ? v.getVehicleType() : "40FT_TRAILER");
        entity.setTransporterName(v.getTransporterName());
        entity.setActive(v.isActive());
        return vehicleRepo.save(entity);
    }

    public List<PortMaster> listPorts() { return portRepo.findAllByOrderByPortNameAsc(); }
    @Transactional
    public PortMaster savePort(PortMaster p) {
        PortMaster entity = p.getPortId() != null ? portRepo.findById(p.getPortId()).orElse(new PortMaster())
                : portRepo.findByPortCodeIgnoreCase(p.getPortCode().trim()).orElse(new PortMaster());
        entity.setPortCode(p.getPortCode().trim().toUpperCase());
        entity.setPortName(p.getPortName().trim());
        entity.setCountry(p.getCountry() != null ? p.getCountry().trim() : "India");
        entity.setActive(p.isActive());
        return portRepo.save(entity);
    }

    public List<TaxMaster> listTaxes() { return taxRepo.findAllByOrderByTaxRateDesc(); }
    @Transactional
    public TaxMaster saveTax(TaxMaster t) {
        TaxMaster entity = t.getTaxId() != null ? taxRepo.findById(t.getTaxId()).orElse(new TaxMaster())
                : taxRepo.findByTaxCodeIgnoreCase(t.getTaxCode().trim()).orElse(new TaxMaster());
        entity.setTaxCode(t.getTaxCode().trim().toUpperCase());
        entity.setTaxName(t.getTaxName().trim());
        entity.setTaxRate(t.getTaxRate());
        entity.setTaxType(t.getTaxType() != null ? t.getTaxType() : "GST");
        entity.setActive(t.isActive());
        return taxRepo.save(entity);
    }

    public List<CurrencyMaster> listCurrencies() { return currencyRepo.findAllByOrderByCurrencyCodeAsc(); }
    @Transactional
    public CurrencyMaster saveCurrency(CurrencyMaster c) {
        CurrencyMaster entity = c.getCurrencyId() != null ? currencyRepo.findById(c.getCurrencyId()).orElse(new CurrencyMaster())
                : currencyRepo.findByCurrencyCodeIgnoreCase(c.getCurrencyCode().trim()).orElse(new CurrencyMaster());
        entity.setCurrencyCode(c.getCurrencyCode().trim().toUpperCase());
        entity.setCurrencyName(c.getCurrencyName().trim());
        entity.setSymbol(c.getSymbol());
        entity.setExchangeRateToInr(c.getExchangeRateToInr());
        entity.setBase(c.isBase());
        entity.setActive(c.isActive());
        return currencyRepo.save(entity);
    }

    public List<PaymentTermsMaster> listPaymentTerms() { return paymentTermsRepo.findAllByOrderByCreditDaysAsc(); }
    @Transactional
    public PaymentTermsMaster savePaymentTerm(PaymentTermsMaster t) {
        PaymentTermsMaster entity = t.getTermId() != null ? paymentTermsRepo.findById(t.getTermId()).orElse(new PaymentTermsMaster())
                : paymentTermsRepo.findByTermCodeIgnoreCase(t.getTermCode().trim()).orElse(new PaymentTermsMaster());
        entity.setTermCode(t.getTermCode().trim().toUpperCase());
        entity.setTermName(t.getTermName().trim());
        entity.setCreditDays(t.getCreditDays() != null ? t.getCreditDays() : 0);
        entity.setRequireAdvance(t.isRequireAdvance());
        entity.setActive(t.isActive());
        return paymentTermsRepo.save(entity);
    }

    public List<HoldReasonMaster> listHoldReasons() { return holdReasonRepo.findAllByOrderByHoldTypeAsc(); }
    @Transactional
    public HoldReasonMaster saveHoldReason(HoldReasonMaster h) {
        HoldReasonMaster entity = h.getHoldReasonId() != null ? holdReasonRepo.findById(h.getHoldReasonId()).orElse(new HoldReasonMaster())
                : holdReasonRepo.findByReasonCodeIgnoreCase(h.getReasonCode().trim()).orElse(new HoldReasonMaster());
        entity.setHoldType(h.getHoldType().trim().toUpperCase());
        entity.setReasonCode(h.getReasonCode().trim().toUpperCase());
        entity.setDescription(h.getDescription().trim());
        entity.setDefaultAuthority(h.getDefaultAuthority() != null ? h.getDefaultAuthority() : "System Admin");
        entity.setActive(h.isActive());
        return holdReasonRepo.save(entity);
    }

    @Transactional
    public MnrComponentMaster saveComponent(MnrComponentMaster c) {
        c.setComponentCode(c.getComponentCode().trim().toUpperCase());
        return componentRepo.save(c);
    }
    @Transactional
    public MnrDamageMaster saveDamage(MnrDamageMaster d) {
        d.setDamageCode(d.getDamageCode().trim().toUpperCase());
        return damageRepo.save(d);
    }
    @Transactional
    public MnrRepairMaster saveRepair(MnrRepairMaster r) {
        r.setRepairCode(r.getRepairCode().trim().toUpperCase());
        return repairRepo.save(r);
    }
    @Transactional
    public MnrLocationMaster saveLocation(MnrLocationMaster l) {
        l.setLocationCode(l.getLocationCode().trim().toUpperCase());
        return locationRepo.save(l);
    }

    private GeneralMasterDto toDto(GeneralMaster gm) {
        return new GeneralMasterDto(
                gm.getGmId(),
                gm.getGmReferenceCode(),
                gm.getGmCode(),
                gm.getGmName(),
                gm.getGmDescription(),
                gm.getSortOrder(),
                gm.isActive()
        );
    }
}
