package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "charge_code_masters")
public class ChargeCodeMaster {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "charge_id")
    private Long chargeId;

    @Column(name = "charge_code", nullable = false, unique = true, length = 40)
    private String chargeCode;

    @Column(name = "description", nullable = false, length = 200)
    private String description;

    @Column(name = "default_rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal defaultRate = BigDecimal.ZERO;

    @Column(name = "currency", nullable = false, length = 10)
    private String currency = "USD";

    @Column(name = "applicable_mode", nullable = false, length = 30)
    private String applicableMode = "BOTH";

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getChargeId() { return chargeId; }
    public void setChargeId(Long chargeId) { this.chargeId = chargeId; }
    public String getChargeCode() { return chargeCode; }
    public void setChargeCode(String chargeCode) { this.chargeCode = chargeCode; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getDefaultRate() { return defaultRate; }
    public void setDefaultRate(BigDecimal defaultRate) { this.defaultRate = defaultRate; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getApplicableMode() { return applicableMode; }
    public void setApplicableMode(String applicableMode) { this.applicableMode = applicableMode; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
