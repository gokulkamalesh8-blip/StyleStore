package com.example.stylestore.dto;

import java.math.BigDecimal;
import java.util.List;

public class AdminAnalyticsDto {

    public record ExecutiveOverview(
            BigDecimal totalRevenue,
            long totalOrders,
            long totalCustomers,
            long totalSellers,
            long totalProducts,
            long cancelledOrders,
            long returnRequests
    ) {}

    public record BestSellerProduct(
            Long id,
            String name,
            String categoryName,
            BigDecimal price,
            String imageUrl,
            long unitsSold,
            BigDecimal totalSales
    ) {}

    public record MonthlySalesPoint(
            String month,
            BigDecimal revenue,
            long orders
    ) {}

    public record LowStockProduct(
            Long id,
            String name,
            String categoryName,
            int currentStock,
            String thresholdStatus // CRITICAL (<10) or LOW (<25)
    ) {}

    public record SellerPerformance(
            Long sellerId,
            String storeName,
            long productsCount,
            long unitsSold,
            BigDecimal grossRevenue,
            BigDecimal marketplaceCommission,
            BigDecimal netPayout,
            String status
    ) {}

    public record AdminDashboardAnalyticsResponse(
            ExecutiveOverview overview,
            List<MonthlySalesPoint> monthlySales,
            List<BestSellerProduct> bestSellers,
            List<LowStockProduct> lowStockAlerts,
            List<SellerPerformance> sellerPerformances
    ) {}
}
