package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "mnr_component_masters")
public class MnrComponentMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "component_id")
    private Long componentId;

    @Column(name = "component_code", nullable = false, unique = true, length = 20)
    private String componentCode;

    @Column(name = "component_name", nullable = false, length = 120)
    private String componentName;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getComponentId() { return componentId; }
    public void setComponentId(Long componentId) { this.componentId = componentId; }
    public String getComponentCode() { return componentCode; }
    public void setComponentCode(String componentCode) { this.componentCode = componentCode; }
    public String getComponentName() { return componentName; }
    public void setComponentName(String componentName) { this.componentName = componentName; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
