package com.example.stylestore.service;

import com.example.stylestore.entity.Coupon;
import com.example.stylestore.repository.CouponRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CouponService {

    private final CouponRepository couponRepository;

    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    public record CouponValidationResult(
            String code,
            String discountType,
            BigDecimal discountValue,
            BigDecimal discountAmount,
            BigDecimal finalAmount,
            String message
    ) {}

    @Transactional(readOnly = true)
    public CouponValidationResult validate(String rawCode, BigDecimal subtotal) {
        if (rawCode == null || rawCode.trim().isEmpty()) {
            throw new IllegalArgumentException("Coupon code is required");
        }
        String code = rawCode.trim().toUpperCase();
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new IllegalArgumentException("Invalid coupon code: " + code));

        if (!coupon.isActive()) {
            throw new IllegalArgumentException("Coupon " + code + " is no longer active");
        }
        if (coupon.getExpiresAt() != null && coupon.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Coupon " + code + " has expired");
        }
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new IllegalArgumentException("Coupon " + code + " has reached its usage limit");
        }
        BigDecimal safeSubtotal = subtotal != null ? subtotal : BigDecimal.ZERO;
        if (coupon.getMinOrderAmount() != null && safeSubtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new IllegalArgumentException(
                    "Minimum order of ₹" + coupon.getMinOrderAmount().setScale(0, RoundingMode.HALF_UP)
                            + " required for " + code);
        }

        BigDecimal discount;
        if ("FIXED".equalsIgnoreCase(coupon.getDiscountType())) {
            discount = coupon.getDiscountValue();
        } else {
            discount = safeSubtotal
                    .multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (coupon.getMaxDiscountAmount() != null
                    && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discount = coupon.getMaxDiscountAmount();
            }
        }
        if (discount.compareTo(safeSubtotal) > 0) {
            discount = safeSubtotal;
        }
        BigDecimal finalAmount = safeSubtotal.subtract(discount).max(BigDecimal.ZERO);

        return new CouponValidationResult(
                coupon.getCode(),
                coupon.getDiscountType(),
                coupon.getDiscountValue(),
                discount,
                finalAmount,
                "Coupon " + coupon.getCode() + " applied (-₹" + discount.setScale(0, RoundingMode.HALF_UP) + ")"
        );
    }

    @Transactional
    public BigDecimal redeem(String rawCode, BigDecimal subtotal) {
        CouponValidationResult res = validate(rawCode, subtotal);
        Coupon coupon = couponRepository.findByCodeIgnoreCase(res.code()).orElseThrow();
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        couponRepository.save(coupon);
        return res.discountAmount();
    }

    @Transactional(readOnly = true)
    public List<Coupon> listAll() {
        return couponRepository.findAll();
    }
}
