package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_reconciliations")
public class StockReconciliation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "recon_id")
    private Long reconId;

    @Column(name = "depot_name", nullable = false, length = 150)
    private String depotName;

    @Column(name = "recon_date", nullable = false)
    private LocalDate reconDate = LocalDate.now();

    @Column(name = "system_count", nullable = false)
    private Integer systemCount;

    @Column(name = "physical_count", nullable = false)
    private Integer physicalCount;

    @Column(name = "variance", nullable = false)
    private Integer variance;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "reconciled_by", length = 100)
    private String reconciledBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getReconId() { return reconId; }
    public void setReconId(Long reconId) { this.reconId = reconId; }
    public String getDepotName() { return depotName; }
    public void setDepotName(String depotName) { this.depotName = depotName; }
    public LocalDate getReconDate() { return reconDate; }
    public void setReconDate(LocalDate reconDate) { this.reconDate = reconDate; }
    public Integer getSystemCount() { return systemCount; }
    public void setSystemCount(Integer systemCount) { this.systemCount = systemCount; }
    public Integer getPhysicalCount() { return physicalCount; }
    public void setPhysicalCount(Integer physicalCount) { this.physicalCount = physicalCount; }
    public Integer getVariance() { return variance; }
    public void setVariance(Integer variance) { this.variance = variance; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getReconciledBy() { return reconciledBy; }
    public void setReconciledBy(String reconciledBy) { this.reconciledBy = reconciledBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
