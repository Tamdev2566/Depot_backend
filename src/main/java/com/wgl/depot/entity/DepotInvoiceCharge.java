package com.wgl.depot.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "depot_invoice_charges")
public class DepotInvoiceCharge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "charge_line_id")
    private Long chargeLineId;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = false)
    private DepotInvoice invoice;

    @Column(name = "charge_code", length = 40)
    private String chargeCode;

    @Column(name = "description", nullable = false, length = 200)
    private String description;

    @Column(name = "qty", nullable = false, precision = 10, scale = 2)
    private BigDecimal qty = BigDecimal.ONE;

    @Column(name = "rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal rate = BigDecimal.ZERO;

    @Column(name = "currency", nullable = false, length = 10)
    private String currency = "USD";

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount = BigDecimal.ZERO;

    public Long getChargeLineId() { return chargeLineId; }
    public void setChargeLineId(Long chargeLineId) { this.chargeLineId = chargeLineId; }
    public DepotInvoice getInvoice() { return invoice; }
    public void setInvoice(DepotInvoice invoice) { this.invoice = invoice; }
    public String getChargeCode() { return chargeCode; }
    public void setChargeCode(String chargeCode) { this.chargeCode = chargeCode; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getQty() { return qty; }
    public void setQty(BigDecimal qty) { this.qty = qty; }
    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
