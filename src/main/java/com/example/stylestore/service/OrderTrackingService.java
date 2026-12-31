package com.example.stylestore.service;

import com.example.stylestore.dto.OrderTrackingDto.*;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.CustomerOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderTrackingService {

    private final CustomerOrderRepository orderRepository;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("MMM dd, yyyy · hh:mm a");

    public OrderTrackingService(CustomerOrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public OrderTrackingResponse getTrackingByOrderId(Long orderId) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID: " + orderId));
        return buildTrackingResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderTrackingResponse getTrackingByOrderIdForUser(Long orderId, com.example.stylestore.security.AppUserDetails me) {
        return getTrackingByOrderIdForUser(orderId, me, null);
    }

    @Transactional(readOnly = true)
    public OrderTrackingResponse getTrackingByOrderIdForUser(Long orderId, com.example.stylestore.security.AppUserDetails me, String guestToken) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID: " + orderId));
        enforceOrderAccess(order, me, guestToken);
        return buildTrackingResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderTrackingResponse searchTracking(String query, com.example.stylestore.security.AppUserDetails me, String guestToken) {
        if (query == null || query.trim().isBlank()) {
            throw new IllegalArgumentException("Tracking query or Order ID is required");
        }
        String clean = query.trim().replace("#", "").toUpperCase();

        CustomerOrder order = null;
        if (clean.matches("^\\d+$")) {
            order = orderRepository.findById(Long.parseLong(clean)).orElse(null);
        }
        if (order == null) {
            order = orderRepository.findByTrackingNumber(clean)
                    .orElseThrow(() -> new ResourceNotFoundException("No shipment found matching tracking/order: " + query));
        }

        enforceOrderAccess(order, me, guestToken);
        return buildTrackingResponse(order);
    }

    private void enforceOrderAccess(CustomerOrder order, com.example.stylestore.security.AppUserDetails me, String guestToken) {
        boolean isAdmin = me != null && me.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ADMIN".equals(a.getAuthority()));
        if (isAdmin) {
            return;
        }
        if (order.getUser() != null) {
            if (me == null || !order.getUser().getId().equals(me.getId())) {
                throw new org.springframework.security.access.AccessDeniedException("You do not have permission to view this order's tracking.");
            }
            return;
        }
        if (!com.example.stylestore.security.GuestOrderTokenService.matches(guestToken, order.getGuestAccessTokenHash())) {
            throw new org.springframework.security.access.AccessDeniedException("Valid guest ownership token is required to view this order's tracking.");
        }
    }

    @Transactional
    public OrderTrackingResponse updateTrackingDetails(Long orderId, UpdateTrackingRequest req) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID: " + orderId));

        if (req.status() != null && !req.status().isBlank()) {
            String s = req.status().toUpperCase();
            order.setStatus(s);
            if ("DELIVERED".equalsIgnoreCase(s)) {
                order.setDeliveredAt(LocalDateTime.now());
                order.setCurrentLocation("Delivered to Recipient Doorstep");
            }
        }
        if (req.courierPartner() != null && !req.courierPartner().isBlank()) {
            order.setCourierPartner(req.courierPartner().trim());
        }
        if (req.trackingNumber() != null && !req.trackingNumber().isBlank()) {
            order.setTrackingNumber(req.trackingNumber().trim());
        }
        if (req.currentLocation() != null && !req.currentLocation().isBlank()) {
            order.setCurrentLocation(req.currentLocation().trim());
        }
        if (req.estimatedDelivery() != null && !req.estimatedDelivery().isBlank()) {
            order.setEstimatedDelivery(req.estimatedDelivery().trim());
        }

        return buildTrackingResponse(orderRepository.save(order));
    }

    public OrderTrackingResponse buildTrackingResponse(CustomerOrder order) {
        String status = order.getStatus() != null ? order.getStatus().toUpperCase() : "PLACED";
        LocalDateTime orderDate = order.getOrderDate() != null ? order.getOrderDate() : LocalDateTime.now();

        // 6 Milestones definition
        // 1. Order Placed - Customer successfully places an order.
        // 2. Confirmed - Store confirms the order.
        // 3. Packed - Product is packed.
        // 4. Shipped - Product is handed to the delivery partner.
        // 5. Out for Delivery - Delivery partner is bringing the product.
        // 6. Delivered - Customer receives the product.

        int currentStage;
        switch (status) {
            case "CONFIRMED" -> currentStage = 2;
            case "PACKED" -> currentStage = 3;
            case "SHIPPED" -> currentStage = 4;
            case "OUT_FOR_DELIVERY" -> currentStage = 5;
            case "DELIVERED" -> currentStage = 6;
            case "CANCELLED" -> currentStage = -1;
            default -> currentStage = 1; // PLACED
        }

        List<MilestoneDto> milestones = new ArrayList<>();

        // Stage 1: Order Placed
        milestones.add(new MilestoneDto(
                1,
                "PLACED",
                "Order Placed",
                "Customer successfully places an order.",
                currentStage >= 1 ? "COMPLETED" : "PENDING",
                orderDate.format(FORMATTER),
                "Order verified & catalog inventory allocated"
        ));

        // Stage 2: Confirmed
        milestones.add(new MilestoneDto(
                2,
                "CONFIRMED",
                "Confirmed",
                "Store confirms the order.",
                currentStage > 2 ? "COMPLETED" : (currentStage == 2 ? "IN_PROGRESS" : "PENDING"),
                currentStage >= 2 ? orderDate.plusHours(2).format(FORMATTER) : "Pending store confirmation",
                "Payment cleared · Order received by central atelier dispatch"
        ));

        // Stage 3: Packed
        milestones.add(new MilestoneDto(
                3,
                "PACKED",
                "Packed",
                "Product is packed.",
                currentStage > 3 ? "COMPLETED" : (currentStage == 3 ? "IN_PROGRESS" : "PENDING"),
                currentStage >= 3 ? orderDate.plusHours(6).format(FORMATTER) : "Awaiting bespoke archival packaging",
                "Inspected by atelier quality masters · Packed in signature gift box"
        ));

        // Stage 4: Shipped
        milestones.add(new MilestoneDto(
                4,
                "SHIPPED",
                "Shipped",
                "Product is handed to the delivery partner.",
                currentStage > 4 ? "COMPLETED" : (currentStage == 4 ? "IN_PROGRESS" : "PENDING"),
                currentStage >= 4 ? orderDate.plusHours(18).format(FORMATTER) : "Waiting for courier transfer",
                order.getCourierPartner() != null ? "Air transit via " + order.getCourierPartner() : "Handed over to luxury courier"
        ));

        // Stage 5: Out for Delivery
        milestones.add(new MilestoneDto(
                5,
                "OUT_FOR_DELIVERY",
                "Out for Delivery",
                "Delivery partner is bringing the product.",
                currentStage > 5 ? "COMPLETED" : (currentStage == 5 ? "IN_PROGRESS" : "PENDING"),
                currentStage >= 5 ? orderDate.plusHours(36).format(FORMATTER) : "Expected soon at local hub",
                "Assigned to local express delivery agent"
        ));

        // Stage 6: Delivered
        milestones.add(new MilestoneDto(
                6,
                "DELIVERED",
                "Delivered",
                "Customer receives the product.",
                currentStage == 6 ? "COMPLETED" : "PENDING",
                order.getDeliveredAt() != null ? order.getDeliveredAt().format(FORMATTER) : (currentStage == 6 ? orderDate.plusHours(40).format(FORMATTER) : "Pending delivery"),
                currentStage == 6 ? "Handed over directly to recipient" : "Estimated " + (order.getEstimatedDelivery() != null ? order.getEstimatedDelivery() : "within 3-4 days")
        ));

        List<TrackingItemDto> items = order.getItems().stream().map(i -> {
            String img = i.getProduct() != null ? i.getProduct().getImageUrl() : null;
            Long pId = i.getProduct() != null ? i.getProduct().getId() : null;
            BigDecimal lineTotal = i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
            return new TrackingItemDto(
                    pId,
                    i.getProductName(),
                    img,
                    i.getSize() != null ? i.getSize() : "M",
                    i.getColor() != null ? i.getColor() : "Default",
                    i.getQuantity(),
                    i.getUnitPrice(),
                    lineTotal
            );
        }).collect(Collectors.toList());

        String trackingNum = order.getTrackingNumber() != null ? order.getTrackingNumber() : "STY-EXP-" + (800000 + order.getId());
        String courier = order.getCourierPartner() != null ? order.getCourierPartner() : "BlueDart Luxury Air Express";
        String loc = order.getCurrentLocation() != null ? order.getCurrentLocation() : "Atelier Sorting Facility, Mumbai";
        String est = order.getEstimatedDelivery() != null ? order.getEstimatedDelivery() : "Expected within 3-4 Business Days";

        return new OrderTrackingResponse(
                order.getId(),
                trackingNum,
                courier,
                status,
                loc,
                est,
                order.getOrderDate(),
                order.getDeliveredAt(),
                order.getCustomerName(),
                null,
                null,
                order.getTotalAmount(),
                order.getPaymentStatus() != null ? order.getPaymentStatus() : "PENDING",
                null,
                items,
                milestones
        );
    }
}
