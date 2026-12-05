package com.example.stylestore.controller;

import com.example.stylestore.dto.PaymentDtos.PaymentDetailDto;
import com.example.stylestore.dto.PaymentDtos.RefundRequest;
import com.example.stylestore.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/payments")
@PreAuthorize("hasAnyRole('ADMIN')")
public class AdminPaymentController {

    private final PaymentService paymentService;

    public AdminPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    public ResponseEntity<List<PaymentDetailDto>> getPayments(
            @RequestParam(value = "status", required = false) String status) {
        return ResponseEntity.ok(paymentService.getAdminPayments(status));
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<PaymentDetailDto> refund(
            @PathVariable Long id,
            @RequestBody(required = false) RefundRequest req) {
        return ResponseEntity.ok(paymentService.refund(id, req));
    }

    @PatchMapping("/{id}/cod-collected")
    public ResponseEntity<PaymentDetailDto> markCodCollected(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.markCodCollected(id));
    }
}
