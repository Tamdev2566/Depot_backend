package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "depot_delivery_orders")
public class DepotDeliveryOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "do_id")
    private Long doId;

    @Column(name = "do_number", nullable = false, unique = true, length = 40)
    private String doNumber;

    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "booking_number", nullable = false, length = 60)
    private String bookingNumber;

    @Column(name = "container_line", nullable = false, length = 120)
    private String containerLine;

    @Column(name = "party", nullable = false, length = 150)
    private String party;

    @Column(name = "do_valid_till", nullable = false)
    private LocalDate doValidTill;

    @Column(name = "stuffing_point", length = 150)
    private String stuffingPoint;

    @Column(name = "port_of_discharge", length = 120)
    private String portOfDischarge;

    @Column(name = "out_for", nullable = false, length = 60)
    private String outFor = "Export";

    @Column(name = "size_type_code", nullable = false, length = 30)
    private String sizeTypeCode;

    @Column(name = "qty", nullable = false)
    private Integer qty = 1;

    @Column(name = "released_qty", nullable = false)
    private Integer releasedQty = 0;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getDoId() { return doId; }
    public void setDoId(Long doId) { this.doId = doId; }
    public String getDoNumber() { return doNumber; }
    public void setDoNumber(String doNumber) { this.doNumber = doNumber; }
    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public String getBookingNumber() { return bookingNumber; }
    public void setBookingNumber(String bookingNumber) { this.bookingNumber = bookingNumber; }
    public String getContainerLine() { return containerLine; }
    public void setContainerLine(String containerLine) { this.containerLine = containerLine; }
    public String getParty() { return party; }
    public void setParty(String party) { this.party = party; }
    public LocalDate getDoValidTill() { return doValidTill; }
    public void setDoValidTill(LocalDate doValidTill) { this.doValidTill = doValidTill; }
    public String getStuffingPoint() { return stuffingPoint; }
    public void setStuffingPoint(String stuffingPoint) { this.stuffingPoint = stuffingPoint; }
    public String getPortOfDischarge() { return portOfDischarge; }
    public void setPortOfDischarge(String portOfDischarge) { this.portOfDischarge = portOfDischarge; }
    public String getOutFor() { return outFor; }
    public void setOutFor(String outFor) { this.outFor = outFor; }
    public String getSizeTypeCode() { return sizeTypeCode; }
    public void setSizeTypeCode(String sizeTypeCode) { this.sizeTypeCode = sizeTypeCode; }
    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }
    public Integer getReleasedQty() { return releasedQty; }
    public void setReleasedQty(Integer releasedQty) { this.releasedQty = releasedQty; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
