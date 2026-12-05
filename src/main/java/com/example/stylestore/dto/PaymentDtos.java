package com.example.stylestore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class PaymentDtos {

    public record PaymentConfigResponse(
            boolean enabled,
            String keyId,
            boolean testMode,
            List<String> methods,
            BigDecimal codMaxAmount
    ) {}

    public record InitiatePaymentRequest(
            Long orderId,
            String method // UPI, GPAY, CARD, NETBANKING
    ) {}

    public record InitiatePaymentResponse(
            Long paymentId,
            Long orderId,
            String razorpayOrderId,
            BigDecimal amount,
            String currency,
            String keyId,
            String customerName,
            String customerEmail,
            String customerPhone
    ) {}

    public record VerifyPaymentRequest(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature
    ) {}

    public record VerifyPaymentResponse(
            String status, // PAID, PENDING, FAILED, NEEDS_REVIEW
            String message,
            Long orderId,
            BigDecimal amount
    ) {}

    public record CodPaymentRequest(
            Long orderId
    ) {}

    public record PaymentDetailDto(
            Long id,
            Long orderId,
            String customerName,
            String method,
            String status,
            BigDecimal amount,
            String currency,
            String razorpayOrderId,
            String razorpayPaymentId,
            BigDecimal refundedAmount,
            String adminNote,
            LocalDateTime createdAt
    ) {}

    public record RefundRequest(
            BigDecimal amount,
            String note
    ) {}
}
