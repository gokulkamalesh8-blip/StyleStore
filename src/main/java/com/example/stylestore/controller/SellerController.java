package com.example.stylestore.controller;

import com.example.stylestore.dto.SellerDtos.*;
import com.example.stylestore.security.AppUserDetails;
import com.example.stylestore.service.SellerService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/seller")
@PreAuthorize("isAuthenticated()")
public class SellerController {

    private final SellerService sellerService;

    public SellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    private Long requireUserId(AppUserDetails user) {
        if (user == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authentication required");
        }
        return user.getId();
    }

    @PostMapping("/register")
    public ResponseEntity<SellerProfileDto> register(
            @AuthenticationPrincipal AppUserDetails user,
            @RequestBody RegisterSellerRequest req) {
        return ResponseEntity.ok(sellerService.registerSeller(requireUserId(user), req));
    }

    @GetMapping("/profile")
    public ResponseEntity<SellerProfileDto> getProfile(
            @AuthenticationPrincipal AppUserDetails user) {
        return ResponseEntity.ok(sellerService.getSellerProfile(requireUserId(user)));
    }

    @GetMapping("/analytics")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ResponseEntity<SellerAnalyticsDto> getAnalytics(
            @AuthenticationPrincipal AppUserDetails user) {
        return ResponseEntity.ok(sellerService.getSellerAnalytics(requireUserId(user)));
    }

    @GetMapping("/products")
    public ResponseEntity<List<SellerProductDto>> getProducts(
            @AuthenticationPrincipal AppUserDetails user) {
        return ResponseEntity.ok(sellerService.getSellerProducts(requireUserId(user)));
    }

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ResponseEntity<SellerProductDto> addProduct(
            @AuthenticationPrincipal AppUserDetails user,
            @RequestBody UpsertSellerProductRequest req) {
        return ResponseEntity.ok(sellerService.addProduct(requireUserId(user), req));
    }

    @PatchMapping("/products/{productId}")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ResponseEntity<SellerProductDto> updatePriceStock(
            @AuthenticationPrincipal AppUserDetails user,
            @PathVariable Long productId,
            @RequestBody UpdatePriceStockRequest req) {
        return ResponseEntity.ok(sellerService.updatePriceStock(requireUserId(user), productId, req));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ResponseEntity<List<SellerOrderItemDto>> getOrders(
            @AuthenticationPrincipal AppUserDetails user) {
        return ResponseEntity.ok(sellerService.getSellerOrders(requireUserId(user)));
    }

    @GetMapping("/returns")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ResponseEntity<List<SellerReturnDto>> getReturns(
            @AuthenticationPrincipal AppUserDetails user) {
        return ResponseEntity.ok(sellerService.getSellerReturns(requireUserId(user)));
    }
}
