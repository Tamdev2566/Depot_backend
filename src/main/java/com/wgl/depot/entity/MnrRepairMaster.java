package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "mnr_repair_masters")
public class MnrRepairMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "repair_id")
    private Long repairId;

    @Column(name = "repair_code", nullable = false, unique = true, length = 20)
    private String repairCode;

    @Column(name = "repair_name", nullable = false, length = 120)
    private String repairName;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getRepairId() { return repairId; }
    public void setRepairId(Long repairId) { this.repairId = repairId; }
    public String getRepairCode() { return repairCode; }
    public void setRepairCode(String repairCode) { this.repairCode = repairCode; }
    public String getRepairName() { return repairName; }
    public void setRepairName(String repairName) { this.repairName = repairName; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
