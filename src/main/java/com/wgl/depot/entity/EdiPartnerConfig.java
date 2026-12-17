package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "edi_partner_configs")
public class EdiPartnerConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "config_id")
    private Long configId;

    @Column(name = "shipping_line", nullable = false, length = 120)
    private String shippingLine;

    @Column(name = "message_type", nullable = false, length = 20)
    private String messageType;

    @Column(name = "sender_id", nullable = false, length = 60)
    private String senderId;

    @Column(name = "receiver_id", nullable = false, length = 60)
    private String receiverId;

    @Column(name = "endpoint_url", length = 255)
    private String endpointUrl;

    @Column(name = "test_mode", nullable = false)
    private boolean testMode = true;

    @Column(name = "transmission_enabled", nullable = false)
    private boolean transmissionEnabled = false;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getConfigId() { return configId; }
    public void setConfigId(Long configId) { this.configId = configId; }
    public String getShippingLine() { return shippingLine; }
    public void setShippingLine(String shippingLine) { this.shippingLine = shippingLine; }
    public String getMessageType() { return messageType; }
    public void setMessageType(String messageType) { this.messageType = messageType; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getReceiverId() { return receiverId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }
    public String getEndpointUrl() { return endpointUrl; }
    public void setEndpointUrl(String endpointUrl) { this.endpointUrl = endpointUrl; }
    public boolean isTestMode() { return testMode; }
    public void setTestMode(boolean testMode) { this.testMode = testMode; }
    public boolean isTransmissionEnabled() { return transmissionEnabled; }
    public void setTransmissionEnabled(boolean transmissionEnabled) { this.transmissionEnabled = transmissionEnabled; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
