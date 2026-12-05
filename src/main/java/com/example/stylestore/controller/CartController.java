package com.example.stylestore.controller;

import com.example.stylestore.dto.CartDtos.*;
import com.example.stylestore.security.AppUserDetails;
import com.example.stylestore.service.CartService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me/cart")
@CrossOrigin(origins = "*")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<CartResponseDto> getCart(@AuthenticationPrincipal AppUserDetails me) {
        return ResponseEntity.ok(cartService.getCart(me.getId()));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponseDto> addToCart(
            @AuthenticationPrincipal AppUserDetails me,
            @RequestBody AddToCartRequest req) {
        return ResponseEntity.ok(cartService.addToCart(me.getId(), req));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<CartResponseDto> updateQuantity(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long itemId,
            @RequestBody UpdateCartItemRequest req) {
        return ResponseEntity.ok(cartService.updateQuantity(me.getId(), itemId, req.quantity()));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartResponseDto> removeItem(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long itemId) {
        return ResponseEntity.ok(cartService.removeItem(me.getId(), itemId));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(@AuthenticationPrincipal AppUserDetails me) {
        cartService.clear(me.getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/merge")
    public ResponseEntity<MergeCartResponse> mergeCart(
            @AuthenticationPrincipal AppUserDetails me,
            @RequestBody MergeCartRequest req) {
        return ResponseEntity.ok(cartService.mergeCart(me.getId(), req.items()));
    }
}
