package com.example.stylestore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class SellerDtos {

    public record RegisterSellerRequest(
            String storeName,
            String storeDescription,
            String businessEmail,
            String businessPhone,
            String businessAddress,
            String taxIdGst,
            String bankAccountInfo
    ) {}

    public record SellerProfileDto(
            Long id,
            Long userId,
            String storeName,
            String storeDescription,
            String businessEmail,
            String businessPhone,
            String businessAddress,
            String taxIdGst,
            BigDecimal commissionRate,
            String verificationStatus,
            BigDecimal totalRevenue,
            BigDecimal netEarnings,
            LocalDateTime createdAt
    ) {}

    public record SellerProductDto(
            Long id,
            String name,
            String brand,
            String description,
            BigDecimal price,
            String imageUrl,
            Long categoryId,
            String categoryName,
            Integer totalStock,
            List<String> availableSizes,
            List<String> availableColors,
            boolean active
    ) {}

    public record UpsertSellerProductRequest(
            String name,
            String brand,
            String description,
            BigDecimal price,
            String imageUrl,
            Long categoryId,
            Integer stock,
            List<String> sizes,
            List<String> colors
    ) {}

    public record UpdatePriceStockRequest(
            BigDecimal price,
            Integer stock
    ) {}

    public record SellerOrderItemDto(
            Long orderId,
            Long orderItemId,
            String productName,
            String productImage,
            String size,
            String color,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal itemTotal,
            BigDecimal marketplaceCommission,
            BigDecimal sellerEarnings,
            String orderStatus,
            String customerName,
            LocalDateTime orderDate
    ) {}

    public record SellerReturnDto(
            Long returnId,
            Long orderId,
            String productName,
            String productImage,
            String size,
            String color,
            Integer quantity,
            String requestType,
            String reason,
            String status,
            String photoUrl,
            LocalDateTime requestedAt
    ) {}

    public record SellerAnalyticsDto(
            BigDecimal grossSales,
            BigDecimal marketplaceCommission,
            BigDecimal netEarnings,
            long totalProducts,
            long totalOrders,
            long pendingOrders,
            long totalReturns,
            List<SellerOrderItemDto> recentOrders,
            List<SellerProductDto> products
    ) {}
}
