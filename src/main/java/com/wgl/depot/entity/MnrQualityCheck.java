package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "mnr_quality_checks")
public class MnrQualityCheck {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "qc_id")
    private Long qcId;

    @Column(name = "work_order_id")
    private Long workOrderId;

    @Column(name = "gate_in_id", nullable = false)
    private Long gateInId;

    @Column(name = "container_number", nullable = false, length = 20)
    private String containerNumber;

    @Column(name = "inspector_name", nullable = false, length = 100)
    private String inspectorName;

    @Column(name = "structural_pass", nullable = false)
    private boolean structuralPass = true;

    @Column(name = "watertight_pass", nullable = false)
    private boolean watertightPass = true;

    @Column(name = "door_seal_pass", nullable = false)
    private boolean doorSealPass = true;

    @Column(name = "floor_pass", nullable = false)
    private boolean floorPass = true;

    @Column(name = "result", nullable = false, length = 30)
    private String result = "PASSED";

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "rework_required", nullable = false)
    private boolean reworkRequired = false;

    @Column(name = "failure_remarks", columnDefinition = "TEXT")
    private String failureRemarks;

    @Column(name = "checked_at", nullable = false)
    private LocalDateTime checkedAt = LocalDateTime.now();

    public Long getQcId() { return qcId; }
    public void setQcId(Long qcId) { this.qcId = qcId; }
    public Long getWorkOrderId() { return workOrderId; }
    public void setWorkOrderId(Long workOrderId) { this.workOrderId = workOrderId; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public String getInspectorName() { return inspectorName; }
    public void setInspectorName(String inspectorName) { this.inspectorName = inspectorName; }
    public boolean isStructuralPass() { return structuralPass; }
    public void setStructuralPass(boolean structuralPass) { this.structuralPass = structuralPass; }
    public boolean isWatertightPass() { return watertightPass; }
    public void setWatertightPass(boolean watertightPass) { this.watertightPass = watertightPass; }
    public boolean isDoorSealPass() { return doorSealPass; }
    public void setDoorSealPass(boolean doorSealPass) { this.doorSealPass = doorSealPass; }
    public boolean isFloorPass() { return floorPass; }
    public void setFloorPass(boolean floorPass) { this.floorPass = floorPass; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public LocalDateTime getCheckedAt() { return checkedAt; }
    public void setCheckedAt(LocalDateTime checkedAt) { this.checkedAt = checkedAt; }
    public boolean isReworkRequired() { return reworkRequired; }
    public void setReworkRequired(boolean reworkRequired) { this.reworkRequired = reworkRequired; }
    public String getFailureRemarks() { return failureRemarks; }
    public void setFailureRemarks(String failureRemarks) { this.failureRemarks = failureRemarks; }
}
