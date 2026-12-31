
package com.example.stylestore.service;

import com.example.stylestore.dto.CheckoutRequestDto;
import com.example.stylestore.dto.OrderResponseDto;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.OrderItem;
import com.example.stylestore.entity.Payment;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.ProductVariant;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.PaymentRepository;
import com.example.stylestore.repository.ProductRepository;
import com.example.stylestore.repository.ProductVariantRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final CustomerOrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final PaymentRepository paymentRepository;
    private final com.example.stylestore.repository.UserRepository userRepository;
    private final CartService cartService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private CouponService couponService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private EmailService emailService;

    public OrderService(
            CustomerOrderRepository orderRepository,
            ProductRepository productRepository,
            ProductVariantRepository variantRepository,
            PaymentRepository paymentRepository,
            com.example.stylestore.repository.UserRepository userRepository,
            CartService cartService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.cartService = cartService;
    }

    /** Admin: list all orders, most recent first */
    @Transactional(readOnly = true)
    public List<OrderResponseDto> getAllOrders() {
        return orderRepository
                .findAll(Sort.by(Sort.Direction.DESC, "orderDate"))
                .stream()
                .map(this::mapToFullDto)
                .collect(Collectors.toList());
    }

    /** Admin: update an order's status */
    @Transactional
    public OrderResponseDto updateOrderStatus(Long orderId, String newStatus) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        order.setStatus(newStatus.toUpperCase());
        if ("DELIVERED".equalsIgnoreCase(newStatus)) {
            order.setDeliveredAt(java.time.LocalDateTime.now());
        }
        CustomerOrder saved = orderRepository.save(order);
        if (emailService != null) {
            String recipientEmail = saved.getUser() != null ? saved.getUser().getEmail() : saved.getGuestEmail();
            if ("CONFIRMED".equalsIgnoreCase(newStatus) || "SHIPPED".equalsIgnoreCase(newStatus) || "DELIVERED".equalsIgnoreCase(newStatus)) {
                emailService.sendOrderStatusEmail(recipientEmail, saved.getId(), saved.getStatus(), saved.getTrackingNumber());
            }
        }
        return mapToFullDto(saved);
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private CheckoutIdempotencyService checkoutIdempotencyService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.stylestore.repository.CheckoutIdempotencyRepository checkoutIdempotencyRepository;

    /** Customer or Guest: place a new order with DB-backed idempotency */
    @Transactional
    public OrderResponseDto placeOrder(CheckoutRequestDto request, Long userId, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.trim().length() > 255) {
            throw new IllegalArgumentException("Idempotency-Key header is required and must be at most 255 characters");
        }
        if (checkoutIdempotencyService == null || checkoutIdempotencyRepository == null) {
            return placeOrder(request, userId);
        }

        String trimmedKey = idempotencyKey.trim();
        String scopeKey = (userId != null)
                ? "USER:" + userId
                : checkoutIdempotencyService.deriveGuestScope(request);
        String requestHash = CheckoutIdempotencyService.computeRequestHash(request);

        boolean claimed = checkoutIdempotencyService.tryClaim(scopeKey, trimmedKey, requestHash);
        if (claimed) {
            OrderResponseDto response = placeOrder(request, userId);
            String encryptedGuestToken = (userId == null)
                    ? checkoutIdempotencyService.encryptGuestToken(response.getGuestAccessToken())
                    : null;
            checkoutIdempotencyService.markCompleted(scopeKey, trimmedKey, response.getOrderId(), encryptedGuestToken);
            return response;
        }

        com.example.stylestore.entity.CheckoutIdempotencyRecord existing = checkoutIdempotencyRepository
                .findByScopeKeyAndIdempotencyKey(scopeKey, trimmedKey)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT,
                        "Checkout request is already in progress; please retry shortly"));

        if (!existing.getRequestHash().equals(requestHash)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT,
                    "Idempotency-Key was already used with a different checkout payload");
        }
        if (!"COMPLETED".equals(existing.getStatus()) || existing.getOrderId() == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT,
                    "Checkout request is already in progress; please retry shortly");
        }

        CustomerOrder existingOrder = orderRepository.findById(existing.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + existing.getOrderId()));
        OrderResponseDto replay = new OrderResponseDto(
                existingOrder.getId(),
                existingOrder.getCustomerName(),
                existingOrder.getTotalAmount(),
                existingOrder.getStatus(),
                existingOrder.getOrderDate()
        );
        if (userId == null && existing.getEncryptedGuestToken() != null) {
            replay.setGuestAccessToken(checkoutIdempotencyService.decryptGuestToken(existing.getEncryptedGuestToken()));
        }
        return replay;
    }

    /** Customer or Guest: place a new order */
    @Transactional
    public OrderResponseDto placeOrder(CheckoutRequestDto request, Long userId) {

        CustomerOrder order = new CustomerOrder();
        if (userId != null) {
            userRepository.findById(userId).ifPresent(order::setUser);
        }

        order.setCustomerName(request.getCustomerName().trim());
        order.setPhoneNumber(request.getPhoneNumber().trim());
        order.setDeliveryAddress(request.getDeliveryAddress().trim());
        order.setTotalAmount(BigDecimal.ZERO);
        order.setStatus("PLACED");
        order.setPaymentStatus("PENDING");
        order.setPaymentMethod("COD");

        BigDecimal total = BigDecimal.ZERO;

        for (CheckoutRequestDto.OrderItemRequestDto requestedItem
                : request.getItems()) {

            Product product = productRepository
                    .findById(requestedItem.getProductId())
                    .filter(Product::isActive)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Active product not found: "
                                            + requestedItem.getProductId()));

            int quantity = requestedItem.getQuantity();
            if (quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be greater than zero");
            }

            // Strict variant validation & atomic stock decrement for products with variants
            List<ProductVariant> productVariants = variantRepository.findByProductId(product.getId());
            if (!productVariants.isEmpty()) {
                String reqSize = requestedItem.getSize() != null ? requestedItem.getSize().trim() : "";
                String reqColor = requestedItem.getColor() != null ? requestedItem.getColor().trim() : "";
                if (reqSize.isEmpty() || reqColor.isEmpty()) {
                    throw new IllegalArgumentException("Size and color are required for " + product.getName());
                }
                boolean variantExists = productVariants.stream()
                        .anyMatch(v -> reqSize.equalsIgnoreCase(v.getSize()) && reqColor.equalsIgnoreCase(v.getColor()));
                if (!variantExists) {
                    throw new IllegalArgumentException("Invalid size/color combination for " + product.getName());
                }
                int updated = variantRepository.decrementStockIfAvailable(
                        product.getId(), reqSize, reqColor, quantity);
                if (updated == 0) {
                    throw new IllegalStateException(
                            "Insufficient stock for " + product.getName()
                                    + " (" + reqSize + ", " + reqColor + ")"
                    );
                }
            }

            OrderItem item = new OrderItem();
            item.setCustomerOrder(order);
            item.setProduct(product);
            item.setProductName(product.getName());
            item.setSize(requestedItem.getSize());
            item.setColor(requestedItem.getColor());
            item.setUnitPrice(product.getPrice());
            item.setQuantity(quantity);

            total = total.add(
                    product.getPrice()
                            .multiply(BigDecimal.valueOf(quantity))
            );

            order.getItems().add(item);
        }

        if (request.getGuestEmail() != null && !request.getGuestEmail().isBlank()) {
            order.setGuestEmail(request.getGuestEmail().trim().toLowerCase());
        }

        // Apply validated coupon discount server-side
        BigDecimal discount = BigDecimal.ZERO;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank() && couponService != null) {
            discount = couponService.redeem(request.getCouponCode(), total);
            order.setCouponCode(request.getCouponCode().trim().toUpperCase());
            order.setDiscountAmount(discount);
        }
        BigDecimal finalTotal = total.subtract(discount).max(BigDecimal.ZERO);
        order.setTotalAmount(finalTotal);

        String rawGuestToken = null;
        if (userId == null) {
            rawGuestToken = com.example.stylestore.security.GuestOrderTokenService.generateRawToken();
            order.setGuestAccessTokenHash(com.example.stylestore.security.GuestOrderTokenService.hashToken(rawGuestToken));
        }

        CustomerOrder savedOrder = orderRepository.save(order);

        // Create initial payment record atomically within the same @Transactional checkout
        Payment payment = new Payment();
        payment.setOrder(savedOrder);
        payment.setAmount(finalTotal);
        payment.setCurrency("INR");
        payment.setMethod("COD");
        payment.setStatus("PENDING");
        paymentRepository.save(payment);

        // Send confirmation email (user or guest)
        if (emailService != null) {
            String recipientEmail = savedOrder.getUser() != null ? savedOrder.getUser().getEmail() : savedOrder.getGuestEmail();
            emailService.sendOrderConfirmationEmail(
                    recipientEmail,
                    savedOrder.getId(),
                    savedOrder.getCustomerName(),
                    finalTotal.toPlainString());
        }

        // Clear server cart if user was signed in
        if (userId != null) {
            try {
                cartService.clear(userId);
            } catch (Exception ignored) {}
        }

        OrderResponseDto response = new OrderResponseDto(
                savedOrder.getId(),
                savedOrder.getCustomerName(),
                savedOrder.getTotalAmount(),
                savedOrder.getStatus(),
                savedOrder.getOrderDate()
        );
        if (rawGuestToken != null) {
            response.setGuestAccessToken(rawGuestToken);
        }
        return response;
    }

    private OrderResponseDto mapToFullDto(CustomerOrder o) {
        return new OrderResponseDto(
                o.getId(),
                o.getCustomerName(),
                o.getPhoneNumber(),
                o.getDeliveryAddress(),
                o.getTotalAmount(),
                o.getStatus(),
                o.getOrderDate()
        );
    }
}
