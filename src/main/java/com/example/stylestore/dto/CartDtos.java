package com.example.stylestore.dto;

import java.math.BigDecimal;
import java.util.List;

public class CartDtos {

    public record CartItemDto(
            Long id,
            Long productId,
            Long variantId,
            String productName,
            String imageUrl,
            String size,
            String colour,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal,
            int availableStock,
            boolean available,
            String issue
    ) {}

    public record CartResponseDto(
            List<CartItemDto> items,
            int itemCount,
            BigDecimal subtotal,
            boolean hasIssues
    ) {}

    public record AddToCartRequest(
            Long productId,
            String size,
            String colour,
            String color,
            Integer quantity
    ) {
        public String getEffectiveColour() {
            return colour != null ? colour : color;
        }
    }

    public record UpdateCartItemRequest(
            Integer quantity
    ) {}

    public record MergeCartRequest(
            List<AddToCartRequest> items
    ) {}

    public record MergeCartResponse(
            CartResponseDto cart,
            List<String> notices
    ) {}

    public record MergeWishlistRequest(
            List<Long> productIds
    ) {}
}
