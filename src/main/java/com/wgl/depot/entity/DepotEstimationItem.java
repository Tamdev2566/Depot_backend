package com.wgl.depot.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "depot_estimation_items")
public class DepotEstimationItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "item_id")
    private Long itemId;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estimation_id", nullable = false)
    private DepotEstimation estimation;

    @Column(name = "com", nullable = false, length = 20)
    private String com;

    @Column(name = "rpr", nullable = false, length = 20)
    private String rpr;

    @Column(name = "loc", nullable = false, length = 20)
    private String loc;

    @Column(name = "dmg", length = 20)
    private String dmg = "DT";

    @Column(name = "lng", nullable = false, precision = 8, scale = 2)
    private BigDecimal lng = BigDecimal.ZERO;

    @Column(name = "wdh", nullable = false, precision = 8, scale = 2)
    private BigDecimal wdh = BigDecimal.ZERO;

    @Column(name = "qty", nullable = false)
    private Integer qty = 1;

    @Column(name = "mhr", nullable = false, precision = 8, scale = 2)
    private BigDecimal mhr = BigDecimal.ZERO;

    @Column(name = "lct", nullable = false, precision = 12, scale = 2)
    private BigDecimal lct = BigDecimal.ZERO;

    @Column(name = "mct", nullable = false, precision = 12, scale = 2)
    private BigDecimal mct = BigDecimal.ZERO;

    @Column(name = "tot", nullable = false, precision = 12, scale = 2)
    private BigDecimal tot = BigDecimal.ZERO;

    @Column(name = "rp", nullable = false, length = 10)
    private String rp = "U";

    @Column(name = "remarks", length = 255)
    private String remarks;

    @Column(name = "line_status", nullable = false, length = 30)
    private String lineStatus = "PENDING";

    @Column(name = "unit_basis", nullable = false, length = 20)
    private String unitBasis = "PER_ITEM";

    @Column(name = "approved_amount", precision = 12, scale = 2)
    private BigDecimal approvedAmount;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public DepotEstimation getEstimation() { return estimation; }
    public void setEstimation(DepotEstimation estimation) { this.estimation = estimation; }
    public String getCom() { return com; }
    public void setCom(String com) { this.com = com; }
    public String getRpr() { return rpr; }
    public void setRpr(String rpr) { this.rpr = rpr; }
    public String getLoc() { return loc; }
    public void setLoc(String loc) { this.loc = loc; }
    public String getDmg() { return dmg; }
    public void setDmg(String dmg) { this.dmg = dmg; }
    public BigDecimal getLng() { return lng; }
    public void setLng(BigDecimal lng) { this.lng = lng; }
    public BigDecimal getWdh() { return wdh; }
    public void setWdh(BigDecimal wdh) { this.wdh = wdh; }
    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }
    public BigDecimal getMhr() { return mhr; }
    public void setMhr(BigDecimal mhr) { this.mhr = mhr; }
    public BigDecimal getLct() { return lct; }
    public void setLct(BigDecimal lct) { this.lct = lct; }
    public BigDecimal getMct() { return mct; }
    public void setMct(BigDecimal mct) { this.mct = mct; }
    public BigDecimal getTot() { return tot; }
    public void setTot(BigDecimal tot) { this.tot = tot; }
    public String getRp() { return rp; }
    public void setRp(String rp) { this.rp = rp; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public String getLineStatus() { return lineStatus; }
    public void setLineStatus(String lineStatus) { this.lineStatus = lineStatus; }
    public String getUnitBasis() { return unitBasis; }
    public void setUnitBasis(String unitBasis) { this.unitBasis = unitBasis; }
    public BigDecimal getApprovedAmount() { return approvedAmount; }
    public void setApprovedAmount(BigDecimal approvedAmount) { this.approvedAmount = approvedAmount; }
}
