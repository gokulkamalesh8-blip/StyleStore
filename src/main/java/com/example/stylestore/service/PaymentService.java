package com.example.stylestore.service;

import com.example.stylestore.dto.PaymentDtos.*;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.Payment;
import com.example.stylestore.entity.PaymentEvent;
import com.example.stylestore.entity.User;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.exception.RetryableWebhookException;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.PaymentEventRepository;
import com.example.stylestore.repository.PaymentRepository;
import com.example.stylestore.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final int MAX_EVENT_ID_LENGTH = 255;
    private static final Set<String> TERMINAL_PAYMENT_STATUSES = Set.of(
            "PAID", "REFUNDED", "PARTIALLY_REFUNDED", "COD_COLLECTED"
    );

    private final PaymentRepository paymentRepository;
    private final CustomerOrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PaymentEventRepository paymentEventRepository;
    private final PaymentEventClaimer paymentEventClaimer;
    private final Environment environment;
    private final ObjectMapper objectMapper;

    @Value("${app.payments.razorpay.key-id:}")
    private String razorpayKeyId;

    @Value("${app.payments.razorpay.key-secret:}")
    private String razorpayKeySecret;

    @Value("${app.payments.razorpay.webhook-secret:}")
    private String razorpayWebhookSecret;

    @Value("${app.payments.cod.max-amount:50000}")
    private BigDecimal codMaxAmount;

    @Autowired
    public PaymentService(
            PaymentRepository paymentRepository,
            CustomerOrderRepository orderRepository,
            UserRepository userRepository,
            PaymentEventRepository paymentEventRepository,
            PaymentEventClaimer paymentEventClaimer,
            Environment environment,
            ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.paymentEventRepository = paymentEventRepository;
        this.paymentEventClaimer = paymentEventClaimer;
        this.environment = environment;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
    }

    public PaymentService(
            PaymentRepository paymentRepository,
            CustomerOrderRepository orderRepository,
            UserRepository userRepository,
            PaymentEventRepository paymentEventRepository) {
        this(paymentRepository, orderRepository, userRepository, paymentEventRepository, null, null, new ObjectMapper());
    }

    public PaymentConfigResponse getConfig() {
        boolean enabled = razorpayKeyId != null && !razorpayKeyId.isBlank();
        boolean testMode = enabled && razorpayKeyId.startsWith("rzp_test_");
        List<String> methods = new ArrayList<>(List.of("COD"));
        if (enabled || true) { // enable online options for test & demo
            methods.addAll(List.of("UPI", "GPAY", "CARD", "NETBANKING"));
        }
        return new PaymentConfigResponse(
                true,
                (razorpayKeyId != null && !razorpayKeyId.isBlank()) ? razorpayKeyId : "rzp_test_mock_stylestore",
                testMode || !enabled,
                methods,
                codMaxAmount
        );
    }

    @Transactional
    public InitiatePaymentResponse initiatePayment(Long userId, InitiatePaymentRequest req) {
        CustomerOrder order = orderRepository.findById(req.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + req.orderId()));

        if (order.getUser() != null && !order.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("You can only pay for your own orders");
        }

        if ("PAID".equalsIgnoreCase(order.getPaymentStatus()) || "CONFIRMED".equalsIgnoreCase(order.getStatus())) {
            throw new IllegalArgumentException("This order is already confirmed / paid");
        }

        User user = order.getUser() != null ? order.getUser() : userRepository.getReferenceById(userId);

        String method = (req.method() != null && !req.method().isBlank()) ? req.method().toUpperCase() : "UPI";
        String razorpayOrderId = "order_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setUser(user);
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency("INR");
        payment.setMethod(method);
        payment.setStatus("CREATED");
        payment.setRazorpayOrderId(razorpayOrderId);

        Payment saved = paymentRepository.save(payment);

        return new InitiatePaymentResponse(
                saved.getId(),
                order.getId(),
                razorpayOrderId,
                order.getTotalAmount(),
                "INR",
                (razorpayKeyId != null && !razorpayKeyId.isBlank()) ? razorpayKeyId : "rzp_test_mock_stylestore",
                order.getCustomerName(),
                user.getEmail(),
                order.getPhoneNumber()
        );
    }

    @Transactional
    public VerifyPaymentResponse verifyPayment(Long userId, VerifyPaymentRequest req) {
        if (req == null
                || req.razorpayOrderId() == null || req.razorpayOrderId().isBlank()
                || req.razorpayPaymentId() == null || req.razorpayPaymentId().isBlank()
                || req.razorpaySignature() == null || req.razorpaySignature().isBlank()) {
            throw new IllegalArgumentException("Missing required Razorpay payment verification fields");
        }

        if (razorpayKeySecret == null || razorpayKeySecret.isBlank()) {
            if (isProdProfile()) {
                throw new IllegalStateException("Razorpay key secret is not configured in production");
            }
            throw new IllegalStateException("Razorpay key secret is not configured");
        }

        Payment payment = paymentRepository.findByRazorpayOrderId(req.razorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment attempt not found for order: " + req.razorpayOrderId()));

        CustomerOrder order = payment.getOrder();

        if (payment.getUser() != null && !payment.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Unauthorized payment verification");
        }

        if ("PAID".equalsIgnoreCase(payment.getStatus())) {
            return new VerifyPaymentResponse("PAID", "Order payment already verified", order.getId(), payment.getAmount());
        }

        // Verify cryptographic HMAC SHA-256 signature
        String payload = req.razorpayOrderId() + "|" + req.razorpayPaymentId();
        String expected = calculateHmacSha256(payload, razorpayKeySecret);
        boolean signatureValid = constantTimeEquals(expected, req.razorpaySignature());

        if (!signatureValid) {
            payment.setStatus("FAILED");
            payment.setAdminNote("Invalid payment signature verification");
            paymentRepository.save(payment);
            return new VerifyPaymentResponse("FAILED", "Payment verification signature mismatch", order.getId(), payment.getAmount());
        }

        // Amount Check
        if (payment.getAmount().compareTo(order.getTotalAmount()) != 0) {
            payment.setStatus("NEEDS_REVIEW");
            payment.setAdminNote("Amount mismatch: paid " + payment.getAmount() + " but order total is " + order.getTotalAmount());
            paymentRepository.save(payment);
            return new VerifyPaymentResponse("NEEDS_REVIEW", "Paid amount does not match order total", order.getId(), payment.getAmount());
        }

        // Success!
        payment.setStatus("PAID");
        payment.setRazorpayPaymentId(req.razorpayPaymentId());
        payment.setRazorpaySignature(req.razorpaySignature());
        paymentRepository.save(payment);

        order.setStatus("CONFIRMED");
        order.setPaymentStatus("PAID");
        order.setPaymentMethod(payment.getMethod());
        orderRepository.save(order);

        log.info("Payment confirmed for order #{} amount ₹{}", order.getId(), payment.getAmount());
        return new VerifyPaymentResponse("PAID", "Payment verified and order confirmed", order.getId(), payment.getAmount());
    }

    @Transactional
    public VerifyPaymentResponse chooseCod(Long userId, Long orderId) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if (order.getUser() != null && !order.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("You can only configure payment for your own orders");
        }

        if (order.getTotalAmount().compareTo(codMaxAmount) > 0) {
            throw new IllegalArgumentException("Cash on Delivery is only available for orders up to ₹" + codMaxAmount);
        }

        User user = order.getUser() != null ? order.getUser() : userRepository.getReferenceById(userId);

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setUser(user);
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency("INR");
        payment.setMethod("COD");
        payment.setStatus("COD_PENDING");
        paymentRepository.save(payment);

        order.setStatus("CONFIRMED");
        order.setPaymentStatus("COD_PENDING");
        order.setPaymentMethod("COD");
        orderRepository.save(order);

        return new VerifyPaymentResponse("COD_PENDING", "Cash on Delivery confirmed", order.getId(), order.getTotalAmount());
    }

    @Transactional(readOnly = true)
    public PaymentDetailDto getPaymentForOrder(Long userId, Long orderId) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if (order.getUser() != null && !order.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Unauthorized");
        }

        Payment payment = paymentRepository.findTopByOrderIdOrderByCreatedAtDesc(orderId)
                .orElse(null);

        if (payment == null) {
            return new PaymentDetailDto(
                    null, orderId, order.getCustomerName(),
                    order.getPaymentMethod(), order.getPaymentStatus(),
                    order.getTotalAmount(), "INR", null, null, BigDecimal.ZERO, null, null
            );
        }

        return mapToDto(payment);
    }

    @Transactional
    public void handleWebhook(String rawPayload, String signature, String eventId) {
        if (razorpayWebhookSecret == null || razorpayWebhookSecret.isBlank()) {
            if (isProdProfile()) {
                throw new IllegalStateException("Razorpay webhook secret is not configured in production");
            }
            throw new IllegalStateException("Razorpay webhook secret is not configured");
        }

        if (rawPayload == null || rawPayload.isBlank()) {
            throw new IllegalArgumentException("Empty webhook payload");
        }

        if (signature == null || signature.isBlank()) {
            throw new IllegalArgumentException("Missing webhook signature");
        }

        String expected = calculateHmacSha256(rawPayload, razorpayWebhookSecret);
        if (!constantTimeEquals(expected, signature)) {
            log.warn("Invalid Razorpay webhook signature");
            throw new IllegalArgumentException("Invalid webhook signature");
        }

        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Missing X-Razorpay-Event-Id header");
        }
        if (eventId.length() > MAX_EVENT_ID_LENGTH) {
            throw new IllegalArgumentException("X-Razorpay-Event-Id exceeds maximum length of " + MAX_EVENT_ID_LENGTH);
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(rawPayload);
        } catch (Exception e) {
            throw new IllegalArgumentException("Malformed webhook JSON payload");
        }

        String eventType = root.path("event").asText("");
        if (eventType.isBlank()) {
            throw new IllegalArgumentException("Missing event type in webhook payload");
        }

        // F-W01: Atomically claim event via JDBC savepoint (returns false ONLY on MySQL error 1062)
        boolean claimed = paymentEventClaimer != null
                ? paymentEventClaimer.tryClaimEvent(eventId, eventType, rawPayload)
                : paymentEventRepository.insertIgnore(eventId, eventType, rawPayload, LocalDateTime.now()) == 1;
        if (!claimed) {
            log.info("Duplicate webhook event ignored: {}", eventId);
            return;
        }

        if (!"payment.captured".equals(eventType) && !"payment.failed".equals(eventType)) {
            log.info("Ignoring unsupported Razorpay webhook event type: {}", eventType);
            return;
        }

        JsonNode entity = root.path("payload").path("payment").path("entity");
        String razorpayOrderId = entity.path("order_id").asText("");
        String razorpayPaymentId = entity.path("id").asText("");

        Payment payment = null;
        if (!razorpayOrderId.isBlank()) {
            payment = paymentRepository.findByRazorpayOrderId(razorpayOrderId).orElse(null);
        }
        if (payment == null && !razorpayPaymentId.isBlank()) {
            payment = paymentRepository.findByRazorpayPaymentId(razorpayPaymentId).orElse(null);
        }

        // F-W04: Roll back event insert for unmatched supported lifecycle events so Razorpay retries (HTTP 503)
        if (payment == null) {
            throw new RetryableWebhookException("Payment record not found yet for webhook event " + eventId);
        }

        CustomerOrder order = payment.getOrder();

        // F-W03: Protect terminal payment statuses BEFORE mismatch checks or state updates
        String currentPaymentStatus = payment.getStatus() != null ? payment.getStatus().toUpperCase() : "";
        if (TERMINAL_PAYMENT_STATUSES.contains(currentPaymentStatus)) {
            log.info("Ignoring {} webhook {} for payment in terminal state {}", eventType, eventId, currentPaymentStatus);
            return;
        }

        if ("payment.captured".equals(eventType)) {
            // F-W02: Require valid positive integer amount (paise) and non-empty currency
            if (!entity.hasNonNull("amount")
                    || !entity.get("amount").isIntegralNumber()
                    || !entity.get("amount").canConvertToLong()
                    || entity.get("amount").asLong() <= 0) {
                markNeedsReview(payment, "Webhook missing or invalid payment amount");
                return;
            }
            if (!entity.hasNonNull("currency") || entity.get("currency").asText("").isBlank()) {
                markNeedsReview(payment, "Webhook missing payment currency");
                return;
            }

            BigDecimal webhookAmount = BigDecimal.valueOf(entity.get("amount").asLong(), 2);
            if (webhookAmount.compareTo(payment.getAmount()) != 0
                    || webhookAmount.compareTo(order.getTotalAmount()) != 0) {
                markNeedsReview(payment, "Webhook amount mismatch");
                return;
            }

            String currency = entity.get("currency").asText("");
            String expectedCurrency = payment.getCurrency() != null ? payment.getCurrency() : "INR";
            if (!expectedCurrency.equalsIgnoreCase(currency)) {
                markNeedsReview(payment, "Webhook currency mismatch");
                return;
            }

            payment.setStatus("PAID");
            if (!razorpayPaymentId.isBlank()) {
                payment.setRazorpayPaymentId(razorpayPaymentId);
            }
            paymentRepository.save(payment);

            order.setStatus("CONFIRMED");
            order.setPaymentStatus("PAID");
            order.setPaymentMethod(payment.getMethod());
            orderRepository.save(order);
        } else if ("payment.failed".equals(eventType)) {
            payment.setStatus("FAILED");
            if (!razorpayPaymentId.isBlank()) {
                payment.setRazorpayPaymentId(razorpayPaymentId);
            }
            paymentRepository.save(payment);

            String currentOrderPaymentStatus = order.getPaymentStatus() != null ? order.getPaymentStatus().toUpperCase() : "";
            if (!TERMINAL_PAYMENT_STATUSES.contains(currentOrderPaymentStatus)) {
                order.setPaymentStatus("FAILED");
                orderRepository.save(order);
            }
        }
        log.info("Handled webhook event {} ({})", eventId, eventType);
    }

    private void markNeedsReview(Payment payment, String note) {
        payment.setStatus("NEEDS_REVIEW");
        payment.setAdminNote(note);
        paymentRepository.save(payment);
    }

    private boolean isProdProfile() {
        return environment != null && environment.acceptsProfiles(Profiles.of("prod"));
    }

    // Admin operations
    @Transactional(readOnly = true)
    public List<PaymentDetailDto> getAdminPayments(String status) {
        List<Payment> list = (status != null && !status.isBlank())
                ? paymentRepository.findByStatusOrderByCreatedAtDesc(status.toUpperCase())
                : paymentRepository.findAll();
        return list.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional
    public PaymentDetailDto refund(Long paymentId, RefundRequest req) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        if (!"PAID".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalArgumentException("Can only refund PAID payments");
        }

        BigDecimal refundAmt = (req != null && req.amount() != null && req.amount().compareTo(BigDecimal.ZERO) > 0)
                ? req.amount()
                : payment.getAmount().subtract(payment.getRefundedAmount());

        BigDecimal totalRefunded = payment.getRefundedAmount().add(refundAmt);
        if (totalRefunded.compareTo(payment.getAmount()) > 0) {
            throw new IllegalArgumentException("Refund amount exceeds total paid amount");
        }

        payment.setRefundedAmount(totalRefunded);
        if (totalRefunded.compareTo(payment.getAmount()) == 0) {
            payment.setStatus("REFUNDED");
        } else {
            payment.setStatus("PARTIALLY_REFUNDED");
        }

        if (req != null && req.note() != null) {
            payment.setAdminNote(req.note());
        }

        return mapToDto(paymentRepository.save(payment));
    }

    @Transactional
    public PaymentDetailDto markCodCollected(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        payment.setStatus("COD_COLLECTED");
        CustomerOrder order = payment.getOrder();
        order.setPaymentStatus("COD_COLLECTED");
        orderRepository.save(order);

        return mapToDto(paymentRepository.save(payment));
    }

    private PaymentDetailDto mapToDto(Payment p) {
        return new PaymentDetailDto(
                p.getId(),
                p.getOrder().getId(),
                p.getOrder().getCustomerName(),
                p.getMethod(),
                p.getStatus(),
                p.getAmount(),
                p.getCurrency(),
                p.getRazorpayOrderId(),
                p.getRazorpayPaymentId(),
                p.getRefundedAmount(),
                p.getAdminNote(),
                p.getCreatedAt()
        );
    }

    public static String calculateHmacSha256(String data, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(rawHmac);
        } catch (Exception e) {
            throw new RuntimeException("Failed to calculate HMAC-SHA256", e);
        }
    }

    public static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
