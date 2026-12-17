package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "depot_movement_logs")
public class DepotMovementLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long logId;

    @Column(name = "gate_in_id")
    private Long gateInId;

    @Column(name = "gate_out_id")
    private Long gateOutId;

    @Column(name = "depot_name", nullable = false, length = 150)
    private String depotName;

    @Column(name = "gate_type", nullable = false, length = 10)
    private String gateType;

    @Column(name = "truck_number", length = 40)
    private String truckNumber;

    @Column(name = "container_number", nullable = false, length = 20)
    private String containerNumber;

    @Column(name = "iso_type", length = 30)
    private String isoType;

    @Column(name = "driver_name", length = 100)
    private String driverName;

    @Column(name = "movement_date", nullable = false)
    private LocalDate movementDate;

    @Column(name = "movement_time", nullable = false, length = 10)
    private String movementTime;

    @Column(name = "eir_number", nullable = false, length = 40)
    private String eirNumber;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "Completed";

    @Column(name = "seal_number", length = 60)
    private String sealNumber;

    @Column(name = "booking_number", length = 60)
    private String bookingNumber;

    @Column(name = "line_name", length = 120)
    private String lineName;

    @Column(name = "party_name", length = 150)
    private String partyName;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getLogId() { return logId; }
    public void setLogId(Long logId) { this.logId = logId; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public Long getGateOutId() { return gateOutId; }
    public void setGateOutId(Long gateOutId) { this.gateOutId = gateOutId; }
    public String getDepotName() { return depotName; }
    public void setDepotName(String depotName) { this.depotName = depotName; }
    public String getGateType() { return gateType; }
    public void setGateType(String gateType) { this.gateType = gateType; }
    public String getTruckNumber() { return truckNumber; }
    public void setTruckNumber(String truckNumber) { this.truckNumber = truckNumber; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public String getIsoType() { return isoType; }
    public void setIsoType(String isoType) { this.isoType = isoType; }
    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }
    public LocalDate getMovementDate() { return movementDate; }
    public void setMovementDate(LocalDate movementDate) { this.movementDate = movementDate; }
    public String getMovementTime() { return movementTime; }
    public void setMovementTime(String movementTime) { this.movementTime = movementTime; }
    public String getEirNumber() { return eirNumber; }
    public void setEirNumber(String eirNumber) { this.eirNumber = eirNumber; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSealNumber() { return sealNumber; }
    public void setSealNumber(String sealNumber) { this.sealNumber = sealNumber; }
    public String getBookingNumber() { return bookingNumber; }
    public void setBookingNumber(String bookingNumber) { this.bookingNumber = bookingNumber; }
    public String getLineName() { return lineName; }
    public void setLineName(String lineName) { this.lineName = lineName; }
    public String getPartyName() { return partyName; }
    public void setPartyName(String partyName) { this.partyName = partyName; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
