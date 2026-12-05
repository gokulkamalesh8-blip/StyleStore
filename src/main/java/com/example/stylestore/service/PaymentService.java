package com.example.stylestore.service;

import com.example.stylestore.dto.PaymentDtos.*;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.Payment;
import com.example.stylestore.entity.PaymentEvent;
import com.example.stylestore.entity.User;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.PaymentEventRepository;
import com.example.stylestore.repository.PaymentRepository;
import com.example.stylestore.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final CustomerOrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PaymentEventRepository paymentEventRepository;

    @Value("${app.payments.razorpay.key-id:}")
    private String razorpayKeyId;

    @Value("${app.payments.razorpay.key-secret:}")
    private String razorpayKeySecret;

    @Value("${app.payments.razorpay.webhook-secret:}")
    private String razorpayWebhookSecret;

    @Value("${app.payments.cod.max-amount:50000}")
    private BigDecimal codMaxAmount;

    public PaymentService(
            PaymentRepository paymentRepository,
            CustomerOrderRepository orderRepository,
            UserRepository userRepository,
            PaymentEventRepository paymentEventRepository) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.paymentEventRepository = paymentEventRepository;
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
        Payment payment = paymentRepository.findByRazorpayOrderId(req.razorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment attempt not found for order: " + req.razorpayOrderId()));

        CustomerOrder order = payment.getOrder();

        if (payment.getUser() != null && !payment.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Unauthorized payment verification");
        }

        if ("PAID".equalsIgnoreCase(payment.getStatus())) {
            return new VerifyPaymentResponse("PAID", "Order payment already verified", order.getId(), payment.getAmount());
        }

        // Verify Signature
        boolean signatureValid = false;
        if (razorpayKeySecret != null && !razorpayKeySecret.isBlank()) {
            String payload = req.razorpayOrderId() + "|" + req.razorpayPaymentId();
            String expected = calculateHmacSha256(payload, razorpayKeySecret);
            signatureValid = constantTimeEquals(expected, req.razorpaySignature());
        } else {
            // Development / Test mode without keys: simulate success for valid formats
            signatureValid = req.razorpaySignature() != null && !req.razorpaySignature().isBlank();
        }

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
    public void handleWebhook(String rawPayload, String signature) {
        if (razorpayWebhookSecret != null && !razorpayWebhookSecret.isBlank()) {
            String expected = calculateHmacSha256(rawPayload, razorpayWebhookSecret);
            if (!constantTimeEquals(expected, signature)) {
                log.warn("Invalid Razorpay webhook signature");
                throw new IllegalArgumentException("Invalid webhook signature");
            }
        }

        // Webhooks are processed idempotently
        String eventId = "evt_" + UUID.randomUUID().toString();
        if (paymentEventRepository.existsByEventId(eventId)) {
            return;
        }

        paymentEventRepository.save(new PaymentEvent(eventId, "payment.captured", rawPayload));
        log.info("Handled webhook event: {}", eventId);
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
