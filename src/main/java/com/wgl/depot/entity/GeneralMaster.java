package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "general_masters")
public class GeneralMaster {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "gm_id")
    private Long gmId;

    @Column(name = "gm_reference_code", nullable = false, length = 80)
    private String gmReferenceCode;

    @Column(name = "gm_code", nullable = false, length = 50)
    private String gmCode;

    @Column(name = "gm_name", nullable = false, length = 150)
    private String gmName;

    @Column(name = "gm_description", length = 255)
    private String gmDescription;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getGmId() { return gmId; }
    public void setGmId(Long gmId) { this.gmId = gmId; }
    public String getGmReferenceCode() { return gmReferenceCode; }
    public void setGmReferenceCode(String gmReferenceCode) { this.gmReferenceCode = gmReferenceCode; }
    public String getGmCode() { return gmCode; }
    public void setGmCode(String gmCode) { this.gmCode = gmCode; }
    public String getGmName() { return gmName; }
    public void setGmName(String gmName) { this.gmName = gmName; }
    public String getGmDescription() { return gmDescription; }
    public void setGmDescription(String gmDescription) { this.gmDescription = gmDescription; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
