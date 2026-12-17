package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "mnr_location_masters")
public class MnrLocationMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "location_id")
    private Long locationId;

    @Column(name = "location_code", nullable = false, unique = true, length = 20)
    private String locationCode;

    @Column(name = "location_name", nullable = false, length = 120)
    private String locationName;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getLocationId() { return locationId; }
    public void setLocationId(Long locationId) { this.locationId = locationId; }
    public String getLocationCode() { return locationCode; }
    public void setLocationCode(String locationCode) { this.locationCode = locationCode; }
    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
