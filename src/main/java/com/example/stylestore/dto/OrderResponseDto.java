
package com.example.stylestore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderResponseDto {

    private Long orderId;
    private String customerName;
    private BigDecimal totalAmount;
    private String status;
    private LocalDateTime orderDate;

    public OrderResponseDto() {
    }

    public OrderResponseDto(
            Long orderId,
            String customerName,
            BigDecimal totalAmount,
            String status,
            LocalDateTime orderDate) {
        this.orderId = orderId;
        this.customerName = customerName;
        this.totalAmount = totalAmount;
        this.status = status;
        this.orderDate = orderDate;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getOrderDate() {
        return orderDate;
    }
}

