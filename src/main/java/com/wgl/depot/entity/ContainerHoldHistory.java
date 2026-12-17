package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "container_hold_history")
public class ContainerHoldHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "hold_id")
    private Long holdId;

    @Column(name = "gate_in_id", nullable = false)
    private Long gateInId;

    @Column(name = "container_number", nullable = false, length = 20)
    private String containerNumber;

    @Column(name = "action_type", nullable = false, length = 20)
    private String actionType;

    @Column(name = "hold_type", nullable = false, length = 40)
    private String holdType = "DO_NOT_LIFT";

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "action_by", length = 100)
    private String actionBy;

    @Column(name = "action_at", nullable = false)
    private LocalDateTime actionAt = LocalDateTime.now();

    public Long getHoldId() { return holdId; }
    public void setHoldId(Long holdId) { this.holdId = holdId; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }
    public String getHoldType() { return holdType; }
    public void setHoldType(String holdType) { this.holdType = holdType; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getActionBy() { return actionBy; }
    public void setActionBy(String actionBy) { this.actionBy = actionBy; }
    public LocalDateTime getActionAt() { return actionAt; }
    public void setActionAt(LocalDateTime actionAt) { this.actionAt = actionAt; }
}
