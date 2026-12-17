package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "depot_gate_in")
public class DepotGateIn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "dgi_id")
    private Long dgiId;

    @Column(name = "dgi_serial_no", nullable = false, unique = true, length = 40)
    private String dgiSerialNo;

    @Column(name = "dgi_eir_number", nullable = false, unique = true, length = 40)
    private String dgiEirNumber;

    @Column(name = "dgi_dp_id")
    private Long dgiDpId;

    @Column(name = "dgi_depot_name", length = 150)
    private String dgiDepotName;

    @Column(name = "dgi_date", nullable = false)
    private LocalDate dgiDate;

    @Column(name = "dgi_time", nullable = false, length = 10)
    private String dgiTime = "09:00";

    @Column(name = "dgi_con_number", nullable = false, length = 20)
    private String dgiConNumber;

    @Column(name = "dgi_con_size")
    private Long dgiConSize;

    @Column(name = "dgi_con_size_code", nullable = false, length = 30)
    private String dgiConSizeCode;

    @Column(name = "dgi_move_id")
    private Long dgiMoveId;

    @Column(name = "dgi_move_code", nullable = false, length = 30)
    private String dgiMoveCode;

    @Column(name = "dgi_bkg_number", nullable = false, length = 60)
    private String dgiBkgNumber;

    @Column(name = "dgi_dmg_status")
    private Long dgiDmgStatus;

    @Column(name = "dgi_dmg_status_code", nullable = false, length = 30)
    private String dgiDmgStatusCode;

    @Column(name = "dgi_do_not_lift", nullable = false)
    private boolean dgiDoNotLift = false;

    @Column(name = "dgi_gross_wgt", precision = 12, scale = 2)
    private BigDecimal dgiGrossWgt = BigDecimal.ZERO;

    @Column(name = "dgi_tare_wgt", precision = 12, scale = 2)
    private BigDecimal dgiTareWgt = BigDecimal.ZERO;

    @Column(name = "dgi_payload", precision = 12, scale = 2)
    private BigDecimal dgiPayload = BigDecimal.ZERO;

    @Column(name = "dgi_grade", length = 20)
    private String dgiGrade = "C/W";

    @Column(name = "dgi_line_name", length = 120)
    private String dgiLineName = "HUB&LINKS";

    @Column(name = "dgi_customer_name", length = 150)
    private String dgiCustomerName = "OFB TECH";

    @Column(name = "dgi_vehicle_no", length = 40)
    private String dgiVehicleNo = "TN04AS5762";

    @Column(name = "dgi_driver_name", length = 100)
    private String dgiDriverName = "Depot Driver";

    @Column(name = "dgi_transporter", length = 120)
    private String dgiTransporter = "SVT";

    @Column(name = "dgi_seal_no", length = 50)
    private String dgiSealNo;

    @Column(name = "dgi_yard_slot", length = 30)
    private String dgiYardSlot = "A-01-1";

    @Column(name = "dgi_status", nullable = false, length = 40)
    private String dgiStatus = "IN_YARD";

    @Column(name = "dgi_remarks", columnDefinition = "TEXT")
    private String dgiRemarks;

    @Column(name = "container_id")
    private Long containerId;

    @Column(name = "visit_id")
    private Long visitId;

    @Column(name = "ownership_type", nullable = false, length = 30)
    private String ownershipType = "COC";

    @Column(name = "mfg_year")
    private Integer mfgYear;

    @Column(name = "container_size", length = 10)
    private String containerSize;

    @Column(name = "container_type", length = 20)
    private String containerType;

    @Column(name = "trailer_no", length = 40)
    private String trailerNo;

    @Column(name = "driver_phone", length = 30)
    private String driverPhone;

    @Column(name = "gate_operator", length = 120)
    private String gateOperator;

    @Column(name = "non_iso_override", nullable = false)
    private boolean nonIsoOverride = false;

    @Column(name = "non_iso_reason", columnDefinition = "TEXT")
    private String nonIsoReason;

    @Column(name = "weight_unit", nullable = false, length = 10)
    private String weightUnit = "KG";

    @Column(name = "survey_status", nullable = false, length = 30)
    private String surveyStatus = "PENDING_SURVEY";

    @Column(name = "qc_approved", nullable = false)
    private boolean qcApproved = false;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @Column(name = "dgi_created_by")
    private Long dgiCreatedBy;

    @Column(name = "dgi_created_by_name", length = 120)
    private String dgiCreatedByName;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getDgiId() { return dgiId; }
    public void setDgiId(Long dgiId) { this.dgiId = dgiId; }
    public String getDgiSerialNo() { return dgiSerialNo; }
    public void setDgiSerialNo(String dgiSerialNo) { this.dgiSerialNo = dgiSerialNo; }
    public String getDgiEirNumber() { return dgiEirNumber; }
    public void setDgiEirNumber(String dgiEirNumber) { this.dgiEirNumber = dgiEirNumber; }
    public Long getDgiDpId() { return dgiDpId; }
    public void setDgiDpId(Long dgiDpId) { this.dgiDpId = dgiDpId; }
    public String getDgiDepotName() { return dgiDepotName; }
    public void setDgiDepotName(String dgiDepotName) { this.dgiDepotName = dgiDepotName; }
    public LocalDate getDgiDate() { return dgiDate; }
    public void setDgiDate(LocalDate dgiDate) { this.dgiDate = dgiDate; }
    public String getDgiTime() { return dgiTime; }
    public void setDgiTime(String dgiTime) { this.dgiTime = dgiTime; }
    public String getDgiConNumber() { return dgiConNumber; }
    public void setDgiConNumber(String dgiConNumber) { this.dgiConNumber = dgiConNumber; }
    public Long getDgiConSize() { return dgiConSize; }
    public void setDgiConSize(Long dgiConSize) { this.dgiConSize = dgiConSize; }
    public String getDgiConSizeCode() { return dgiConSizeCode; }
    public void setDgiConSizeCode(String dgiConSizeCode) { this.dgiConSizeCode = dgiConSizeCode; }
    public Long getDgiMoveId() { return dgiMoveId; }
    public void setDgiMoveId(Long dgiMoveId) { this.dgiMoveId = dgiMoveId; }
    public String getDgiMoveCode() { return dgiMoveCode; }
    public void setDgiMoveCode(String dgiMoveCode) { this.dgiMoveCode = dgiMoveCode; }
    public String getDgiBkgNumber() { return dgiBkgNumber; }
    public void setDgiBkgNumber(String dgiBkgNumber) { this.dgiBkgNumber = dgiBkgNumber; }
    public Long getDgiDmgStatus() { return dgiDmgStatus; }
    public void setDgiDmgStatus(Long dgiDmgStatus) { this.dgiDmgStatus = dgiDmgStatus; }
    public String getDgiDmgStatusCode() { return dgiDmgStatusCode; }
    public void setDgiDmgStatusCode(String dgiDmgStatusCode) { this.dgiDmgStatusCode = dgiDmgStatusCode; }
    public boolean isDgiDoNotLift() { return dgiDoNotLift; }
    public void setDgiDoNotLift(boolean dgiDoNotLift) { this.dgiDoNotLift = dgiDoNotLift; }
    public BigDecimal getDgiGrossWgt() { return dgiGrossWgt; }
    public void setDgiGrossWgt(BigDecimal dgiGrossWgt) { this.dgiGrossWgt = dgiGrossWgt; }
    public BigDecimal getDgiTareWgt() { return dgiTareWgt; }
    public void setDgiTareWgt(BigDecimal dgiTareWgt) { this.dgiTareWgt = dgiTareWgt; }
    public BigDecimal getDgiPayload() { return dgiPayload; }
    public void setDgiPayload(BigDecimal dgiPayload) { this.dgiPayload = dgiPayload; }
    public String getDgiGrade() { return dgiGrade; }
    public void setDgiGrade(String dgiGrade) { this.dgiGrade = dgiGrade; }
    public String getDgiLineName() { return dgiLineName; }
    public void setDgiLineName(String dgiLineName) { this.dgiLineName = dgiLineName; }
    public String getDgiCustomerName() { return dgiCustomerName; }
    public void setDgiCustomerName(String dgiCustomerName) { this.dgiCustomerName = dgiCustomerName; }
    public String getDgiVehicleNo() { return dgiVehicleNo; }
    public void setDgiVehicleNo(String dgiVehicleNo) { this.dgiVehicleNo = dgiVehicleNo; }
    public String getDgiDriverName() { return dgiDriverName; }
    public void setDgiDriverName(String dgiDriverName) { this.dgiDriverName = dgiDriverName; }
    public String getDgiTransporter() { return dgiTransporter; }
    public void setDgiTransporter(String dgiTransporter) { this.dgiTransporter = dgiTransporter; }
    public String getDgiSealNo() { return dgiSealNo; }
    public void setDgiSealNo(String dgiSealNo) { this.dgiSealNo = dgiSealNo; }
    public String getDgiYardSlot() { return dgiYardSlot; }
    public void setDgiYardSlot(String dgiYardSlot) { this.dgiYardSlot = dgiYardSlot; }
    public String getDgiStatus() { return dgiStatus; }
    public void setDgiStatus(String dgiStatus) { this.dgiStatus = dgiStatus; }
    public String getDgiRemarks() { return dgiRemarks; }
    public void setDgiRemarks(String dgiRemarks) { this.dgiRemarks = dgiRemarks; }
    public Long getDgiCreatedBy() { return dgiCreatedBy; }
    public void setDgiCreatedBy(Long dgiCreatedBy) { this.dgiCreatedBy = dgiCreatedBy; }
    public String getDgiCreatedByName() { return dgiCreatedByName; }
    public void setDgiCreatedByName(String dgiCreatedByName) { this.dgiCreatedByName = dgiCreatedByName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getContainerId() { return containerId; }
    public void setContainerId(Long containerId) { this.containerId = containerId; }
    public Long getVisitId() { return visitId; }
    public void setVisitId(Long visitId) { this.visitId = visitId; }
    public String getOwnershipType() { return ownershipType; }
    public void setOwnershipType(String ownershipType) { this.ownershipType = ownershipType; }
    public Integer getMfgYear() { return mfgYear; }
    public void setMfgYear(Integer mfgYear) { this.mfgYear = mfgYear; }
    public String getContainerSize() { return containerSize; }
    public void setContainerSize(String containerSize) { this.containerSize = containerSize; }
    public String getContainerType() { return containerType; }
    public void setContainerType(String containerType) { this.containerType = containerType; }
    public String getTrailerNo() { return trailerNo; }
    public void setTrailerNo(String trailerNo) { this.trailerNo = trailerNo; }
    public String getDriverPhone() { return driverPhone; }
    public void setDriverPhone(String driverPhone) { this.driverPhone = driverPhone; }
    public String getGateOperator() { return gateOperator; }
    public void setGateOperator(String gateOperator) { this.gateOperator = gateOperator; }
    public boolean isNonIsoOverride() { return nonIsoOverride; }
    public void setNonIsoOverride(boolean nonIsoOverride) { this.nonIsoOverride = nonIsoOverride; }
    public String getNonIsoReason() { return nonIsoReason; }
    public void setNonIsoReason(String nonIsoReason) { this.nonIsoReason = nonIsoReason; }
    public String getWeightUnit() { return weightUnit; }
    public void setWeightUnit(String weightUnit) { this.weightUnit = weightUnit; }
    public String getSurveyStatus() { return surveyStatus; }
    public void setSurveyStatus(String surveyStatus) { this.surveyStatus = surveyStatus; }
    public boolean isQcApproved() { return qcApproved; }
    public void setQcApproved(boolean qcApproved) { this.qcApproved = qcApproved; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
