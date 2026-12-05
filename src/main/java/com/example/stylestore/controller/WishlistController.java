package com.example.stylestore.controller;

import com.example.stylestore.dto.CartDtos.MergeWishlistRequest;
import com.example.stylestore.dto.ProductResponseDto;
import com.example.stylestore.security.AppUserDetails;
import com.example.stylestore.service.WishlistService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me/wishlist")
@CrossOrigin(origins = "*")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public ResponseEntity<List<ProductResponseDto>> getWishlist(@AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.ok(wishlistService.getWishlist(me.getId()));
    }

    @GetMapping("/ids")
    public ResponseEntity<List<Long>> getWishlistIds(@AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.ok(wishlistService.getWishlistIds(me.getId()));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<Void> addToWishlist(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long productId) {
        wishlistService.addToWishlist(me.getId(), productId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> removeFromWishlist(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long productId) {
        wishlistService.removeFromWishlist(me.getId(), productId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/merge")
    public ResponseEntity<List<Long>> mergeWishlist(
            @AuthenticationPrincipal AppUserDetails me,
            @RequestBody MergeWishlistRequest req) {
        return ResponseEntity.ok(wishlistService.mergeWishlist(me.getId(), req.productIds()));
    }
}
