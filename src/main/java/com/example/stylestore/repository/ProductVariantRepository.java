package com.example.stylestore.repository;

import com.example.stylestore.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    List<ProductVariant> findByProductId(Long productId);
    Optional<ProductVariant> findByProductIdAndSizeIgnoreCaseAndColorIgnoreCase(Long productId, String size, String color);

    /**
     * Atomic conditional stock decrement with optimistic version bump.
     * Returns 1 if stock was sufficient and decremented, 0 if insufficient or missing.
     */
    @Modifying
    @Query("UPDATE ProductVariant v SET v.stockQuantity = v.stockQuantity - :qty, v.version = v.version + 1 " +
           "WHERE v.product.id = :productId AND UPPER(v.size) = UPPER(:size) AND UPPER(v.color) = UPPER(:color) " +
           "AND v.stockQuantity >= :qty")
    int decrementStockIfAvailable(
            @Param("productId") Long productId,
            @Param("size") String size,
            @Param("color") String color,
            @Param("qty") int qty
    );
}
