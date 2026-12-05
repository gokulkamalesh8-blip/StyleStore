package com.example.stylestore.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_alert_subscriptions")
public class StockAlertSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(length = 40)
    private String size;

    @Column(length = 60)
    private String color;

    @Column(nullable = false)
    private boolean notified = false;

    @Column(name = "created_at", columnDefinition = "DATETIME", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public StockAlertSubscription() {}

    public StockAlertSubscription(Long productId, String email, String size, String color) {
        this.productId = productId;
        this.email = email;
        this.size = size;
        this.color = color;
    }

    public Long getId() { return id; }
    public Long getProductId() { return productId; }
    public String getEmail() { return email; }
    public String getSize() { return size; }
    public String getColor() { return color; }
    public boolean isNotified() { return notified; }
    public void setNotified(boolean notified) { this.notified = notified; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
