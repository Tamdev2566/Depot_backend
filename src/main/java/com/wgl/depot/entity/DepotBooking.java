package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "depot_bookings")
public class DepotBooking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "booking_number", nullable = false, unique = true, length = 60)
    private String bookingNumber;

    @Column(name = "container_line", nullable = false, length = 120)
    private String containerLine;

    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;

    @Column(name = "size_type_code", nullable = false, length = 30)
    private String sizeTypeCode;

    @Column(name = "booked_qty", nullable = false)
    private Integer bookedQty = 1;

    @Column(name = "released_qty", nullable = false)
    private Integer releasedQty = 0;

    @Column(name = "valid_till", nullable = false)
    private LocalDate validTill;

    @Column(name = "stuffing_point", length = 150)
    private String stuffingPoint;

    @Column(name = "port_of_discharge", length = 120)
    private String portOfDischarge;

    @Column(name = "out_for", nullable = false, length = 60)
    private String outFor = "Export";

    @Column(name = "status", nullable = false, length = 30)
    private String status = "OPEN";

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "container_size", length = 10)
    private String containerSize;

    @Column(name = "container_type", length = 20)
    private String containerType;

    @Column(name = "required_grade", nullable = false, length = 20)
    private String requiredGrade = "ANY";

    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate = LocalDate.now();

    @Column(name = "depot_id")
    private Long depotId;

    @Column(name = "depot_name", length = 150)
    private String depotName;

    @Column(name = "do_reference", length = 60)
    private String doReference;

    @Column(name = "special_instructions", columnDefinition = "TEXT")
    private String specialInstructions;

    @Column(name = "reserved_qty", nullable = false)
    private Integer reservedQty = 0;

    @Column(name = "amended_reason", columnDefinition = "TEXT")
    private String amendedReason;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @Column(name = "updated_by", length = 120)
    private String updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public String getBookingNumber() { return bookingNumber; }
    public void setBookingNumber(String bookingNumber) { this.bookingNumber = bookingNumber; }
    public String getContainerLine() { return containerLine; }
    public void setContainerLine(String containerLine) { this.containerLine = containerLine; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getSizeTypeCode() { return sizeTypeCode; }
    public void setSizeTypeCode(String sizeTypeCode) { this.sizeTypeCode = sizeTypeCode; }
    public Integer getBookedQty() { return bookedQty; }
    public void setBookedQty(Integer bookedQty) { this.bookedQty = bookedQty; }
    public Integer getReleasedQty() { return releasedQty; }
    public void setReleasedQty(Integer releasedQty) { this.releasedQty = releasedQty; }
    public LocalDate getValidTill() { return validTill; }
    public void setValidTill(LocalDate validTill) { this.validTill = validTill; }
    public String getStuffingPoint() { return stuffingPoint; }
    public void setStuffingPoint(String stuffingPoint) { this.stuffingPoint = stuffingPoint; }
    public String getPortOfDischarge() { return portOfDischarge; }
    public void setPortOfDischarge(String portOfDischarge) { this.portOfDischarge = portOfDischarge; }
    public String getOutFor() { return outFor; }
    public void setOutFor(String outFor) { this.outFor = outFor; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getContainerSize() { return containerSize; }
    public void setContainerSize(String containerSize) { this.containerSize = containerSize; }
    public String getContainerType() { return containerType; }
    public void setContainerType(String containerType) { this.containerType = containerType; }
    public String getRequiredGrade() { return requiredGrade; }
    public void setRequiredGrade(String requiredGrade) { this.requiredGrade = requiredGrade; }
    public LocalDate getBookingDate() { return bookingDate; }
    public void setBookingDate(LocalDate bookingDate) { this.bookingDate = bookingDate; }
    public Long getDepotId() { return depotId; }
    public void setDepotId(Long depotId) { this.depotId = depotId; }
    public String getDepotName() { return depotName; }
    public void setDepotName(String depotName) { this.depotName = depotName; }
    public String getDoReference() { return doReference; }
    public void setDoReference(String doReference) { this.doReference = doReference; }
    public String getSpecialInstructions() { return specialInstructions; }
    public void setSpecialInstructions(String specialInstructions) { this.specialInstructions = specialInstructions; }
    public Integer getReservedQty() { return reservedQty; }
    public void setReservedQty(Integer reservedQty) { this.reservedQty = reservedQty; }
    public String getAmendedReason() { return amendedReason; }
    public void setAmendedReason(String amendedReason) { this.amendedReason = amendedReason; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
