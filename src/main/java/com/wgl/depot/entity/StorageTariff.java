package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "storage_tariffs")
public class StorageTariff {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "tariff_id")
    private Long tariffId;

    @Column(name = "tariff_name", nullable = false, length = 120)
    private String tariffName;

    @Column(name = "customer_name", length = 150)
    private String customerName;

    @Column(name = "shipping_line", length = 120)
    private String shippingLine;

    @Column(name = "container_size", nullable = false, length = 20)
    private String containerSize = "ALL";

    @Column(name = "container_type", nullable = false, length = 20)
    private String containerType = "ALL";

    @Column(name = "free_days", nullable = false)
    private Integer freeDays = 5;

    @Column(name = "day_from", nullable = false)
    private Integer dayFrom;

    @Column(name = "day_to")
    private Integer dayTo;

    @Column(name = "daily_rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "currency", nullable = false, length = 10)
    private String currency = "INR";

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom = LocalDate.now();

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "include_gate_in_day", nullable = false)
    private boolean includeGateInDay = true;

    @Column(name = "include_gate_out_day", nullable = false)
    private boolean includeGateOutDay = true;

    @Column(name = "exclude_weekends", nullable = false)
    private boolean excludeWeekends = false;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getTariffId() { return tariffId; }
    public void setTariffId(Long tariffId) { this.tariffId = tariffId; }
    public String getTariffName() { return tariffName; }
    public void setTariffName(String tariffName) { this.tariffName = tariffName; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getShippingLine() { return shippingLine; }
    public void setShippingLine(String shippingLine) { this.shippingLine = shippingLine; }
    public String getContainerSize() { return containerSize; }
    public void setContainerSize(String containerSize) { this.containerSize = containerSize; }
    public String getContainerType() { return containerType; }
    public void setContainerType(String containerType) { this.containerType = containerType; }
    public Integer getFreeDays() { return freeDays; }
    public void setFreeDays(Integer freeDays) { this.freeDays = freeDays; }
    public Integer getDayFrom() { return dayFrom; }
    public void setDayFrom(Integer dayFrom) { this.dayFrom = dayFrom; }
    public Integer getDayTo() { return dayTo; }
    public void setDayTo(Integer dayTo) { this.dayTo = dayTo; }
    public BigDecimal getDailyRate() { return dailyRate; }
    public void setDailyRate(BigDecimal dailyRate) { this.dailyRate = dailyRate; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(LocalDate effectiveTo) { this.effectiveTo = effectiveTo; }
    public boolean isIncludeGateInDay() { return includeGateInDay; }
    public void setIncludeGateInDay(boolean includeGateInDay) { this.includeGateInDay = includeGateInDay; }
    public boolean isIncludeGateOutDay() { return includeGateOutDay; }
    public void setIncludeGateOutDay(boolean includeGateOutDay) { this.includeGateOutDay = includeGateOutDay; }
    public boolean isExcludeWeekends() { return excludeWeekends; }
    public void setExcludeWeekends(boolean excludeWeekends) { this.excludeWeekends = excludeWeekends; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
