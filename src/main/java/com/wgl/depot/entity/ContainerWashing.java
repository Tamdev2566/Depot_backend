package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "container_washings")
public class ContainerWashing {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "wash_id")
    private Long washId;

    @Column(name = "gate_in_id", nullable = false)
    private Long gateInId;

    @Column(name = "container_number", nullable = false, length = 20)
    private String containerNumber;

    @Column(name = "wash_type", nullable = false, length = 40)
    private String washType = "HIGH_PRESSURE";

    @Column(name = "cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal cost = BigDecimal.valueOf(65);

    @Column(name = "performed_by", length = 100)
    private String performedBy;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "COMPLETED";

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "washed_at", nullable = false)
    private LocalDateTime washedAt = LocalDateTime.now();

    public Long getWashId() { return washId; }
    public void setWashId(Long washId) { this.washId = washId; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public String getWashType() { return washType; }
    public void setWashType(String washType) { this.washType = washType; }
    public BigDecimal getCost() { return cost; }
    public void setCost(BigDecimal cost) { this.cost = cost; }
    public String getPerformedBy() { return performedBy; }
    public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public LocalDateTime getWashedAt() { return washedAt; }
    public void setWashedAt(LocalDateTime washedAt) { this.washedAt = washedAt; }
}
