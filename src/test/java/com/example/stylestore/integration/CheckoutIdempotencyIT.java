package com.example.stylestore.integration;

import com.example.stylestore.dto.CheckoutRequestDto;
import com.example.stylestore.dto.OrderResponseDto;
import com.example.stylestore.entity.Category;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.ProductVariant;
import com.example.stylestore.repository.CategoryRepository;
import com.example.stylestore.repository.CheckoutIdempotencyRepository;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.PaymentRepository;
import com.example.stylestore.repository.ProductRepository;
import com.example.stylestore.repository.ProductVariantRepository;
import com.example.stylestore.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.server.ResponseStatusException;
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

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Testcontainers — Checkout Idempotency & Flyway V10 (MySQL 8.0)")
class CheckoutIdempotencyIT {

    @Container
    @SuppressWarnings("resource")
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("stylestore_test")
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
        registry.add("app.jwt.secret", () -> "stylestore-it-only-jwt-signing-key-do-not-use-in-prod-32b");
        registry.add("app.checkout.idempotency-secret", () -> "stylestore-it-only-idempotency-secret-key-32bytes");
    }

    @Autowired private OrderService orderService;
    @Autowired private CustomerOrderRepository orderRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ProductVariantRepository variantRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private CheckoutIdempotencyRepository idempotencyRepository;

    private Product product;
    private ProductVariant variant;

    @BeforeEach
    void setUp() {
        idempotencyRepository.deleteAll();
        paymentRepository.deleteAll();
        orderRepository.deleteAll();
        variantRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();

        Category cat = categoryRepository.save(new Category("Outerwear", "Luxury coats", null));
        product = new Product();
        product.setName("Atelier Coat");
        product.setDescription("Wool coat");
        product.setPrice(new BigDecimal("4000.00"));
        product.setCategory(cat);
        product.setActive(true);
        product = productRepository.save(product);

        variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSize("M");
        variant.setColor("Black");
        variant.setStockQuantity(5);
        variant = variantRepository.save(variant);
    }

    @Test
    @DisplayName("Replay with same key & payload returns original order without duplicate side effects")
    void sameKeySamePayload_replaysOriginalOrder() {
        String key = "idem-" + UUID.randomUUID();
        CheckoutRequestDto req = buildRequest(product.getId(), "M", "Black", 2);

        OrderResponseDto first = orderService.placeOrder(req, null, key);
        OrderResponseDto second = orderService.placeOrder(req, null, key);

        assertThat(second.getOrderId()).isEqualTo(first.getOrderId());
        assertThat(orderRepository.count()).isEqualTo(1);
        assertThat(paymentRepository.count()).isEqualTo(1);
        assertThat(variantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(3);
    }

    @Test
    @DisplayName("Same key with different payload throws 409 Conflict")
    void sameKeyDifferentPayload_throwsConflict() {
        String key = "idem-" + UUID.randomUUID();
        orderService.placeOrder(buildRequest(product.getId(), "M", "Black", 1), null, key);

        assertThatThrownBy(() -> orderService.placeOrder(buildRequest(product.getId(), "M", "Black", 2), null, key))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409 CONFLICT");
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Concurrent duplicate checkout requests create exactly one order and decrement stock once")
    void concurrentDuplicateCheckout_createsOneOrder() throws Exception {
        String key = "idem-race-" + UUID.randomUUID();
        CheckoutRequestDto req = buildRequest(product.getId(), "M", "Black", 2);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();

        for (int i = 0; i < 2; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                try {
                    return orderService.placeOrder(req, null, key);
                } catch (Exception e) {
                    return e;
                }
            }));
        }
        ready.await(5, TimeUnit.SECONDS);
        start.countDown();

        for (Future<Object> f : futures) {
            f.get(15, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        assertThat(orderRepository.count()).isEqualTo(1);
        assertThat(paymentRepository.count()).isEqualTo(1);
        assertThat(variantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(3);
    }

    @Test
    @DisplayName("Failed stock validation rolls back idempotency reservation so valid retry succeeds")
    void failedCheckout_rollsBackReservationAndAllowsRetry() {
        String key = "idem-retry-" + UUID.randomUUID();

        assertThatThrownBy(() -> orderService.placeOrder(buildRequest(product.getId(), "M", "Black", 99), null, key))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock");

        assertThat(idempotencyRepository.count()).isZero();

        OrderResponseDto retry = orderService.placeOrder(buildRequest(product.getId(), "M", "Black", 1), null, key);
        assertThat(retry.getOrderId()).isNotNull();
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Missing Idempotency-Key is rejected with IllegalArgumentException")
    void missingIdempotencyKey_rejected() {
        assertThatThrownBy(() -> orderService.placeOrder(buildRequest(product.getId(), "M", "Black", 1), null, " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Idempotency-Key");
    }

    private static CheckoutRequestDto buildRequest(Long productId, String size, String color, int qty) {
        CheckoutRequestDto.OrderItemRequestDto item = new CheckoutRequestDto.OrderItemRequestDto();
        item.setProductId(productId);
        item.setSize(size);
        item.setColor(color);
        item.setQuantity(qty);

        CheckoutRequestDto req = new CheckoutRequestDto();
        req.setCustomerName("Gokul N");
        req.setPhoneNumber("9876543210");
        req.setDeliveryAddress("42 Atelier Road, Chennai");
        req.setItems(List.of(item));
        return req;
    }
}
