package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "yard_blocks")
public class YardBlock {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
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

    @Column(name = "max_bays", nullable = false)
    private Integer maxBays = 6;

    @Column(name = "max_rows", nullable = false)
    private Integer maxRows = 4;

    @Column(name = "max_tiers", nullable = false)
    private Integer maxTiers = 3;

    @Column(name = "allowed_line", length = 120)
    private String allowedLine;

    @Column(name = "allowed_size", length = 20)
    private String allowedSize;

    @Column(name = "reefer_enabled", nullable = false)
    private boolean reeferEnabled = false;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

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
    public Integer getMaxBays() { return maxBays; }
    public void setMaxBays(Integer maxBays) { this.maxBays = maxBays; }
    public Integer getMaxRows() { return maxRows; }
    public void setMaxRows(Integer maxRows) { this.maxRows = maxRows; }
    public Integer getMaxTiers() { return maxTiers; }
    public void setMaxTiers(Integer maxTiers) { this.maxTiers = maxTiers; }
    public String getAllowedLine() { return allowedLine; }
    public void setAllowedLine(String allowedLine) { this.allowedLine = allowedLine; }
    public String getAllowedSize() { return allowedSize; }
    public void setAllowedSize(String allowedSize) { this.allowedSize = allowedSize; }
    public boolean isReeferEnabled() { return reeferEnabled; }
    public void setReeferEnabled(boolean reeferEnabled) { this.reeferEnabled = reeferEnabled; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
