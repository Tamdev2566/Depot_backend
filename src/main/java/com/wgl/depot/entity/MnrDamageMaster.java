package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "mnr_damage_masters")
public class MnrDamageMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "damage_id")
    private Long damageId;

    @Column(name = "damage_code", nullable = false, unique = true, length = 20)
    private String damageCode;

    @Column(name = "damage_name", nullable = false, length = 120)
    private String damageName;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getDamageId() { return damageId; }
    public void setDamageId(Long damageId) { this.damageId = damageId; }
    public String getDamageCode() { return damageCode; }
    public void setDamageCode(String damageCode) { this.damageCode = damageCode; }
    public String getDamageName() { return damageName; }
    public void setDamageName(String damageName) { this.damageName = damageName; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
