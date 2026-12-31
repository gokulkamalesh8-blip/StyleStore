package com.example.stylestore.service;

import com.example.stylestore.dto.PaymentDtos.VerifyPaymentRequest;
import com.example.stylestore.dto.PaymentDtos.VerifyPaymentResponse;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.Payment;
import com.example.stylestore.entity.User;
import com.example.stylestore.exception.RetryableWebhookException;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.PaymentEventRepository;
import com.example.stylestore.repository.PaymentRepository;
import com.example.stylestore.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final String TEST_KEY_SECRET = "test_key_secret_123";
    private static final String TEST_WEBHOOK_SECRET = "test_webhook_secret_456";

    @Mock private PaymentRepository paymentRepository;
    @Mock private CustomerOrderRepository orderRepository;
    @Mock private UserRepository userRepository;
    @Mock private PaymentEventRepository paymentEventRepository;
    @Mock private PaymentEventClaimer paymentEventClaimer;
    @Mock private Environment environment;

    private PaymentService paymentService;
    private CustomerOrder order;
    private Payment payment;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(
                paymentRepository,
                orderRepository,
                userRepository,
                paymentEventRepository,
                paymentEventClaimer,
                environment,
                new ObjectMapper()
        );
        ReflectionTestUtils.setField(paymentService, "razorpayKeySecret", TEST_KEY_SECRET);
        ReflectionTestUtils.setField(paymentService, "razorpayWebhookSecret", TEST_WEBHOOK_SECRET);

        User user = new User();
        ReflectionTestUtils.setField(user, "id", 1L);

        order = new CustomerOrder();
        ReflectionTestUtils.setField(order, "id", 10L);
        order.setUser(user);
        order.setTotalAmount(new BigDecimal("1999.00"));
        order.setStatus("PLACED");
        order.setPaymentStatus("PENDING");

        payment = new Payment();
        ReflectionTestUtils.setField(payment, "id", 100L);
        payment.setOrder(order);
        payment.setUser(user);
        payment.setAmount(new BigDecimal("1999.00"));
        payment.setCurrency("INR");
        payment.setMethod("UPI");
        payment.setStatus("CREATED");
        payment.setRazorpayOrderId("order_test_123");
    }

    @Test
    void verifyPayment_failsClosedInProdWhenSecretMissing() {
        ReflectionTestUtils.setField(paymentService, "razorpayKeySecret", "");
        when(environment.acceptsProfiles(any(Profiles.class))).thenReturn(true);

        VerifyPaymentRequest req = new VerifyPaymentRequest("order_test_123", "pay_1", "sig_1");

        assertThatThrownBy(() -> paymentService.verifyPayment(1L, req))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("production");
    }

    @Test
    void webhook_failsClosedInProdWhenSecretMissing() {
        ReflectionTestUtils.setField(paymentService, "razorpayWebhookSecret", "");
        when(environment.acceptsProfiles(any(Profiles.class))).thenReturn(true);

        assertThatThrownBy(() -> paymentService.handleWebhook("{}", "sig", "evt_1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("production");
    }

    @Test
    void verifyPayment_acceptsValidHmacSignature() {
        String sig = PaymentService.calculateHmacSha256("order_test_123|pay_valid", TEST_KEY_SECRET);
        when(paymentRepository.findByRazorpayOrderId("order_test_123")).thenReturn(Optional.of(payment));

        VerifyPaymentResponse res = paymentService.verifyPayment(
                1L, new VerifyPaymentRequest("order_test_123", "pay_valid", sig)
        );

        assertThat(res.status()).isEqualTo("PAID");
        assertThat(payment.getStatus()).isEqualTo("PAID");
        assertThat(order.getStatus()).isEqualTo("CONFIRMED");
        assertThat(order.getPaymentStatus()).isEqualTo("PAID");
    }

    @Test
    void verifyPayment_rejectsInvalidSignature() {
        when(paymentRepository.findByRazorpayOrderId("order_test_123")).thenReturn(Optional.of(payment));

        VerifyPaymentResponse res = paymentService.verifyPayment(
                1L, new VerifyPaymentRequest("order_test_123", "pay_1", "invalid_sig")
        );

        assertThat(res.status()).isEqualTo("FAILED");
        assertThat(payment.getStatus()).isEqualTo("FAILED");
        verify(orderRepository, never()).save(any());
    }

    @Test
    void webhook_rejectsInvalidSignature() {
        String payload = "{\"event\":\"payment.captured\"}";
        assertThatThrownBy(() -> paymentService.handleWebhook(payload, "wrong_sig", "evt_1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid webhook signature");
    }

    @Test
    void webhook_rejectsMissingAndOversizedEventId() {
        String payload = "{\"event\":\"payment.captured\"}";
        String sig = PaymentService.calculateHmacSha256(payload, TEST_WEBHOOK_SECRET);

        assertThatThrownBy(() -> paymentService.handleWebhook(payload, sig, "  "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("X-Razorpay-Event-Id");

        String longEventId = "e".repeat(256);
        assertThatThrownBy(() -> paymentService.handleWebhook(payload, sig, longEventId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maximum length");
    }

    @Test
    void webhook_ignoresDuplicateEvent() {
        String payload = "{\"event\":\"payment.captured\"}";
        String sig = PaymentService.calculateHmacSha256(payload, TEST_WEBHOOK_SECRET);
        when(paymentEventClaimer.tryClaimEvent(eq("evt_dup"), eq("payment.captured"), eq(payload))).thenReturn(false);

        paymentService.handleWebhook(payload, sig, "evt_dup");

        verify(paymentRepository, never()).save(any());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void webhook_handlesConcurrentDuplicateSafely() {
        String payload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_1\",\"order_id\":\"order_test_123\",\"amount\":199900,\"currency\":\"INR\"}}}}";
        String sig = PaymentService.calculateHmacSha256(payload, TEST_WEBHOOK_SECRET);
        when(paymentEventClaimer.tryClaimEvent(eq("evt_race"), eq("payment.captured"), eq(payload))).thenReturn(false);

        paymentService.handleWebhook(payload, sig, "evt_race");

        verify(paymentRepository, never()).save(any());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void webhook_processesPaymentCaptured() {
        String payload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_cap\",\"order_id\":\"order_test_123\",\"amount\":199900,\"currency\":\"INR\"}}}}";
        String sig = PaymentService.calculateHmacSha256(payload, TEST_WEBHOOK_SECRET);
        when(paymentEventClaimer.tryClaimEvent(eq("evt_cap"), eq("payment.captured"), eq(payload))).thenReturn(true);
        when(paymentRepository.findByRazorpayOrderId("order_test_123")).thenReturn(Optional.of(payment));

        paymentService.handleWebhook(payload, sig, "evt_cap");

        assertThat(payment.getStatus()).isEqualTo("PAID");
        assertThat(payment.getRazorpayPaymentId()).isEqualTo("pay_cap");
        assertThat(order.getStatus()).isEqualTo("CONFIRMED");
        assertThat(order.getPaymentStatus()).isEqualTo("PAID");
    }

    @Test
    void webhook_processesPaymentFailed() {
        String payload = "{\"event\":\"payment.failed\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_fail\",\"order_id\":\"order_test_123\",\"amount\":199900,\"currency\":\"INR\"}}}}";
        String sig = PaymentService.calculateHmacSha256(payload, TEST_WEBHOOK_SECRET);
        when(paymentEventClaimer.tryClaimEvent(eq("evt_fail"), eq("payment.failed"), eq(payload))).thenReturn(true);
        when(paymentRepository.findByRazorpayOrderId("order_test_123")).thenReturn(Optional.of(payment));

        paymentService.handleWebhook(payload, sig, "evt_fail");

        assertThat(payment.getStatus()).isEqualTo("FAILED");
        assertThat(order.getPaymentStatus()).isEqualTo("FAILED");
    }

    @Test
    void webhook_marksNeedsReviewOnMissingInvalidOrMismatchedAmountCurrency() {
        when(paymentRepository.findByRazorpayOrderId("order_test_123")).thenReturn(Optional.of(payment));

        String[] badPayloads = {
                // Missing amount
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"p1\",\"order_id\":\"order_test_123\",\"currency\":\"INR\"}}}}",
                // Non-numeric amount
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"p2\",\"order_id\":\"order_test_123\",\"amount\":\"abc\",\"currency\":\"INR\"}}}}",
                // Zero amount
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"p3\",\"order_id\":\"order_test_123\",\"amount\":0,\"currency\":\"INR\"}}}}",
                // Missing currency
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"p4\",\"order_id\":\"order_test_123\",\"amount\":199900}}}}",
                // Wrong amount
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"p5\",\"order_id\":\"order_test_123\",\"amount\":50000,\"currency\":\"INR\"}}}}",
                // Wrong currency
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"p6\",\"order_id\":\"order_test_123\",\"amount\":199900,\"currency\":\"USD\"}}}}"
        };

        for (int i = 0; i < badPayloads.length; i++) {
            payment.setStatus("CREATED");
            order.setPaymentStatus("PENDING");
            String evtId = "evt_bad_" + i;
            String p = badPayloads[i];
            String sig = PaymentService.calculateHmacSha256(p, TEST_WEBHOOK_SECRET);
            when(paymentEventClaimer.tryClaimEvent(eq(evtId), eq("payment.captured"), eq(p))).thenReturn(true);

            paymentService.handleWebhook(p, sig, evtId);

            assertThat(payment.getStatus()).isEqualTo("NEEDS_REVIEW");
            assertThat(order.getPaymentStatus()).isEqualTo("PENDING");
        }
    }

    @Test
    void webhook_protectsPaymentOrderAmountDiscrepancy() {
        payment.setAmount(new BigDecimal("1800.00"));
        order.setTotalAmount(new BigDecimal("1999.00"));
        String payload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"p_diff\",\"order_id\":\"order_test_123\",\"amount\":199900,\"currency\":\"INR\"}}}}";
        String sig = PaymentService.calculateHmacSha256(payload, TEST_WEBHOOK_SECRET);
        when(paymentEventClaimer.tryClaimEvent(eq("evt_diff"), eq("payment.captured"), eq(payload))).thenReturn(true);
        when(paymentRepository.findByRazorpayOrderId("order_test_123")).thenReturn(Optional.of(payment));

        paymentService.handleWebhook(payload, sig, "evt_diff");

        assertThat(payment.getStatus()).isEqualTo("NEEDS_REVIEW");
        assertThat(order.getPaymentStatus()).isEqualTo("PENDING");
    }

    @Test
    void webhook_protectsTerminalStatusesBeforeMismatchChecks() {
        when(paymentRepository.findByRazorpayOrderId("order_test_123")).thenReturn(Optional.of(payment));
        String badPayload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"p_late\",\"order_id\":\"order_test_123\",\"amount\":100,\"currency\":\"USD\"}}}}";
        String badSig = PaymentService.calculateHmacSha256(badPayload, TEST_WEBHOOK_SECRET);
        String failPayload = "{\"event\":\"payment.failed\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"p_late_f\",\"order_id\":\"order_test_123\",\"amount\":199900,\"currency\":\"INR\"}}}}";
        String failSig = PaymentService.calculateHmacSha256(failPayload, TEST_WEBHOOK_SECRET);

        for (String terminal : new String[]{"PAID", "REFUNDED", "PARTIALLY_REFUNDED", "COD_COLLECTED"}) {
            payment.setStatus(terminal);
            order.setPaymentStatus(terminal);

            when(paymentEventClaimer.tryClaimEvent(eq("evt_t_" + terminal), eq("payment.captured"), eq(badPayload))).thenReturn(true);
            paymentService.handleWebhook(badPayload, badSig, "evt_t_" + terminal);
            assertThat(payment.getStatus()).isEqualTo(terminal);

            when(paymentEventClaimer.tryClaimEvent(eq("evt_tf_" + terminal), eq("payment.failed"), eq(failPayload))).thenReturn(true);
            paymentService.handleWebhook(failPayload, failSig, "evt_tf_" + terminal);
            assertThat(payment.getStatus()).isEqualTo(terminal);
            assertThat(order.getPaymentStatus()).isEqualTo(terminal);
        }
    }

    @Test
    void webhook_throwsRetryableExceptionForUnknownPayment() {
        String payload = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_miss\",\"order_id\":\"order_missing\",\"amount\":199900,\"currency\":\"INR\"}}}}";
        String sig = PaymentService.calculateHmacSha256(payload, TEST_WEBHOOK_SECRET);
        when(paymentEventClaimer.tryClaimEvent(eq("evt_miss"), eq("payment.captured"), eq(payload))).thenReturn(true);
        when(paymentRepository.findByRazorpayOrderId("order_missing")).thenReturn(Optional.empty());
        when(paymentRepository.findByRazorpayPaymentId("pay_miss")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.handleWebhook(payload, sig, "evt_miss"))
                .isInstanceOf(RetryableWebhookException.class);
    }

    @Test
    void webhook_ignoresUnsupportedEventSafely() {
        String payload = "{\"event\":\"order.paid\",\"payload\":{}}";
        String sig = PaymentService.calculateHmacSha256(payload, TEST_WEBHOOK_SECRET);
        when(paymentEventClaimer.tryClaimEvent(eq("evt_other"), eq("order.paid"), eq(payload))).thenReturn(true);

        paymentService.handleWebhook(payload, sig, "evt_other");

        verify(paymentEventClaimer).tryClaimEvent(eq("evt_other"), eq("order.paid"), eq(payload));
        verify(paymentRepository, never()).save(any());
        verify(orderRepository, never()).save(any());
    }
}
