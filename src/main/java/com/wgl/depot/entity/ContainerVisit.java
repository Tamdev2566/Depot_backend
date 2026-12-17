package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "container_visits")
public class ContainerVisit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "visit_id")
    private Long visitId;

    @Column(name = "visit_number", nullable = false, unique = true, length = 40)
    private String visitNumber;

    @Column(name = "container_id")
    private Long containerId;

    @Column(name = "gate_in_id")
    private Long gateInId;

    @Column(name = "gate_out_id")
    private Long gateOutId;

    @Column(name = "container_number", nullable = false, length = 20)
    private String containerNumber;

    @Column(name = "depot_id")
    private Long depotId;

    @Column(name = "depot_name", length = 150)
    private String depotName;

    @Column(name = "visit_status", nullable = false, length = 40)
    private String visitStatus = "IN_YARD";

    @Column(name = "physical_condition", nullable = false, length = 40)
    private String physicalCondition = "PENDING_INSPECTION";

    @Column(name = "repair_status", nullable = false, length = 40)
    private String repairStatus = "NONE";

    @Column(name = "allocation_status", nullable = false, length = 30)
    private String allocationStatus = "UNALLOCATED";

    @Column(name = "financial_status", nullable = false, length = 30)
    private String financialStatus = "UNBILLED";

    @Column(name = "hold_count", nullable = false)
    private Integer holdCount = 0;

    @Column(name = "gate_in_at", nullable = false)
    private LocalDateTime gateInAt = LocalDateTime.now();

    @Column(name = "gate_out_at")
    private LocalDateTime gateOutAt;

    @Column(name = "created_by", length = 120)
    private String createdBy;

    @Column(name = "updated_by", length = 120)
    private String updatedBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getVisitId() { return visitId; }
    public void setVisitId(Long visitId) { this.visitId = visitId; }
    public String getVisitNumber() { return visitNumber; }
    public void setVisitNumber(String visitNumber) { this.visitNumber = visitNumber; }
    public Long getContainerId() { return containerId; }
    public void setContainerId(Long containerId) { this.containerId = containerId; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public Long getGateOutId() { return gateOutId; }
    public void setGateOutId(Long gateOutId) { this.gateOutId = gateOutId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public Long getDepotId() { return depotId; }
    public void setDepotId(Long depotId) { this.depotId = depotId; }
    public String getDepotName() { return depotName; }
    public void setDepotName(String depotName) { this.depotName = depotName; }
    public String getVisitStatus() { return visitStatus; }
    public void setVisitStatus(String visitStatus) { this.visitStatus = visitStatus; }
    public String getPhysicalCondition() { return physicalCondition; }
    public void setPhysicalCondition(String physicalCondition) { this.physicalCondition = physicalCondition; }
    public String getRepairStatus() { return repairStatus; }
    public void setRepairStatus(String repairStatus) { this.repairStatus = repairStatus; }
    public String getAllocationStatus() { return allocationStatus; }
    public void setAllocationStatus(String allocationStatus) { this.allocationStatus = allocationStatus; }
    public String getFinancialStatus() { return financialStatus; }
    public void setFinancialStatus(String financialStatus) { this.financialStatus = financialStatus; }
    public Integer getHoldCount() { return holdCount; }
    public void setHoldCount(Integer holdCount) { this.holdCount = holdCount; }
    public LocalDateTime getGateInAt() { return gateInAt; }
    public void setGateInAt(LocalDateTime gateInAt) { this.gateInAt = gateInAt; }
    public LocalDateTime getGateOutAt() { return gateOutAt; }
    public void setGateOutAt(LocalDateTime gateOutAt) { this.gateOutAt = gateOutAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
