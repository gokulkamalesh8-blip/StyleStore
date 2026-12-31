
package com.example.stylestore.controller;

import com.example.stylestore.dto.CheckoutRequestDto;
import com.example.stylestore.dto.OrderResponseDto;
import com.example.stylestore.dto.OrderTrackingDto.*;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.security.AppUserDetails;
import com.example.stylestore.service.InvoicePdfService;
import com.example.stylestore.service.OrderService;
import com.example.stylestore.service.OrderTrackingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderTrackingService trackingService;
    private final CustomerOrderRepository orderRepository;
    private final InvoicePdfService invoicePdfService;

    public OrderController(
            OrderService orderService,
            OrderTrackingService trackingService,
            CustomerOrderRepository orderRepository,
            InvoicePdfService invoicePdfService) {
        this.orderService = orderService;
        this.trackingService = trackingService;
        this.orderRepository = orderRepository;
        this.invoicePdfService = invoicePdfService;
    }

    /** Customer / Guest / Admin: Download GST Tax Invoice PDF */
    @GetMapping("/{id}/invoice")
    public ResponseEntity<byte[]> downloadGstInvoice(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUserDetails me,
            @RequestHeader(value = "X-Guest-Token", required = false) String guestToken) {
        CustomerOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
        boolean isAdmin = me != null && me.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ADMIN".equals(a.getAuthority()));
        if (!isAdmin) {
            if (order.getUser() != null) {
                if (me == null || !order.getUser().getId().equals(me.getId())) {
                    throw new org.springframework.security.access.AccessDeniedException("Not authorized to download this invoice.");
                }
            } else if (!com.example.stylestore.security.GuestOrderTokenService.matches(guestToken, order.getGuestAccessTokenHash())) {
                throw new org.springframework.security.access.AccessDeniedException("Valid guest ownership token is required to download this invoice.");
            }
        }
        byte[] pdf = invoicePdfService.generateGstInvoice(order);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=StyleStore-Invoice-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    /** Customer / Guest / Admin: Track order by order ID with ownership check (prevents IDOR) */
    @GetMapping("/{id}/track")
    public ResponseEntity<OrderTrackingResponse> trackOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUserDetails me,
            @RequestHeader(value = "X-Guest-Token", required = false) String guestToken) {
        return ResponseEntity.ok(trackingService.getTrackingByOrderIdForUser(id, me, guestToken));
    }

    /** Public Search: Track order by Order ID or Tracking Number query with ownership check */
    @GetMapping("/track")
    public ResponseEntity<OrderTrackingResponse> searchTracking(
            @RequestParam("query") String query,
            @AuthenticationPrincipal AppUserDetails me,
            @RequestHeader(value = "X-Guest-Token", required = false) String guestToken) {
        return ResponseEntity.ok(trackingService.searchTracking(query, me, guestToken));
    }

    /** Admin: update tracking information */
    @PatchMapping("/{id}/tracking")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<OrderTrackingResponse> updateTracking(
            @PathVariable Long id,
            @RequestBody UpdateTrackingRequest request) {
        return ResponseEntity.ok(trackingService.updateTrackingDetails(id, request));
    }

    /** Admin: list all orders, most recent first */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<List<OrderResponseDto>> getAllOrders() {
        return ResponseEntity.ok(orderService.getAllOrders());
    }

    /** Admin: advance an order status */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<OrderResponseDto> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String newStatus = body.get("status");
        return ResponseEntity.ok(orderService.updateOrderStatus(id, newStatus));
    }

    /** Customer: place a new order (guest or authenticated) */
    @PostMapping("/checkout")
    public ResponseEntity<OrderResponseDto> checkout(
            @Valid @RequestBody CheckoutRequestDto request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @org.springframework.security.core.annotation.AuthenticationPrincipal com.example.stylestore.security.AppUserDetails me) {

        Long userId = (me != null) ? me.getId() : null;
        OrderResponseDto response = orderService.placeOrder(request, userId, idempotencyKey);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
