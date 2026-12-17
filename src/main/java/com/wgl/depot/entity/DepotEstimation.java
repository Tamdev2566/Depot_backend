package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "depot_estimations")
public class DepotEstimation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "est_id")
    private Long estId;

    @Column(name = "estimate_no", nullable = false, unique = true, length = 40)
    private String estimateNo;

    @Column(name = "gate_in_id", nullable = false)
    private Long gateInId;

    @Column(name = "container_number", nullable = false, length = 20)
    private String containerNumber;

    @Column(name = "size_type", nullable = false, length = 30)
    private String sizeType;

    @Column(name = "line_name", length = 120)
    private String lineName;

    @Column(name = "in_date_time", length = 40)
    private String inDateTime;

    @Column(name = "in_party", length = 150)
    private String inParty;

    @Column(name = "in_grade", length = 30)
    private String inGrade;

    @Column(name = "in_damage", length = 30)
    private String inDamage;

    @Column(name = "container_status", nullable = false, length = 20)
    private String containerStatus = "AV";

    @Column(name = "workflow_status", nullable = false, length = 30)
    private String workflowStatus = "DRAFT";

    @Column(name = "user_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal userCost = BigDecimal.ZERO;

    @Column(name = "owner_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal ownerCost = BigDecimal.ZERO;

    @Column(name = "xdmg_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal xdmgCost = BigDecimal.ZERO;

    @Column(name = "cleaning_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal cleaningCost = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "tax_rate", nullable = false, precision = 6, scale = 2)
    private BigDecimal taxRate = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "additional_charges", nullable = false, precision = 12, scale = 2)
    private BigDecimal additionalCharges = BigDecimal.ZERO;

    @Column(name = "submitted_by", length = 120)
    private String submittedBy;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "billed_invoice_no", length = 60)
    private String billedInvoiceNo;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "revision_no", nullable = false)
    private Integer revisionNo = 1;

    @Column(name = "revision_reason", columnDefinition = "TEXT")
    private String revisionReason;

    @Column(name = "rejected_reason", columnDefinition = "TEXT")
    private String rejectedReason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @OneToMany(mappedBy = "estimation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("itemId ASC")
    private List<DepotEstimationItem> items = new ArrayList<>();

    public Long getEstId() { return estId; }
    public void setEstId(Long estId) { this.estId = estId; }
    public String getEstimateNo() { return estimateNo; }
    public void setEstimateNo(String estimateNo) { this.estimateNo = estimateNo; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public String getSizeType() { return sizeType; }
    public void setSizeType(String sizeType) { this.sizeType = sizeType; }
    public String getLineName() { return lineName; }
    public void setLineName(String lineName) { this.lineName = lineName; }
    public String getInDateTime() { return inDateTime; }
    public void setInDateTime(String inDateTime) { this.inDateTime = inDateTime; }
    public String getInParty() { return inParty; }
    public void setInParty(String inParty) { this.inParty = inParty; }
    public String getInGrade() { return inGrade; }
    public void setInGrade(String inGrade) { this.inGrade = inGrade; }
    public String getInDamage() { return inDamage; }
    public void setInDamage(String inDamage) { this.inDamage = inDamage; }
    public String getContainerStatus() { return containerStatus; }
    public void setContainerStatus(String containerStatus) { this.containerStatus = containerStatus; }
    public String getWorkflowStatus() { return workflowStatus; }
    public void setWorkflowStatus(String workflowStatus) { this.workflowStatus = workflowStatus; }
    public BigDecimal getUserCost() { return userCost; }
    public void setUserCost(BigDecimal userCost) { this.userCost = userCost; }
    public BigDecimal getOwnerCost() { return ownerCost; }
    public void setOwnerCost(BigDecimal ownerCost) { this.ownerCost = ownerCost; }
    public BigDecimal getXdmgCost() { return xdmgCost; }
    public void setXdmgCost(BigDecimal xdmgCost) { this.xdmgCost = xdmgCost; }
    public BigDecimal getCleaningCost() { return cleaningCost; }
    public void setCleaningCost(BigDecimal cleaningCost) { this.cleaningCost = cleaningCost; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
    public Integer getRevisionNo() { return revisionNo; }
    public void setRevisionNo(Integer revisionNo) { this.revisionNo = revisionNo; }
    public String getRevisionReason() { return revisionReason; }
    public void setRevisionReason(String revisionReason) { this.revisionReason = revisionReason; }
    public String getRejectedReason() { return rejectedReason; }
    public void setRejectedReason(String rejectedReason) { this.rejectedReason = rejectedReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<DepotEstimationItem> getItems() { return items; }
    public void setItems(List<DepotEstimationItem> items) { this.items = items; }
    public BigDecimal getTaxRate() { return taxRate; }
    public void setTaxRate(BigDecimal taxRate) { this.taxRate = taxRate; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }
    public BigDecimal getAdditionalCharges() { return additionalCharges; }
    public void setAdditionalCharges(BigDecimal additionalCharges) { this.additionalCharges = additionalCharges; }
    public String getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(String submittedBy) { this.submittedBy = submittedBy; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public String getBilledInvoiceNo() { return billedInvoiceNo; }
    public void setBilledInvoiceNo(String billedInvoiceNo) { this.billedInvoiceNo = billedInvoiceNo; }
}
