package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "transporter_masters")
public class TransporterMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "transporter_id")
    private Long transporterId;

    @Column(name = "transporter_code", nullable = false, unique = true, length = 40)
    private String transporterCode;

    @Column(name = "transporter_name", nullable = false, length = 150)
    private String transporterName;

    @Column(name = "contact_person", length = 100)
    private String contactPerson;

    @Column(name = "phone", length = 40)
    private String phone;

    @Column(name = "fleet_size")
    private Integer fleetSize = 10;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getTransporterId() { return transporterId; }
    public void setTransporterId(Long transporterId) { this.transporterId = transporterId; }
    public String getTransporterCode() { return transporterCode; }
    public void setTransporterCode(String transporterCode) { this.transporterCode = transporterCode; }
    public String getTransporterName() { return transporterName; }
    public void setTransporterName(String transporterName) { this.transporterName = transporterName; }
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Integer getFleetSize() { return fleetSize; }
    public void setFleetSize(Integer fleetSize) { this.fleetSize = fleetSize; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
