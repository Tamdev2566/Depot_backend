package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "port_masters")
public class PortMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "port_id")
    private Long portId;

    @Column(name = "port_code", nullable = false, unique = true, length = 20)
    private String portCode;

    @Column(name = "port_name", nullable = false, length = 120)
    private String portName;

    @Column(name = "country", nullable = false, length = 80)
    private String country;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getPortId() { return portId; }
    public void setPortId(Long portId) { this.portId = portId; }
    public String getPortCode() { return portCode; }
    public void setPortCode(String portCode) { this.portCode = portCode; }
    public String getPortName() { return portName; }
    public void setPortName(String portName) { this.portName = portName; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
