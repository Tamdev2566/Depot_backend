package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "survey_damage_items")
public class SurveyDamageItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "damage_item_id")
    private Long damageItemId;

    @Column(name = "survey_id", nullable = false)
    private Long surveyId;

    @Column(name = "component_code", nullable = false, length = 30)
    private String componentCode;

    @Column(name = "damage_code", nullable = false, length = 30)
    private String damageCode;

    @Column(name = "location_code", nullable = false, length = 30)
    private String locationCode;

    @Column(name = "panel_area", length = 30)
    private String panelArea = "FRONT";

    @Column(name = "repair_method", length = 30)
    private String repairMethod;

    @Column(name = "length_val", precision = 10, scale = 2)
    private BigDecimal lengthVal = BigDecimal.ZERO;

    @Column(name = "width_val", precision = 10, scale = 2)
    private BigDecimal widthVal = BigDecimal.ZERO;

    @Column(name = "qty", nullable = false)
    private Integer qty = 1;

    @Column(name = "measure_unit", length = 20)
    private String measureUnit = "CM";

    @Column(name = "severity", length = 30)
    private String severity = "MINOR";

    @Column(name = "responsibility", length = 20)
    private String responsibility = "USER";

    @Column(name = "repair_required", nullable = false)
    private boolean repairRequired = true;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    public Long getDamageItemId() { return damageItemId; }
    public void setDamageItemId(Long damageItemId) { this.damageItemId = damageItemId; }
    public Long getSurveyId() { return surveyId; }
    public void setSurveyId(Long surveyId) { this.surveyId = surveyId; }
    public String getComponentCode() { return componentCode; }
    public void setComponentCode(String componentCode) { this.componentCode = componentCode; }
    public String getDamageCode() { return damageCode; }
    public void setDamageCode(String damageCode) { this.damageCode = damageCode; }
    public String getLocationCode() { return locationCode; }
    public void setLocationCode(String locationCode) { this.locationCode = locationCode; }
    public String getPanelArea() { return panelArea; }
    public void setPanelArea(String panelArea) { this.panelArea = panelArea; }
    public String getRepairMethod() { return repairMethod; }
    public void setRepairMethod(String repairMethod) { this.repairMethod = repairMethod; }
    public BigDecimal getLengthVal() { return lengthVal; }
    public void setLengthVal(BigDecimal lengthVal) { this.lengthVal = lengthVal; }
    public BigDecimal getWidthVal() { return widthVal; }
    public void setWidthVal(BigDecimal widthVal) { this.widthVal = widthVal; }
    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }
    public String getMeasureUnit() { return measureUnit; }
    public void setMeasureUnit(String measureUnit) { this.measureUnit = measureUnit; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getResponsibility() { return responsibility; }
    public void setResponsibility(String responsibility) { this.responsibility = responsibility; }
    public boolean isRepairRequired() { return repairRequired; }
    public void setRepairRequired(boolean repairRequired) { this.repairRequired = repairRequired; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
