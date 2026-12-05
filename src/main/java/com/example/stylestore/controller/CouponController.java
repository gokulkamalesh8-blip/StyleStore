package com.example.stylestore.controller;

import com.example.stylestore.entity.Coupon;
import com.example.stylestore.service.CouponService;
import com.example.stylestore.service.CouponService.CouponValidationResult;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @PostMapping("/validate")
    public ResponseEntity<CouponValidationResult> validateCoupon(@RequestBody Map<String, Object> body) {
        String code = body.get("code") != null ? String.valueOf(body.get("code")) : "";
        BigDecimal subtotal = body.get("subtotal") != null
                ? new BigDecimal(String.valueOf(body.get("subtotal")))
                : BigDecimal.ZERO;
        return ResponseEntity.ok(couponService.validate(code, subtotal));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<List<Coupon>> listCoupons() {
        return ResponseEntity.ok(couponService.listAll());
    }
}
