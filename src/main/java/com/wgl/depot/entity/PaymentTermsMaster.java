package com.wgl.depot.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "payment_terms_masters")
public class PaymentTermsMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "term_id")
    private Long termId;

    @Column(name = "term_code", nullable = false, unique = true, length = 30)
    private String termCode;

    @Column(name = "term_name", nullable = false, length = 100)
    private String termName;

    @Column(name = "credit_days", nullable = false)
    private Integer creditDays = 0;

    @Column(name = "require_advance", nullable = false)
    private boolean requireAdvance = false;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public Long getTermId() { return termId; }
    public void setTermId(Long termId) { this.termId = termId; }
    public String getTermCode() { return termCode; }
    public void setTermCode(String termCode) { this.termCode = termCode; }
    public String getTermName() { return termName; }
    public void setTermName(String termName) { this.termName = termName; }
    public Integer getCreditDays() { return creditDays; }
    public void setCreditDays(Integer creditDays) { this.creditDays = creditDays; }
    public boolean isRequireAdvance() { return requireAdvance; }
    public void setRequireAdvance(boolean requireAdvance) { this.requireAdvance = requireAdvance; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
