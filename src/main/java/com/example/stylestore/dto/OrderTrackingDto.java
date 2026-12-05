package com.example.stylestore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderTrackingDto {

    public record MilestoneDto(
            int step,
            String key,
            String title,
            String description,
            String state, // COMPLETED, IN_PROGRESS, PENDING
            String timestamp,
            String details
    ) {}

    public record TrackingItemDto(
            Long productId,
            String productName,
            String imageUrl,
            String size,
            String color,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}

    public record OrderTrackingResponse(
            Long orderId,
            String trackingNumber,
            String courierPartner,
            String currentStatus,
            String currentLocation,
            String estimatedDelivery,
            LocalDateTime orderDate,
            LocalDateTime deliveredAt,
            String recipientName,
            String recipientPhone,
            String deliveryAddress,
            BigDecimal totalAmount,
            String paymentStatus,
            String paymentMethod,
            List<TrackingItemDto> items,
            List<MilestoneDto> milestones
    ) {}

    public record UpdateTrackingRequest(
            String status,
            String courierPartner,
            String trackingNumber,
            String currentLocation,
            String estimatedDelivery
    ) {}
}
