package com.example.stylestore.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "return_requests")
public class ReturnRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItem orderItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "request_type", length = 20, nullable = false)
    private String requestType = "RETURN"; // RETURN or EXCHANGE

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "reason_category", length = 50)
    private String reasonCategory; // WRONG_SIZE, DAMAGED_PRODUCT, DEFECTIVE_FABRIC, NOT_AS_DESCRIBED, OTHER

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(name = "exchange_size", length = 20)
    private String exchangeSize; // Target exchange size (e.g. M -> L)

    @Column(name = "exchange_color", length = 50)
    private String exchangeColor; // Target exchange color

    @Column(name = "photo_url", length = 2000)
    private String photoUrl; // Attached product photo URL or base64 evidence

    @Column(nullable = false, length = 30)
    private String status = "REQUESTED"; // REQUESTED, APPROVED, REJECTED, RECEIVED, REFUNDED, EXCHANGED, CANCELLED

    @Column(name = "refund_status", length = 30)
    private String refundStatus = "PENDING"; // PENDING, PROCESSED, REJECTED, NOT_APPLICABLE

    @Column(name = "refund_amount", precision = 12, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "admin_note", length = 1000)
    private String adminNote;

    @Column(name = "requested_at", columnDefinition = "DATETIME", nullable = false, updatable = false)
    private LocalDateTime requestedAt;

    @Column(name = "updated_at", columnDefinition = "DATETIME")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.requestedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.requestType == null) {
            this.requestType = "RETURN";
        }
        if (this.refundStatus == null) {
            this.refundStatus = "EXCHANGE".equalsIgnoreCase(this.requestType) ? "NOT_APPLICABLE" : "PENDING";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public ReturnRequest() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CustomerOrder getOrder() { return order; }
    public void setOrder(CustomerOrder order) { this.order = order; }

    public OrderItem getOrderItem() { return orderItem; }
    public void setOrderItem(OrderItem orderItem) { this.orderItem = orderItem; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getRequestType() { return requestType; }
    public void setRequestType(String requestType) { this.requestType = requestType; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public String getReasonCategory() { return reasonCategory; }
    public void setReasonCategory(String reasonCategory) { this.reasonCategory = reasonCategory; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getExchangeSize() { return exchangeSize; }
    public void setExchangeSize(String exchangeSize) { this.exchangeSize = exchangeSize; }

    public String getExchangeColor() { return exchangeColor; }
    public void setExchangeColor(String exchangeColor) { this.exchangeColor = exchangeColor; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRefundStatus() { return refundStatus; }
    public void setRefundStatus(String refundStatus) { this.refundStatus = refundStatus; }

    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }

    public String getAdminNote() { return adminNote; }
    public void setAdminNote(String adminNote) { this.adminNote = adminNote; }

    public LocalDateTime getRequestedAt() { return requestedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
