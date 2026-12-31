
package com.example.stylestore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderResponseDto {

    private Long id;          // used by Admin Dashboard
    private Long orderId;     // kept for backward-compat (checkout response)
    private String customerName;
    private String phoneNumber;
    private String deliveryAddress;
    private BigDecimal totalAmount;
    private String status;
    private LocalDateTime orderDate;
    private String guestAccessToken;

    public OrderResponseDto() {
    }

    /** Minimal constructor used by checkout response */
    public OrderResponseDto(
            Long orderId,
            String customerName,
            BigDecimal totalAmount,
            String status,
            LocalDateTime orderDate) {
        this.id = orderId;
        this.orderId = orderId;
        this.customerName = customerName;
        this.totalAmount = totalAmount;
        this.status = status;
        this.orderDate = orderDate;
    }

    /** Full constructor used by Admin list */
    public OrderResponseDto(
            Long orderId,
            String customerName,
            String phoneNumber,
            String deliveryAddress,
            BigDecimal totalAmount,
            String status,
            LocalDateTime orderDate) {
        this.id = orderId;
        this.orderId = orderId;
        this.customerName = customerName;
        this.phoneNumber = phoneNumber;
        this.deliveryAddress = deliveryAddress;
        this.totalAmount = totalAmount;
        this.status = status;
        this.orderDate = orderDate;
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public String getCustomerName() { return customerName; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getOrderDate() { return orderDate; }
    public String getGuestAccessToken() { return guestAccessToken; }
    public void setGuestAccessToken(String guestAccessToken) { this.guestAccessToken = guestAccessToken; }
}
