package com.example.stylestore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class DashboardDtos {

    public record CustomerOrderItemDto(
            Long id,
            Long productId,
            String productName,
            String imageUrl,
            String size,
            String color,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal,
            boolean hasReturnRequest,
            boolean hasReview
    ) {}

    public record CustomerOrderSummaryDto(
            Long id,
            String orderNumber,
            String status,
            String paymentStatus,
            String paymentMethod,
            BigDecimal totalAmount,
            LocalDateTime orderDate,
            LocalDateTime deliveredAt,
            int itemCount,
            String primaryProductName,
            String primaryProductImage,
            List<CustomerOrderItemDto> items,
            String customerName,
            String phoneNumber,
            String deliveryAddress,
            boolean isReturnEligible,
            String trackingNumber,
            String courierPartner,
            String currentLocation,
            String estimatedDelivery
    ) {}

    public record ReturnRequestDto(
            Long id,
            Long orderId,
            Long orderItemId,
            String productName,
            String productImage,
            String size,
            String color,
            String requestType,
            Integer quantity,
            String reasonCategory,
            String reason,
            String exchangeSize,
            String exchangeColor,
            String photoUrl,
            String status,
            String refundStatus,
            BigDecimal refundAmount,
            String adminNote,
            LocalDateTime requestedAt
    ) {}

    public record CreateReturnRequest(
            Long orderId,
            Long orderItemId,
            String requestType,
            Integer quantity,
            String reasonCategory,
            String reason,
            String exchangeSize,
            String exchangeColor,
            String photoUrl
    ) {}

    public record ReviewDto(
            Long id,
            Long productId,
            String productName,
            String productImage,
            String authorName,
            Integer rating,
            String title,
            String comment,
            String photoUrl,
            boolean verifiedPurchase,
            int reportedCount,
            LocalDateTime createdAt
    ) {}

    public record CreateReviewRequest(
            Long productId,
            Integer rating,
            String title,
            String comment,
            String photoUrl
    ) {}

    public record ProductPendingReviewDto(
            Long productId,
            String productName,
            String productImage,
            Long orderId,
            LocalDateTime orderDate
    ) {}

    public record ProductReviewsResponse(
            Double averageRating,
            Long totalReviews,
            List<ReviewDto> reviews
    ) {}
}
