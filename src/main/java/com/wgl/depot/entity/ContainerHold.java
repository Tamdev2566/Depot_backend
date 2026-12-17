package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "container_holds")
public class ContainerHold {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "hold_record_id")
    private Long holdRecordId;

    @Column(name = "hold_ref_no", nullable = false, unique = true, length = 40)
    private String holdRefNo;

    @Column(name = "gate_in_id", nullable = false)
    private Long gateInId;

    @Column(name = "container_number", nullable = false, length = 20)
    private String containerNumber;

    @Column(name = "hold_type", nullable = false, length = 50)
    private String holdType;

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "applied_by", length = 120)
    private String appliedBy;

    @Column(name = "applied_at", nullable = false)
    private LocalDateTime appliedAt = LocalDateTime.now();

    @Column(name = "supporting_doc_name", length = 255)
    private String supportingDocName;

    @Column(name = "supporting_doc_data", columnDefinition = "TEXT")
    private String supportingDocData;

    @Column(name = "release_authority", length = 60)
    private String releaseAuthority = "System Admin";

    @Column(name = "released_by", length = 120)
    private String releasedBy;

    @Column(name = "released_at")
    private LocalDateTime releasedAt;

    @Column(name = "release_remarks", columnDefinition = "TEXT")
    private String releaseRemarks;

    public Long getHoldRecordId() { return holdRecordId; }
    public void setHoldRecordId(Long holdRecordId) { this.holdRecordId = holdRecordId; }
    public String getHoldRefNo() { return holdRefNo; }
    public void setHoldRefNo(String holdRefNo) { this.holdRefNo = holdRefNo; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public String getHoldType() { return holdType; }
    public void setHoldType(String holdType) { this.holdType = holdType; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAppliedBy() { return appliedBy; }
    public void setAppliedBy(String appliedBy) { this.appliedBy = appliedBy; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
    public String getSupportingDocName() { return supportingDocName; }
    public void setSupportingDocName(String supportingDocName) { this.supportingDocName = supportingDocName; }
    public String getSupportingDocData() { return supportingDocData; }
    public void setSupportingDocData(String supportingDocData) { this.supportingDocData = supportingDocData; }
    public String getReleaseAuthority() { return releaseAuthority; }
    public void setReleaseAuthority(String releaseAuthority) { this.releaseAuthority = releaseAuthority; }
    public String getReleasedBy() { return releasedBy; }
    public void setReleasedBy(String releasedBy) { this.releasedBy = releasedBy; }
    public LocalDateTime getReleasedAt() { return releasedAt; }
    public void setReleasedAt(LocalDateTime releasedAt) { this.releasedAt = releasedAt; }
    public String getReleaseRemarks() { return releaseRemarks; }
    public void setReleaseRemarks(String releaseRemarks) { this.releaseRemarks = releaseRemarks; }
}
