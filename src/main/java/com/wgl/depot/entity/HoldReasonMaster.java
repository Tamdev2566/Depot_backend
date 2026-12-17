package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "hold_reason_masters")
public class HoldReasonMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "hold_reason_id")
    private Long holdReasonId;

    @Column(name = "hold_type", nullable = false, length = 50)
    private String holdType;

    @Column(name = "reason_code", nullable = false, unique = true, length = 30)
    private String reasonCode;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    @Column(name = "default_authority", nullable = false, length = 60)
    private String defaultAuthority = "System Admin";

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getHoldReasonId() { return holdReasonId; }
    public void setHoldReasonId(Long holdReasonId) { this.holdReasonId = holdReasonId; }
    public String getHoldType() { return holdType; }
    public void setHoldType(String holdType) { this.holdType = holdType; }
    public String getReasonCode() { return reasonCode; }
    public void setReasonCode(String reasonCode) { this.reasonCode = reasonCode; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDefaultAuthority() { return defaultAuthority; }
    public void setDefaultAuthority(String defaultAuthority) { this.defaultAuthority = defaultAuthority; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
