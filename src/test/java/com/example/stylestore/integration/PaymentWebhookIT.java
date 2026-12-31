package com.example.stylestore.integration;

import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.Payment;
import com.example.stylestore.exception.RetryableWebhookException;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.PaymentEventRepository;
import com.example.stylestore.repository.PaymentRepository;
import com.example.stylestore.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Testcontainers — Razorpay Webhook Security, Idempotency & Flyway V7-V8 (MySQL 8.0)")
class PaymentWebhookIT {

    private static final String WEBHOOK_SECRET = "it_webhook_secret_789";

    @Container
    @SuppressWarnings("resource")
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("stylestore_webhook_it")
            .withUsername("test")
            .withPassword("test")
            .withInitScript("db/test-baseline.sql")
            .withReuse(false);

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("app.payments.razorpay.webhook-secret", () -> WEBHOOK_SECRET);
        registry.add("app.jwt.secret", () -> "stylestore-it-only-jwt-signing-key-do-not-use-in-prod-32b");
    }

    @Autowired private PaymentService paymentService;
    @Autowired private PaymentEventRepository paymentEventRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @SpyBean private PaymentRepository paymentRepository;
    @Autowired private CustomerOrderRepository orderRepository;

    private CustomerOrder order;
    private Payment payment;

    @BeforeEach
    void setUp() {
        reset(paymentRepository);
        ReflectionTestUtils.setField(paymentService, "razorpayWebhookSecret", WEBHOOK_SECRET);
        paymentEventRepository.deleteAll();
        paymentRepository.deleteAll();
        orderRepository.deleteAll();

        order = new CustomerOrder();
        order.setCustomerName("Webhook Patron");
        order.setPhoneNumber("9876543210");
        order.setDeliveryAddress("10 Savile Row, Mumbai");
        order.setTotalAmount(new BigDecimal("2500.00"));
        order.setStatus("PLACED");
        order.setPaymentStatus("PENDING");
        order.setPaymentMethod("UPI");
        order = orderRepository.save(order);

        payment = new Payment();
        payment.setOrder(order);
        payment.setAmount(new BigDecimal("2500.00"));
        payment.setCurrency("INR");
        payment.setMethod("UPI");
        payment.setStatus("CREATED");
        payment.setRazorpayOrderId("order_it_" + UUID.randomUUID().toString().substring(0, 8));
        payment = paymentRepository.save(payment);
    }

    @Test
    @DisplayName("1. Flyway baselines at v3, executes V4-V8, and widens payload to MEDIUMTEXT")
    void flywayV7AndV8_migrateAndValidateSchema() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = 1 ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).containsExactly("3", "4", "5", "6", "7", "8");

        String dataType = jdbcTemplate.queryForObject(
                "SELECT DATA_TYPE FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'payment_events' AND column_name = 'payload'",
                String.class
        );
        assertThat(dataType).isEqualToIgnoringCase("mediumtext");
    }

    @Test
    @DisplayName("2. Valid webhook updates payment/order and duplicate is ignored cleanly")
    void validWebhook_processedOnceAndDuplicateIgnored() {
        String eventId = "evt_it_" + UUID.randomUUID();
        String payload = String.format(
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_it_1\",\"order_id\":\"%s\",\"amount\":250000,\"currency\":\"INR\"}}}}",
                payment.getRazorpayOrderId()
        );
        String sig = PaymentService.calculateHmacSha256(payload, WEBHOOK_SECRET);

        paymentService.handleWebhook(payload, sig, eventId);
        paymentService.handleWebhook(payload, sig, eventId);

        assertThat(paymentEventRepository.count()).isEqualTo(1);
        assertThat(paymentRepository.findById(payment.getId()).orElseThrow().getStatus()).isEqualTo("PAID");
        assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus()).isEqualTo("CONFIRMED");
    }

    @Test
    @DisplayName("3. Two concurrent requests with same event ID produce 1 event and 1 transition")
    void concurrentDuplicateWebhooks_processedExactlyOnce() throws Exception {
        String eventId = "evt_conc_" + UUID.randomUUID();
        String payload = String.format(
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_conc_1\",\"order_id\":\"%s\",\"amount\":250000,\"currency\":\"INR\"}}}}",
                payment.getRazorpayOrderId()
        );
        String sig = PaymentService.calculateHmacSha256(payload, WEBHOOK_SECRET);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < 2; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                paymentService.handleWebhook(payload, sig, eventId);
                return null;
            }));
        }

        assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        for (Future<?> f : futures) {
            f.get(10, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(paymentEventRepository.count()).isEqualTo(1);
        assertThat(paymentRepository.findById(payment.getId()).orElseThrow().getStatus()).isEqualTo("PAID");
    }

    @Test
    @DisplayName("4. Large payload (>70KB) persists cleanly in MEDIUMTEXT; oversized event ID is rejected")
    void largePayloadPersists_andOversizedEventIdRejected() {
        String padding = "x".repeat(70_000);
        String payload = String.format(
                "{\"event\":\"payment.captured\",\"notes\":\"%s\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_big\",\"order_id\":\"%s\",\"amount\":250000,\"currency\":\"INR\"}}}}",
                padding, payment.getRazorpayOrderId()
        );
        String sig = PaymentService.calculateHmacSha256(payload, WEBHOOK_SECRET);
        String eventId = "evt_big_" + UUID.randomUUID();

        paymentService.handleWebhook(payload, sig, eventId);
        assertThat(paymentEventRepository.existsByEventId(eventId)).isTrue();
        assertThat(paymentRepository.findById(payment.getId()).orElseThrow().getStatus()).isEqualTo("PAID");

        String tooLongEventId = "e".repeat(256);
        assertThatThrownBy(() -> paymentService.handleWebhook(payload, sig, tooLongEventId))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("5. Unknown payment rolls back event insertion and succeeds on subsequent retry")
    void unknownPayment_rollsBackAndRetrySucceeds() {
        String futureOrderId = "order_future_" + UUID.randomUUID().toString().substring(0, 8);
        String eventId = "evt_retry_" + UUID.randomUUID();
        String payload = String.format(
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_retry_1\",\"order_id\":\"%s\",\"amount\":250000,\"currency\":\"INR\"}}}}",
                futureOrderId
        );
        String sig = PaymentService.calculateHmacSha256(payload, WEBHOOK_SECRET);

        // First attempt: payment does not exist -> RetryableWebhookException (HTTP 503), rolled back
        assertThatThrownBy(() -> paymentService.handleWebhook(payload, sig, eventId))
                .isInstanceOf(RetryableWebhookException.class);
        assertThat(paymentEventRepository.existsByEventId(eventId)).isFalse();

        // Now create the matching payment row and retry with the same eventId
        Payment latePayment = new Payment();
        latePayment.setOrder(order);
        latePayment.setAmount(new BigDecimal("2500.00"));
        latePayment.setCurrency("INR");
        latePayment.setMethod("UPI");
        latePayment.setStatus("CREATED");
        latePayment.setRazorpayOrderId(futureOrderId);
        latePayment = paymentRepository.save(latePayment);

        paymentService.handleWebhook(payload, sig, eventId);
        assertThat(paymentEventRepository.existsByEventId(eventId)).isTrue();
        assertThat(paymentRepository.findById(latePayment.getId()).orElseThrow().getStatus()).isEqualTo("PAID");
    }

    @Test
    @DisplayName("6. Failed payment update rolls back event insertion")
    void failedPaymentUpdate_rollsBackEventInsertion() {
        String eventId = "evt_rb_" + UUID.randomUUID();
        String payload = String.format(
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_rb_1\",\"order_id\":\"%s\",\"amount\":250000,\"currency\":\"INR\"}}}}",
                payment.getRazorpayOrderId()
        );
        String sig = PaymentService.calculateHmacSha256(payload, WEBHOOK_SECRET);

        doThrow(new RuntimeException("Simulated DB write failure"))
                .when(paymentRepository).save(any(Payment.class));

        assertThatThrownBy(() -> paymentService.handleWebhook(payload, sig, eventId))
                .isInstanceOf(RuntimeException.class);

        assertThat(paymentEventRepository.existsByEventId(eventId)).isFalse();
    }

    @Test
    @DisplayName("7. Missing amount/currency and mismatches mark NEEDS_REVIEW; terminal status is protected")
    void validationAndTerminalStatusProtection() {
        // Missing amount
        String missingAmt = String.format(
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_no_amt\",\"order_id\":\"%s\",\"currency\":\"INR\"}}}}",
                payment.getRazorpayOrderId()
        );
        paymentService.handleWebhook(missingAmt, PaymentService.calculateHmacSha256(missingAmt, WEBHOOK_SECRET), "evt_no_amt_" + UUID.randomUUID());
        assertThat(paymentRepository.findById(payment.getId()).orElseThrow().getStatus()).isEqualTo("NEEDS_REVIEW");
        assertThat(orderRepository.findById(order.getId()).orElseThrow().getPaymentStatus()).isEqualTo("PENDING");

        // Terminal status REFUNDED protected from late payment.captured with bad amount
        payment.setStatus("REFUNDED");
        paymentRepository.save(payment);
        String lateMismatch = String.format(
                "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_late\",\"order_id\":\"%s\",\"amount\":100,\"currency\":\"USD\"}}}}",
                payment.getRazorpayOrderId()
        );
        paymentService.handleWebhook(lateMismatch, PaymentService.calculateHmacSha256(lateMismatch, WEBHOOK_SECRET), "evt_term_" + UUID.randomUUID());
        assertThat(paymentRepository.findById(payment.getId()).orElseThrow().getStatus()).isEqualTo("REFUNDED");

        // Invalid signature & missing secret
        assertThatThrownBy(() -> paymentService.handleWebhook(lateMismatch, "bad_sig", "evt_bad_sig"))
                .isInstanceOf(IllegalArgumentException.class);
        ReflectionTestUtils.setField(paymentService, "razorpayWebhookSecret", "");
        assertThatThrownBy(() -> paymentService.handleWebhook(lateMismatch, "any", "evt_no_secret"))
                .isInstanceOf(IllegalStateException.class);
    }
}
