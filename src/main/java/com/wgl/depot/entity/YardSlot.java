package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "yard_slots")
public class YardSlot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "slot_id")
    private Long slotId;

    @Column(name = "block_id")
    private Long blockId;

    @Column(name = "depot_id", nullable = false)
    private Long depotId;

    @Column(name = "depot_code", nullable = false, length = 20)
    private String depotCode;

    @Column(name = "zone_code", nullable = false, length = 10)
    private String zoneCode;

    @Column(name = "block_code", nullable = false, length = 10)
    private String blockCode;

    @Column(name = "bay_no", nullable = false, length = 4)
    private String bayNo;

    @Column(name = "row_no", nullable = false, length = 4)
    private String rowNo;

    @Column(name = "tier_no", nullable = false, length = 4)
    private String tierNo;

    @Column(name = "slot_code", nullable = false, unique = true, length = 40)
    private String slotCode;

    @Column(name = "short_code", length = 30)
    private String shortCode;

    @Column(name = "reefer_plug", nullable = false)
    private boolean reeferPlug = false;

    @Column(name = "preferred_line", length = 120)
    private String preferredLine;

    @Column(name = "allowed_size", nullable = false, length = 20)
    private String allowedSize = "ANY";

    @Column(name = "occupied_gate_in_id")
    private Long occupiedGateInId;

    @Column(name = "occupied_container_no", length = 20)
    private String occupiedContainerNo;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getSlotId() { return slotId; }
    public void setSlotId(Long slotId) { this.slotId = slotId; }
    public Long getBlockId() { return blockId; }
    public void setBlockId(Long blockId) { this.blockId = blockId; }
    public Long getDepotId() { return depotId; }
    public void setDepotId(Long depotId) { this.depotId = depotId; }
    public String getDepotCode() { return depotCode; }
    public void setDepotCode(String depotCode) { this.depotCode = depotCode; }
    public String getZoneCode() { return zoneCode; }
    public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }
    public String getBlockCode() { return blockCode; }
    public void setBlockCode(String blockCode) { this.blockCode = blockCode; }
    public String getBayNo() { return bayNo; }
    public void setBayNo(String bayNo) { this.bayNo = bayNo; }
    public String getRowNo() { return rowNo; }
    public void setRowNo(String rowNo) { this.rowNo = rowNo; }
    public String getTierNo() { return tierNo; }
    public void setTierNo(String tierNo) { this.tierNo = tierNo; }
    public String getSlotCode() { return slotCode; }
    public void setSlotCode(String slotCode) { this.slotCode = slotCode; }
    public String getShortCode() { return shortCode; }
    public void setShortCode(String shortCode) { this.shortCode = shortCode; }
    public boolean isReeferPlug() { return reeferPlug; }
    public void setReeferPlug(boolean reeferPlug) { this.reeferPlug = reeferPlug; }
    public String getPreferredLine() { return preferredLine; }
    public void setPreferredLine(String preferredLine) { this.preferredLine = preferredLine; }
    public String getAllowedSize() { return allowedSize; }
    public void setAllowedSize(String allowedSize) { this.allowedSize = allowedSize; }
    public Long getOccupiedGateInId() { return occupiedGateInId; }
    public void setOccupiedGateInId(Long occupiedGateInId) { this.occupiedGateInId = occupiedGateInId; }
    public String getOccupiedContainerNo() { return occupiedContainerNo; }
    public void setOccupiedContainerNo(String occupiedContainerNo) { this.occupiedContainerNo = occupiedContainerNo; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
