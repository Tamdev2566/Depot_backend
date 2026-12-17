package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "mnr_work_orders")
public class MnrWorkOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "wo_id")
    private Long woId;

    @Column(name = "wo_number", nullable = false, unique = true, length = 40)
    private String woNumber;

    @Column(name = "estimation_id", nullable = false)
    private Long estimationId;

    @Column(name = "gate_in_id", nullable = false)
    private Long gateInId;

    @Column(name = "container_number", nullable = false, length = 20)
    private String containerNumber;

    @Column(name = "assigned_to", nullable = false, length = 100)
    private String assignedTo;

    @Column(name = "bay_location", length = 40)
    private String bayLocation = "MNR-BAY-1";

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ISSUED";

    @Column(name = "completion_notes", columnDefinition = "TEXT")
    private String completionNotes;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "scheduled_start")
    private LocalDate scheduledStart;

    @Column(name = "material_usage", columnDefinition = "TEXT")
    private String materialUsage;

    @Column(name = "actual_labor_hours", precision = 8, scale = 2)
    private BigDecimal actualLaborHours = BigDecimal.ZERO;

    @Column(name = "progress_percent", nullable = false)
    private Integer progressPercent = 0;

    @Column(name = "qc_remarks", columnDefinition = "TEXT")
    private String qcRemarks;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getWoId() { return woId; }
    public void setWoId(Long woId) { this.woId = woId; }
    public String getWoNumber() { return woNumber; }
    public void setWoNumber(String woNumber) { this.woNumber = woNumber; }
    public Long getEstimationId() { return estimationId; }
    public void setEstimationId(Long estimationId) { this.estimationId = estimationId; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public String getAssignedTo() { return assignedTo; }
    public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }
    public String getBayLocation() { return bayLocation; }
    public void setBayLocation(String bayLocation) { this.bayLocation = bayLocation; }
    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCompletionNotes() { return completionNotes; }
    public void setCompletionNotes(String completionNotes) { this.completionNotes = completionNotes; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDate getScheduledStart() { return scheduledStart; }
    public void setScheduledStart(LocalDate scheduledStart) { this.scheduledStart = scheduledStart; }
    public String getMaterialUsage() { return materialUsage; }
    public void setMaterialUsage(String materialUsage) { this.materialUsage = materialUsage; }
    public BigDecimal getActualLaborHours() { return actualLaborHours; }
    public void setActualLaborHours(BigDecimal actualLaborHours) { this.actualLaborHours = actualLaborHours; }
    public Integer getProgressPercent() { return progressPercent; }
    public void setProgressPercent(Integer progressPercent) { this.progressPercent = progressPercent; }
    public String getQcRemarks() { return qcRemarks; }
    public void setQcRemarks(String qcRemarks) { this.qcRemarks = qcRemarks; }
}
