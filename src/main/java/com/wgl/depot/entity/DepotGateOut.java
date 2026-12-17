package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "depot_gate_out")
public class DepotGateOut {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "dgo_id")
    private Long dgoId;

    @Column(name = "gate_in_id")
    private Long gateInId;

    @Column(name = "dgo_do_number", nullable = false, unique = true, length = 40)
    private String dgoDoNumber;

    @Column(name = "dgo_eir_number", nullable = false, unique = true, length = 40)
    private String dgoEirNumber;

    @Column(name = "dgo_booking_number", length = 60)
    private String dgoBookingNumber;

    @Column(name = "dgo_container_line", length = 120)
    private String dgoContainerLine;

    @Column(name = "dgo_party", length = 150)
    private String dgoParty;

    @Column(name = "dgo_do_valid_till")
    private LocalDate dgoDoValidTill;

    @Column(name = "dgo_stuffing_point", length = 150)
    private String dgoStuffingPoint;

    @Column(name = "dgo_port_of_discharge", length = 120)
    private String dgoPortOfDischarge;

    @Column(name = "dgo_out_for", length = 60)
    private String dgoOutFor;

    @Column(name = "dgo_size_type_id")
    private Long dgoSizeTypeId;

    @Column(name = "dgo_size_type_code", length = 30)
    private String dgoSizeTypeCode;

    @Column(name = "dgo_qty")
    private Integer dgoQty = 1;

    @Column(name = "dgo_container_number", nullable = false, length = 20)
    private String dgoContainerNumber;

    @Column(name = "dgo_seal_number", length = 60)
    private String dgoSealNumber;

    @Column(name = "dgo_container_type", length = 60)
    private String dgoContainerType;

    @Column(name = "dgo_truck_number", length = 40)
    private String dgoTruckNumber;

    @Column(name = "dgo_driver_name", length = 100)
    private String dgoDriverName;

    @Column(name = "dgo_transporter", length = 120)
    private String dgoTransporter;

    @Column(name = "dgo_depot_id")
    private Long dgoDepotId;

    @Column(name = "dgo_depot_name", length = 150)
    private String dgoDepotName;

    @Column(name = "dgo_out_date_time", nullable = false)
    private LocalDateTime dgoOutDateTime = LocalDateTime.now();

    @Column(name = "dgo_checked_by", nullable = false, length = 100)
    private String dgoCheckedBy;

    @Column(name = "dgo_remarks", columnDefinition = "TEXT")
    private String dgoRemarks;

    @Column(name = "dgo_created_by")
    private Long dgoCreatedBy;

    @Column(name = "allocation_id")
    private Long allocationId;

    @Column(name = "visit_id")
    private Long visitId;

    @Column(name = "driver_phone", length = 30)
    private String driverPhone;

    @Column(name = "trailer_no", length = 40)
    private String trailerNo;

    @Column(name = "financial_clearance_status", nullable = false, length = 30)
    private String financialClearanceStatus = "CLEARED";

    @Column(name = "condition_verified", nullable = false)
    private boolean conditionVerified = true;

    @Column(name = "release_authorized_by", length = 120)
    private String releaseAuthorizedBy;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getDgoId() { return dgoId; }
    public void setDgoId(Long dgoId) { this.dgoId = dgoId; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public String getDgoDoNumber() { return dgoDoNumber; }
    public void setDgoDoNumber(String dgoDoNumber) { this.dgoDoNumber = dgoDoNumber; }
    public String getDgoEirNumber() { return dgoEirNumber; }
    public void setDgoEirNumber(String dgoEirNumber) { this.dgoEirNumber = dgoEirNumber; }
    public String getDgoBookingNumber() { return dgoBookingNumber; }
    public void setDgoBookingNumber(String dgoBookingNumber) { this.dgoBookingNumber = dgoBookingNumber; }
    public String getDgoContainerLine() { return dgoContainerLine; }
    public void setDgoContainerLine(String dgoContainerLine) { this.dgoContainerLine = dgoContainerLine; }
    public String getDgoParty() { return dgoParty; }
    public void setDgoParty(String dgoParty) { this.dgoParty = dgoParty; }
    public LocalDate getDgoDoValidTill() { return dgoDoValidTill; }
    public void setDgoDoValidTill(LocalDate dgoDoValidTill) { this.dgoDoValidTill = dgoDoValidTill; }
    public String getDgoStuffingPoint() { return dgoStuffingPoint; }
    public void setDgoStuffingPoint(String dgoStuffingPoint) { this.dgoStuffingPoint = dgoStuffingPoint; }
    public String getDgoPortOfDischarge() { return dgoPortOfDischarge; }
    public void setDgoPortOfDischarge(String dgoPortOfDischarge) { this.dgoPortOfDischarge = dgoPortOfDischarge; }
    public String getDgoOutFor() { return dgoOutFor; }
    public void setDgoOutFor(String dgoOutFor) { this.dgoOutFor = dgoOutFor; }
    public Long getDgoSizeTypeId() { return dgoSizeTypeId; }
    public void setDgoSizeTypeId(Long dgoSizeTypeId) { this.dgoSizeTypeId = dgoSizeTypeId; }
    public String getDgoSizeTypeCode() { return dgoSizeTypeCode; }
    public void setDgoSizeTypeCode(String dgoSizeTypeCode) { this.dgoSizeTypeCode = dgoSizeTypeCode; }
    public Integer getDgoQty() { return dgoQty; }
    public void setDgoQty(Integer dgoQty) { this.dgoQty = dgoQty; }
    public String getDgoContainerNumber() { return dgoContainerNumber; }
    public void setDgoContainerNumber(String dgoContainerNumber) { this.dgoContainerNumber = dgoContainerNumber; }
    public String getDgoSealNumber() { return dgoSealNumber; }
    public void setDgoSealNumber(String dgoSealNumber) { this.dgoSealNumber = dgoSealNumber; }
    public String getDgoContainerType() { return dgoContainerType; }
    public void setDgoContainerType(String dgoContainerType) { this.dgoContainerType = dgoContainerType; }
    public String getDgoTruckNumber() { return dgoTruckNumber; }
    public void setDgoTruckNumber(String dgoTruckNumber) { this.dgoTruckNumber = dgoTruckNumber; }
    public String getDgoDriverName() { return dgoDriverName; }
    public void setDgoDriverName(String dgoDriverName) { this.dgoDriverName = dgoDriverName; }
    public String getDgoTransporter() { return dgoTransporter; }
    public void setDgoTransporter(String dgoTransporter) { this.dgoTransporter = dgoTransporter; }
    public Long getDgoDepotId() { return dgoDepotId; }
    public void setDgoDepotId(Long dgoDepotId) { this.dgoDepotId = dgoDepotId; }
    public String getDgoDepotName() { return dgoDepotName; }
    public void setDgoDepotName(String dgoDepotName) { this.dgoDepotName = dgoDepotName; }
    public LocalDateTime getDgoOutDateTime() { return dgoOutDateTime; }
    public void setDgoOutDateTime(LocalDateTime dgoOutDateTime) { this.dgoOutDateTime = dgoOutDateTime; }
    public String getDgoCheckedBy() { return dgoCheckedBy; }
    public void setDgoCheckedBy(String dgoCheckedBy) { this.dgoCheckedBy = dgoCheckedBy; }
    public String getDgoRemarks() { return dgoRemarks; }
    public void setDgoRemarks(String dgoRemarks) { this.dgoRemarks = dgoRemarks; }
    public Long getDgoCreatedBy() { return dgoCreatedBy; }
    public void setDgoCreatedBy(Long dgoCreatedBy) { this.dgoCreatedBy = dgoCreatedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Long getAllocationId() { return allocationId; }
    public void setAllocationId(Long allocationId) { this.allocationId = allocationId; }
    public Long getVisitId() { return visitId; }
    public void setVisitId(Long visitId) { this.visitId = visitId; }
    public String getDriverPhone() { return driverPhone; }
    public void setDriverPhone(String driverPhone) { this.driverPhone = driverPhone; }
    public String getTrailerNo() { return trailerNo; }
    public void setTrailerNo(String trailerNo) { this.trailerNo = trailerNo; }
    public String getFinancialClearanceStatus() { return financialClearanceStatus; }
    public void setFinancialClearanceStatus(String financialClearanceStatus) { this.financialClearanceStatus = financialClearanceStatus; }
    public boolean isConditionVerified() { return conditionVerified; }
    public void setConditionVerified(boolean conditionVerified) { this.conditionVerified = conditionVerified; }
    public String getReleaseAuthorizedBy() { return releaseAuthorizedBy; }
    public void setReleaseAuthorizedBy(String releaseAuthorizedBy) { this.releaseAuthorizedBy = releaseAuthorizedBy; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
