package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "containers")
public class ContainerMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "container_id")
    private Long containerId;

    @Column(name = "container_number", nullable = false, unique = true, length = 20)
    private String containerNumber;

    @Column(name = "iso_size_type", nullable = false, length = 30)
    private String isoSizeType;

    @Column(name = "container_size", nullable = false, length = 10)
    private String containerSize = "20FT";

    @Column(name = "container_type", nullable = false, length = 20)
    private String containerType = "GP";

    @Column(name = "ownership_type", nullable = false, length = 30)
    private String ownershipType = "COC";

    @Column(name = "mfg_year")
    private Integer mfgYear;

    @Column(name = "default_tare_wgt", nullable = false, precision = 12, scale = 2)
    private BigDecimal defaultTareWgt = new BigDecimal("2250.00");

    @Column(name = "max_gross_wgt", nullable = false, precision = 12, scale = 2)
    private BigDecimal maxGrossWgt = new BigDecimal("30480.00");

    @Column(name = "current_grade", nullable = false, length = 20)
    private String currentGrade = "C/W";

    @Column(name = "owner_line", length = 120)
    private String ownerLine;

    @Column(name = "current_visit_id")
    private Long currentVisitId;

    @Column(name = "current_gate_in_id")
    private Long currentGateInId;

    @Column(name = "current_status", nullable = false, length = 40)
    private String currentStatus = "OUTSIDE";

    @Column(name = "total_visits", nullable = false)
    private Integer totalVisits = 0;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getContainerId() { return containerId; }
    public void setContainerId(Long containerId) { this.containerId = containerId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public String getIsoSizeType() { return isoSizeType; }
    public void setIsoSizeType(String isoSizeType) { this.isoSizeType = isoSizeType; }
    public String getContainerSize() { return containerSize; }
    public void setContainerSize(String containerSize) { this.containerSize = containerSize; }
    public String getContainerType() { return containerType; }
    public void setContainerType(String containerType) { this.containerType = containerType; }
    public String getOwnershipType() { return ownershipType; }
    public void setOwnershipType(String ownershipType) { this.ownershipType = ownershipType; }
    public Integer getMfgYear() { return mfgYear; }
    public void setMfgYear(Integer mfgYear) { this.mfgYear = mfgYear; }
    public BigDecimal getDefaultTareWgt() { return defaultTareWgt; }
    public void setDefaultTareWgt(BigDecimal defaultTareWgt) { this.defaultTareWgt = defaultTareWgt; }
    public BigDecimal getMaxGrossWgt() { return maxGrossWgt; }
    public void setMaxGrossWgt(BigDecimal maxGrossWgt) { this.maxGrossWgt = maxGrossWgt; }
    public String getCurrentGrade() { return currentGrade; }
    public void setCurrentGrade(String currentGrade) { this.currentGrade = currentGrade; }
    public String getOwnerLine() { return ownerLine; }
    public void setOwnerLine(String ownerLine) { this.ownerLine = ownerLine; }
    public Long getCurrentVisitId() { return currentVisitId; }
    public void setCurrentVisitId(Long currentVisitId) { this.currentVisitId = currentVisitId; }
    public Long getCurrentGateInId() { return currentGateInId; }
    public void setCurrentGateInId(Long currentGateInId) { this.currentGateInId = currentGateInId; }
    public String getCurrentStatus() { return currentStatus; }
    public void setCurrentStatus(String currentStatus) { this.currentStatus = currentStatus; }
    public Integer getTotalVisits() { return totalVisits; }
    public void setTotalVisits(Integer totalVisits) { this.totalVisits = totalVisits; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
