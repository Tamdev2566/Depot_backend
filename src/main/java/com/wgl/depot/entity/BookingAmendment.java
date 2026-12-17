package com.wgl.depot.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "booking_amendments")
public class BookingAmendment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "amendment_id")
    private Long amendmentId;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(name = "booking_number", nullable = false, length = 60)
    private String bookingNumber;

    @Column(name = "previous_snapshot", nullable = false, columnDefinition = "TEXT")
    private String previousSnapshot;

    @Column(name = "new_snapshot", nullable = false, columnDefinition = "TEXT")
    private String newSnapshot;

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "amended_by", length = 120)
    private String amendedBy;

    @Column(name = "amended_at", nullable = false)
    private LocalDateTime amendedAt = LocalDateTime.now();

    public Long getAmendmentId() { return amendmentId; }
    public void setAmendmentId(Long amendmentId) { this.amendmentId = amendmentId; }
    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public String getBookingNumber() { return bookingNumber; }
    public void setBookingNumber(String bookingNumber) { this.bookingNumber = bookingNumber; }
    public String getPreviousSnapshot() { return previousSnapshot; }
    public void setPreviousSnapshot(String previousSnapshot) { this.previousSnapshot = previousSnapshot; }
    public String getNewSnapshot() { return newSnapshot; }
    public void setNewSnapshot(String newSnapshot) { this.newSnapshot = newSnapshot; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getAmendedBy() { return amendedBy; }
    public void setAmendedBy(String amendedBy) { this.amendedBy = amendedBy; }
    public LocalDateTime getAmendedAt() { return amendedAt; }
    public void setAmendedAt(LocalDateTime amendedAt) { this.amendedAt = amendedAt; }
}
