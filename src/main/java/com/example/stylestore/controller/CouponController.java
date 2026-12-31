package com.example.stylestore.controller;

import com.example.stylestore.entity.Coupon;
import com.example.stylestore.service.CouponService;
import com.example.stylestore.service.CouponService.CouponValidationResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    public record ValidateCouponRequest(
            @NotBlank(message = "Coupon code is required") String code,
            @NotNull(message = "Subtotal is required")
            @DecimalMin(value = "0.0", inclusive = true, message = "Subtotal must be non-negative")
            BigDecimal subtotal
    ) {}

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @PostMapping("/validate")
    public ResponseEntity<CouponValidationResult> validateCoupon(@Valid @RequestBody ValidateCouponRequest body) {
        return ResponseEntity.ok(couponService.validate(body.code().trim(), body.subtotal()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<List<Coupon>> listCoupons() {
        return ResponseEntity.ok(couponService.listAll());
    }
}
