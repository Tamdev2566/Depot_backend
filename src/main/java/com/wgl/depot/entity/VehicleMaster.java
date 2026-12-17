package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "vehicle_masters")
public class VehicleMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "vehicle_id")
    private Long vehicleId;

    @Column(name = "vehicle_no", nullable = false, unique = true, length = 40)
    private String vehicleNo;

    @Column(name = "trailer_no", length = 40)
    private String trailerNo;

    @Column(name = "vehicle_type", nullable = false, length = 40)
    private String vehicleType = "40FT_TRAILER";

    @Column(name = "transporter_name", length = 120)
    private String transporterName;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public String getVehicleNo() { return vehicleNo; }
    public void setVehicleNo(String vehicleNo) { this.vehicleNo = vehicleNo; }
    public String getTrailerNo() { return trailerNo; }
    public void setTrailerNo(String trailerNo) { this.trailerNo = trailerNo; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    public String getTransporterName() { return transporterName; }
    public void setTransporterName(String transporterName) { this.transporterName = transporterName; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
