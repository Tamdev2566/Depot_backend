package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "action_permissions")
public class ActionPermission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "action_perm_id")
    private Long actionPermId;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "module_key", nullable = false, length = 50)
    private String moduleKey;

    @Column(name = "can_view", nullable = false)
    private boolean canView = false;

    @Column(name = "can_create", nullable = false)
    private boolean canCreate = false;

    @Column(name = "can_edit", nullable = false)
    private boolean canEdit = false;

    @Column(name = "can_delete_draft", nullable = false)
    private boolean canDeleteDraft = false;

    @Column(name = "can_approve", nullable = false)
    private boolean canApprove = false;

    @Column(name = "can_reject", nullable = false)
    private boolean canReject = false;

    @Column(name = "can_cancel", nullable = false)
    private boolean canCancel = false;

    @Column(name = "can_export", nullable = false)
    private boolean canExport = false;

    @Column(name = "can_print", nullable = false)
    private boolean canPrint = false;

    @Column(name = "can_import", nullable = false)
    private boolean canImport = false;

    @Column(name = "can_release_hold", nullable = false)
    private boolean canReleaseHold = false;

    @Column(name = "can_override", nullable = false)
    private boolean canOverride = false;

    @Column(name = "can_view_financial", nullable = false)
    private boolean canViewFinancial = false;

    public Long getActionPermId() { return actionPermId; }
    public void setActionPermId(Long actionPermId) { this.actionPermId = actionPermId; }
    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }
    public String getModuleKey() { return moduleKey; }
    public void setModuleKey(String moduleKey) { this.moduleKey = moduleKey; }
    public boolean isCanView() { return canView; }
    public void setCanView(boolean canView) { this.canView = canView; }
    public boolean isCanCreate() { return canCreate; }
    public void setCanCreate(boolean canCreate) { this.canCreate = canCreate; }
    public boolean isCanEdit() { return canEdit; }
    public void setCanEdit(boolean canEdit) { this.canEdit = canEdit; }
    public boolean isCanDeleteDraft() { return canDeleteDraft; }
    public void setCanDeleteDraft(boolean canDeleteDraft) { this.canDeleteDraft = canDeleteDraft; }
    public boolean isCanApprove() { return canApprove; }
    public void setCanApprove(boolean canApprove) { this.canApprove = canApprove; }
    public boolean isCanReject() { return canReject; }
    public void setCanReject(boolean canReject) { this.canReject = canReject; }
    public boolean isCanCancel() { return canCancel; }
    public void setCanCancel(boolean canCancel) { this.canCancel = canCancel; }
    public boolean isCanExport() { return canExport; }
    public void setCanExport(boolean canExport) { this.canExport = canExport; }
    public boolean isCanPrint() { return canPrint; }
    public void setCanPrint(boolean canPrint) { this.canPrint = canPrint; }
    public boolean isCanImport() { return canImport; }
    public void setCanImport(boolean canImport) { this.canImport = canImport; }
    public boolean isCanReleaseHold() { return canReleaseHold; }
    public void setCanReleaseHold(boolean canReleaseHold) { this.canReleaseHold = canReleaseHold; }
    public boolean isCanOverride() { return canOverride; }
    public void setCanOverride(boolean canOverride) { this.canOverride = canOverride; }
    public boolean isCanViewFinancial() { return canViewFinancial; }
    public void setCanViewFinancial(boolean canViewFinancial) { this.canViewFinancial = canViewFinancial; }
}
