package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "container_surveys")
public class ContainerSurvey {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "survey_id")
    private Long surveyId;

    @Column(name = "gate_in_id", nullable = false)
    private Long gateInId;

    @Column(name = "container_number", nullable = false, length = 20)
    private String containerNumber;

    @Column(name = "surveyor_name", nullable = false, length = 100)
    private String surveyorName;

    @Column(name = "survey_date", nullable = false)
    private LocalDate surveyDate = LocalDate.now();

    @Column(name = "grade", length = 20)
    private String grade = "C/W";

    @Column(name = "damage_severity", length = 30)
    private String damageSeverity = "NODMG";

    @Column(name = "cleaning_required", nullable = false)
    private boolean cleaningRequired = false;

    @Column(name = "structural_ok", nullable = false)
    private boolean structuralOk = true;

    @Column(name = "findings", columnDefinition = "TEXT")
    private String findings;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "COMPLETED";

    @Column(name = "survey_number", length = 40)
    private String surveyNumber;

    @Column(name = "size_type", length = 30)
    private String sizeType;

    @Column(name = "line_name", length = 120)
    private String lineName;

    @Column(name = "customer_name", length = 150)
    private String customerName;

    @Column(name = "workflow_outcome", length = 40)
    private String workflowOutcome;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getSurveyId() { return surveyId; }
    public void setSurveyId(Long surveyId) { this.surveyId = surveyId; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public String getSurveyorName() { return surveyorName; }
    public void setSurveyorName(String surveyorName) { this.surveyorName = surveyorName; }
    public LocalDate getSurveyDate() { return surveyDate; }
    public void setSurveyDate(LocalDate surveyDate) { this.surveyDate = surveyDate; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public String getDamageSeverity() { return damageSeverity; }
    public void setDamageSeverity(String damageSeverity) { this.damageSeverity = damageSeverity; }
    public boolean isCleaningRequired() { return cleaningRequired; }
    public void setCleaningRequired(boolean cleaningRequired) { this.cleaningRequired = cleaningRequired; }
    public boolean isStructuralOk() { return structuralOk; }
    public void setStructuralOk(boolean structuralOk) { this.structuralOk = structuralOk; }
    public String getFindings() { return findings; }
    public void setFindings(String findings) { this.findings = findings; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getSurveyNumber() { return surveyNumber; }
    public void setSurveyNumber(String surveyNumber) { this.surveyNumber = surveyNumber; }
    public String getSizeType() { return sizeType; }
    public void setSizeType(String sizeType) { this.sizeType = sizeType; }
    public String getLineName() { return lineName; }
    public void setLineName(String lineName) { this.lineName = lineName; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getWorkflowOutcome() { return workflowOutcome; }
    public void setWorkflowOutcome(String workflowOutcome) { this.workflowOutcome = workflowOutcome; }
}
