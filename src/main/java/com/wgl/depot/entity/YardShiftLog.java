package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "yard_shift_logs")
public class YardShiftLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "shift_id")
    private Long shiftId;

    @Column(name = "gate_in_id", nullable = false)
    private Long gateInId;

    @Column(name = "container_number", nullable = false, length = 20)
    private String containerNumber;

    @Column(name = "from_slot", nullable = false, length = 30)
    private String fromSlot;

    @Column(name = "to_slot", nullable = false, length = 30)
    private String toSlot;

    @Column(name = "reason", length = 255)
    private String reason;

    @Column(name = "shifted_by", length = 100)
    private String shiftedBy;

    @Column(name = "depot_id")
    private Long depotId;

    @Column(name = "previous_slot", length = 40)
    private String previousSlot;

    @Column(name = "new_slot", length = 40)
    private String newSlot;

    @Column(name = "shifted_at", nullable = false)
    private LocalDateTime shiftedAt = LocalDateTime.now();

    public Long getShiftId() { return shiftId; }
    public void setShiftId(Long shiftId) { this.shiftId = shiftId; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public String getFromSlot() { return fromSlot; }
    public void setFromSlot(String fromSlot) { this.fromSlot = fromSlot; }
    public String getToSlot() { return toSlot; }
    public void setToSlot(String toSlot) { this.toSlot = toSlot; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getShiftedBy() { return shiftedBy; }
    public void setShiftedBy(String shiftedBy) { this.shiftedBy = shiftedBy; }
    public LocalDateTime getShiftedAt() { return shiftedAt; }
    public void setShiftedAt(LocalDateTime shiftedAt) { this.shiftedAt = shiftedAt; }
    public Long getDepotId() { return depotId; }
    public void setDepotId(Long depotId) { this.depotId = depotId; }
    public String getPreviousSlot() { return previousSlot; }
    public void setPreviousSlot(String previousSlot) { this.previousSlot = previousSlot; }
    public String getNewSlot() { return newSlot; }
    public void setNewSlot(String newSlot) { this.newSlot = newSlot; }
}
