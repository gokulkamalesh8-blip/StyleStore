package com.example.stylestore.controller;

import com.example.stylestore.dto.AddressDto;
import com.example.stylestore.dto.AuthDtos.ChangePasswordRequest;
import com.example.stylestore.dto.AuthDtos.UpdateProfileRequest;
import com.example.stylestore.dto.AuthDtos.UserSummary;
import com.example.stylestore.dto.DashboardDtos.*;
import com.example.stylestore.entity.User;
import com.example.stylestore.security.AppUserDetails;
import com.example.stylestore.service.CustomerDashboardService;
import com.example.stylestore.service.ReturnService;
import com.example.stylestore.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/me")
@CrossOrigin(origins = "*")
public class CustomerDashboardController {

    private final CustomerDashboardService dashboardService;
    private final ReturnService returnService;
    private final ReviewService reviewService;

    public CustomerDashboardController(
            CustomerDashboardService dashboardService,
            ReturnService returnService,
            ReviewService reviewService) {
        this.dashboardService = dashboardService;
        this.returnService = returnService;
        this.reviewService = reviewService;
    }

    // Profile & Security
    @GetMapping("/profile")
    public ResponseEntity<UserSummary> getProfile(@AuthenticationPrincipal AppUserDetails me) {
        User user = dashboardService.getProfile(me.getId());
        return ResponseEntity.ok(new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole()));
    }

    @PutMapping("/profile")
    public ResponseEntity<UserSummary> updateProfile(
            @AuthenticationPrincipal AppUserDetails me,
            @Valid @RequestBody UpdateProfileRequest req) {
        User user = dashboardService.updateProfile(me.getId(), req);
        return ResponseEntity.ok(new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole()));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
            @AuthenticationPrincipal AppUserDetails me,
            @Valid @RequestBody ChangePasswordRequest req) {
        dashboardService.changePassword(me.getId(), req);
        return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
    }

    // Addresses
    @GetMapping("/addresses")
    public ResponseEntity<List<AddressDto>> getAddresses(@AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.ok(dashboardService.getAddresses(me.getId()));
    }

    @PostMapping("/addresses")
    public ResponseEntity<AddressDto> addAddress(
            @AuthenticationPrincipal AppUserDetails me,
            @Valid @RequestBody AddressDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(dashboardService.addAddress(me.getId(), dto));
    }

    @PutMapping("/addresses/{id}")
    public ResponseEntity<AddressDto> updateAddress(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long id,
            @Valid @RequestBody AddressDto dto) {
        return ResponseEntity.ok(dashboardService.updateAddress(me.getId(), id, dto));
    }

    @DeleteMapping("/addresses/{id}")
    public ResponseEntity<Void> deleteAddress(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long id) {
        dashboardService.deleteAddress(me.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/addresses/{id}/default")
    public ResponseEntity<Void> setDefaultAddress(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long id) {
        dashboardService.setDefaultAddress(me.getId(), id);
        return ResponseEntity.ok().build();
    }

    // Orders
    @GetMapping("/orders")
    public ResponseEntity<List<CustomerOrderSummaryDto>> getMyOrders(@AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.ok(dashboardService.getCustomerOrders(me.getId()));
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<CustomerOrderSummaryDto> getMyOrder(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long id) {
        return ResponseEntity.ok(dashboardService.getCustomerOrder(me.getId(), id));
    }

    // Returns
    @GetMapping("/returns")
    public ResponseEntity<List<ReturnRequestDto>> getMyReturns(@AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.ok(returnService.getMyReturns(me.getId()));
    }

    @PostMapping("/returns")
    public ResponseEntity<ReturnRequestDto> createReturn(
            @AuthenticationPrincipal AppUserDetails me,
            @Valid @RequestBody CreateReturnRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(returnService.createReturn(me.getId(), req));
    }

    @PostMapping("/returns/{id}/cancel")
    public ResponseEntity<ReturnRequestDto> cancelReturn(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long id) {
        return ResponseEntity.ok(returnService.cancelReturn(me.getId(), id));
    }

    // Reviews
    @GetMapping("/reviews")
    public ResponseEntity<List<ReviewDto>> getMyReviews(@AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.ok(reviewService.getMyReviews(me.getId()));
    }

    @GetMapping("/reviews/pending")
    public ResponseEntity<List<ProductPendingReviewDto>> getPendingReviews(@AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.ok(reviewService.getPendingReviews(me.getId()));
    }

    @PostMapping("/reviews")
    public ResponseEntity<ReviewDto> createReview(
            @AuthenticationPrincipal AppUserDetails me,
            @Valid @RequestBody CreateReviewRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.createReview(me.getId(), req));
    }

    @PutMapping("/reviews/{id}")
    public ResponseEntity<ReviewDto> updateReview(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long id,
            @Valid @RequestBody CreateReviewRequest req) {
        return ResponseEntity.ok(reviewService.updateReview(me.getId(), id, req));
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> deleteReview(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long id) {
        reviewService.deleteReview(me.getId(), id);
        return ResponseEntity.noContent().build();
    }

    /** DPDP Act Right to Erasure: delete/anonymize personal account data and clear JWT cookie */
    @DeleteMapping("/account")
    public ResponseEntity<Map<String, String>> deleteMyAccount(@AuthenticationPrincipal AppUserDetails me) {
        dashboardService.deleteAccountAndErasePii(me.getId());
        org.springframework.http.ResponseCookie cleared = org.springframework.http.ResponseCookie.from("stylestore_jwt", "")
                .httpOnly(true)
                .path("/")
                .maxAge(0)
                .build();
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.SET_COOKIE, cleared.toString())
                .body(Map.of("message", "Your account and personal data have been erased in accordance with the DPDP Act."));
    }
}
