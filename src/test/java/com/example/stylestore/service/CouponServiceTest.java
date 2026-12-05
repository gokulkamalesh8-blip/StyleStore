package com.example.stylestore.service;

import com.example.stylestore.entity.Coupon;
import com.example.stylestore.repository.CouponRepository;
import com.example.stylestore.service.CouponService.CouponValidationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CouponService unit tests")
class CouponServiceTest {

    @Mock CouponRepository couponRepository;
    @InjectMocks CouponService couponService;

    @Test
    @DisplayName("validate — percentage coupon respects maxDiscountAmount cap")
    void validate_percentWithCap() {
        Coupon c = new Coupon("ATELIER10", "PERCENT", new BigDecimal("10"), new BigDecimal("1999"), new BigDecimal("500"), 100, LocalDateTime.now().plusDays(10));
        when(couponRepository.findByCodeIgnoreCase("ATELIER10")).thenReturn(Optional.of(c));

        CouponValidationResult res = couponService.validate("atelier10", new BigDecimal("10000"));

        assertThat(res.discountAmount()).isEqualByComparingTo("500");
        assertThat(res.finalAmount()).isEqualByComparingTo("9500");
    }

    @Test
    @DisplayName("validate — expired coupon throws IllegalArgumentException")
    void validate_expired_throws() {
        Coupon c = new Coupon("OLD", "FIXED", new BigDecimal("200"), BigDecimal.ZERO, null, 10, LocalDateTime.now().minusDays(1));
        when(couponRepository.findByCodeIgnoreCase("OLD")).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> couponService.validate("OLD", new BigDecimal("1000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("expired");
    }

    @Test
    @DisplayName("validate — below minimum order throws IllegalArgumentException")
    void validate_belowMinOrder_throws() {
        Coupon c = new Coupon("WELCOME500", "FIXED", new BigDecimal("500"), new BigDecimal("2499"), null, 10, LocalDateTime.now().plusDays(5));
        when(couponRepository.findByCodeIgnoreCase("WELCOME500")).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> couponService.validate("WELCOME500", new BigDecimal("1500")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Minimum order");
    }

    @Test
    @DisplayName("redeem — increments usedCount and saves coupon")
    void redeem_incrementsUsage() {
        Coupon c = new Coupon("WELCOME500", "FIXED", new BigDecimal("500"), new BigDecimal("1000"), null, 5, LocalDateTime.now().plusDays(5));
        when(couponRepository.findByCodeIgnoreCase("WELCOME500")).thenReturn(Optional.of(c));

        BigDecimal discount = couponService.redeem("WELCOME500", new BigDecimal("3000"));

        assertThat(discount).isEqualByComparingTo("500");
        assertThat(c.getUsedCount()).isEqualTo(1);
        verify(couponRepository).save(c);
    }
}
