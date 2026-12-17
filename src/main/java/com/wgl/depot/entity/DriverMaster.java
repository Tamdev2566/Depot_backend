package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "driver_masters")
public class DriverMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "driver_id")
    private Long driverId;

    @Column(name = "driver_code", nullable = false, unique = true, length = 30)
    private String driverCode;

    @Column(name = "driver_name", nullable = false, length = 120)
    private String driverName;

    @Column(name = "license_no", nullable = false, length = 60)
    private String licenseNo;

    @Column(name = "phone", nullable = false, length = 30)
    private String phone;

    @Column(name = "transporter_name", length = 120)
    private String transporterName;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getDriverId() { return driverId; }
    public void setDriverId(Long driverId) { this.driverId = driverId; }
    public String getDriverCode() { return driverCode; }
    public void setDriverCode(String driverCode) { this.driverCode = driverCode; }
    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }
    public String getLicenseNo() { return licenseNo; }
    public void setLicenseNo(String licenseNo) { this.licenseNo = licenseNo; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getTransporterName() { return transporterName; }
    public void setTransporterName(String transporterName) { this.transporterName = transporterName; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
