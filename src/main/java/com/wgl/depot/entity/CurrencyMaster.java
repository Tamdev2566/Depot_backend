package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "currency_masters")
public class CurrencyMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "currency_id")
    private Long currencyId;

    @Column(name = "currency_code", nullable = false, unique = true, length = 10)
    private String currencyCode;

    @Column(name = "currency_name", nullable = false, length = 60)
    private String currencyName;

    @Column(name = "symbol", nullable = false, length = 10)
    private String symbol;

    @Column(name = "exchange_rate_to_inr", nullable = false, precision = 12, scale = 4)
    private BigDecimal exchangeRateToInr = BigDecimal.ONE;

    @Column(name = "is_base", nullable = false)
    private boolean isBase = false;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getCurrencyId() { return currencyId; }
    public void setCurrencyId(Long currencyId) { this.currencyId = currencyId; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public String getCurrencyName() { return currencyName; }
    public void setCurrencyName(String currencyName) { this.currencyName = currencyName; }
    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public BigDecimal getExchangeRateToInr() { return exchangeRateToInr; }
    public void setExchangeRateToInr(BigDecimal exchangeRateToInr) { this.exchangeRateToInr = exchangeRateToInr; }
    public boolean isBase() { return isBase; }
    public void setBase(boolean base) { isBase = base; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
