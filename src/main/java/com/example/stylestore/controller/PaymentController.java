package com.example.stylestore.controller;

import com.example.stylestore.dto.PaymentDtos.*;
import com.example.stylestore.security.AppUserDetails;
import com.example.stylestore.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/config")
    public ResponseEntity<PaymentConfigResponse> getConfig() {
        return ResponseEntity.ok(paymentService.getConfig());
    }

    @PostMapping("/initiate")
    public ResponseEntity<InitiatePaymentResponse> initiatePayment(
            @AuthenticationPrincipal AppUserDetails me,
            @RequestBody InitiatePaymentRequest req) {
        return ResponseEntity.ok(paymentService.initiatePayment(me.getId(), req));
    }

    @PostMapping("/verify")
    public ResponseEntity<VerifyPaymentResponse> verifyPayment(
            @AuthenticationPrincipal AppUserDetails me,
            @RequestBody VerifyPaymentRequest req) {
        return ResponseEntity.ok(paymentService.verifyPayment(me.getId(), req));
    }

    @PostMapping("/cod")
    public ResponseEntity<VerifyPaymentResponse> chooseCod(
            @AuthenticationPrincipal AppUserDetails me,
            @RequestBody CodPaymentRequest req) {
        return ResponseEntity.ok(paymentService.chooseCod(me.getId(), req.orderId()));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<PaymentDetailDto> getPaymentForOrder(
            @AuthenticationPrincipal AppUserDetails me,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.getPaymentForOrder(me.getId(), orderId));
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId,
            @RequestBody String rawPayload) {
        paymentService.handleWebhook(rawPayload, signature, eventId);
        return ResponseEntity.ok("OK");
    }
}
