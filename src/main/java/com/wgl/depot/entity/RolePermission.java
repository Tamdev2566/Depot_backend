package com.wgl.depot.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "role_permissions")
public class RolePermission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "perm_id")
    private Long permId;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "module_key", nullable = false, length = 50)
    private String moduleKey;

    @Column(name = "access_level", nullable = false, length = 20)
    private String accessLevel = "NONE";

    public Long getPermId() { return permId; }
    public void setPermId(Long permId) { this.permId = permId; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getModuleKey() { return moduleKey; }
    public void setModuleKey(String moduleKey) { this.moduleKey = moduleKey; }
    public String getAccessLevel() { return accessLevel; }
    public void setAccessLevel(String accessLevel) { this.accessLevel = accessLevel; }
}
