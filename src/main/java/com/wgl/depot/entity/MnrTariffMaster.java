package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "mnr_tariff_masters")
public class MnrTariffMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "tariff_id")
    private Long tariffId;

    @Column(name = "component_code", nullable = false, length = 20)
    private String componentCode;

    @Column(name = "repair_code", nullable = false, length = 20)
    private String repairCode;

    @Column(name = "size_code", nullable = false, length = 20)
    private String sizeCode = "ALL";

    @Column(name = "std_mhr", nullable = false, precision = 8, scale = 2)
    private BigDecimal stdMhr = BigDecimal.ONE;

    @Column(name = "labor_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal laborCost = BigDecimal.valueOf(50);

    @Column(name = "material_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal materialCost = BigDecimal.valueOf(50);

    @Column(name = "default_rp", nullable = false, length = 10)
    private String defaultRp = "U";

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getTariffId() { return tariffId; }
    public void setTariffId(Long tariffId) { this.tariffId = tariffId; }
    public String getComponentCode() { return componentCode; }
    public void setComponentCode(String componentCode) { this.componentCode = componentCode; }
    public String getRepairCode() { return repairCode; }
    public void setRepairCode(String repairCode) { this.repairCode = repairCode; }
    public String getSizeCode() { return sizeCode; }
    public void setSizeCode(String sizeCode) { this.sizeCode = sizeCode; }
    public BigDecimal getStdMhr() { return stdMhr; }
    public void setStdMhr(BigDecimal stdMhr) { this.stdMhr = stdMhr; }
    public BigDecimal getLaborCost() { return laborCost; }
    public void setLaborCost(BigDecimal laborCost) { this.laborCost = laborCost; }
    public BigDecimal getMaterialCost() { return materialCost; }
    public void setMaterialCost(BigDecimal materialCost) { this.materialCost = materialCost; }
    public String getDefaultRp() { return defaultRp; }
    public void setDefaultRp(String defaultRp) { this.defaultRp = defaultRp; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
