package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "edi_transactions")
public class EdiTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "edi_id")
    private Long ediId;

    @Column(name = "message_ref_no", nullable = false, unique = true, length = 60)
    private String messageRefNo;

    @Column(name = "message_type", nullable = false, length = 20)
    private String messageType;

    @Column(name = "shipping_line", nullable = false, length = 120)
    private String shippingLine;

    @Column(name = "sender_id", nullable = false, length = 60)
    private String senderId;

    @Column(name = "receiver_id", nullable = false, length = 60)
    private String receiverId;

    @Column(name = "container_number", length = 20)
    private String containerNumber;

    @Column(name = "gate_in_id")
    private Long gateInId;

    @Column(name = "payload_text", nullable = false, columnDefinition = "TEXT")
    private String payloadText;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "QUEUED";

    @Column(name = "ack_ref", length = 80)
    private String ackRef;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount = 0;

    @Column(name = "test_mode", nullable = false)
    private boolean testMode = true;

    @Column(name = "created_by", length = 120)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    public Long getEdiId() { return ediId; }
    public void setEdiId(Long ediId) { this.ediId = ediId; }
    public String getMessageRefNo() { return messageRefNo; }
    public void setMessageRefNo(String messageRefNo) { this.messageRefNo = messageRefNo; }
    public String getMessageType() { return messageType; }
    public void setMessageType(String messageType) { this.messageType = messageType; }
    public String getShippingLine() { return shippingLine; }
    public void setShippingLine(String shippingLine) { this.shippingLine = shippingLine; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getReceiverId() { return receiverId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    public Long getGateInId() { return gateInId; }
    public void setGateInId(Long gateInId) { this.gateInId = gateInId; }
    public String getPayloadText() { return payloadText; }
    public void setPayloadText(String payloadText) { this.payloadText = payloadText; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAckRef() { return ackRef; }
    public void setAckRef(String ackRef) { this.ackRef = ackRef; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }
    public boolean isTestMode() { return testMode; }
    public void setTestMode(boolean testMode) { this.testMode = testMode; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
}
