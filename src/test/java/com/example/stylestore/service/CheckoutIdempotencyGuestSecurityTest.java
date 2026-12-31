package com.example.stylestore.service;

import com.example.stylestore.dto.CheckoutRequestDto;
import com.example.stylestore.dto.OrderResponseDto;
import com.example.stylestore.entity.CheckoutIdempotencyRecord;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.ProductVariant;
import com.example.stylestore.repository.CheckoutIdempotencyRepository;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.PaymentRepository;
import com.example.stylestore.repository.ProductRepository;
import com.example.stylestore.repository.ProductVariantRepository;
import com.example.stylestore.repository.UserRepository;
import com.example.stylestore.security.GuestOrderTokenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CheckoutIdempotencyService & OrderService — Guest Scope & Token Replay Security")
class CheckoutIdempotencyGuestSecurityTest {

    private static final String SECRET = "stylestore-unit-test-idempotency-secret-key-32bytes";

    @Mock private DataSource dataSource;
    @Mock private CustomerOrderRepository orderRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ProductVariantRepository variantRepository;
    @Mock private UserRepository userRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private CartService cartService;
    @Mock private CouponService couponService;
    @Mock private EmailService emailService;
    @Mock private CheckoutIdempotencyService mockIdempotencyService;
    @Mock private CheckoutIdempotencyRepository idempotencyRepository;

    @Test
    @DisplayName("Guest scope derivation is deterministic and isolates different guest identities")
    void guestScopeIsDeterministicAndIsolated() {
        CheckoutIdempotencyService svc = new CheckoutIdempotencyService(dataSource, SECRET);
        CheckoutRequestDto guestA1 = buildRequest("9876543210", "a@example.com");
        CheckoutRequestDto guestA2 = buildRequest(" 9876543210 ", "A@EXAMPLE.COM ");
        CheckoutRequestDto guestB = buildRequest("9999999999", "b@example.com");

        String scopeA1 = svc.deriveGuestScope(guestA1);
        String scopeA2 = svc.deriveGuestScope(guestA2);
        String scopeB = svc.deriveGuestScope(guestB);

        assertThat(scopeA1).startsWith("GUEST:").hasSize(70);
        assertThat(scopeA1).isEqualTo(scopeA2);
        assertThat(scopeA1).isNotEqualTo(scopeB);
    }

    @Test
    @DisplayName("Missing or weak idempotency secret fails closed")
    void missingOrWeakSecret_failsClosed() {
        CheckoutIdempotencyService blankSvc = new CheckoutIdempotencyService(dataSource, "");
        CheckoutIdempotencyService shortSvc = new CheckoutIdempotencyService(dataSource, "short-key");
        CheckoutRequestDto req = buildRequest("9876543210", "a@example.com");

        assertThatThrownBy(() -> blankSvc.deriveGuestScope(req))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be configured");
        assertThatThrownBy(() -> shortSvc.deriveGuestScope(req))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
        assertThatThrownBy(() -> blankSvc.encryptGuestToken("raw-token"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("AES-GCM guest token encryption round-trips and rejects wrong key or tampered ciphertext")
    void aesGcmTokenEncryption_roundTripsAndRejectsTampering() {
        CheckoutIdempotencyService svc = new CheckoutIdempotencyService(dataSource, SECRET);
        CheckoutIdempotencyService otherKeySvc = new CheckoutIdempotencyService(
                dataSource, "different-unit-test-idempotency-secret-key-32bytes");

        String raw = GuestOrderTokenService.generateRawToken();
        String encrypted = svc.encryptGuestToken(raw);

        assertThat(encrypted).isNotEqualTo(raw);
        assertThat(svc.decryptGuestToken(encrypted)).isEqualTo(raw);
        assertThatThrownBy(() -> otherKeySvc.decryptGuestToken(encrypted))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> svc.decryptGuestToken("not-valid-base64!!!"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Authorized guest replay returns the same usable guestAccessToken")
    void authorizedGuestReplay_returnsSameUsableToken() {
        CheckoutIdempotencyService realCrypto = new CheckoutIdempotencyService(dataSource, SECRET);
        OrderService orderService = new OrderService(
                orderRepository, productRepository, variantRepository, paymentRepository,
                userRepository, cartService);
        ReflectionTestUtils.setField(orderService, "checkoutIdempotencyService", mockIdempotencyService);
        ReflectionTestUtils.setField(orderService, "checkoutIdempotencyRepository", idempotencyRepository);

        CheckoutRequestDto req = buildRequest("9876543210", "guest@example.com");
        String guestScope = realCrypto.deriveGuestScope(req);
        String rawToken = GuestOrderTokenService.generateRawToken();
        String encrypted = realCrypto.encryptGuestToken(rawToken);
        String reqHash = CheckoutIdempotencyService.computeRequestHash(req);

        CustomerOrder savedOrder = new CustomerOrder();
        ReflectionTestUtils.setField(savedOrder, "id", 55L);
        savedOrder.setCustomerName("Gokul N");
        savedOrder.setTotalAmount(new BigDecimal("1999.00"));
        savedOrder.setStatus("PLACED");
        savedOrder.setGuestAccessTokenHash(GuestOrderTokenService.hashToken(rawToken));

        CheckoutIdempotencyRecord rec = new CheckoutIdempotencyRecord();
        rec.setScopeKey(guestScope);
        rec.setIdempotencyKey("idem-guest-1");
        rec.setRequestHash(reqHash);
        rec.setStatus("COMPLETED");
        rec.setOrderId(55L);
        rec.setEncryptedGuestToken(encrypted);

        when(mockIdempotencyService.deriveGuestScope(req)).thenReturn(guestScope);
        when(mockIdempotencyService.tryClaim(guestScope, "idem-guest-1", reqHash)).thenReturn(false);
        when(idempotencyRepository.findByScopeKeyAndIdempotencyKey(guestScope, "idem-guest-1"))
                .thenReturn(Optional.of(rec));
        when(orderRepository.findById(55L)).thenReturn(Optional.of(savedOrder));
        when(mockIdempotencyService.decryptGuestToken(encrypted)).thenReturn(rawToken);

        OrderResponseDto replay = orderService.placeOrder(req, null, "idem-guest-1");

        assertThat(replay.getOrderId()).isEqualTo(55L);
        assertThat(replay.getGuestAccessToken()).isEqualTo(rawToken);
        assertThat(GuestOrderTokenService.matches(replay.getGuestAccessToken(), savedOrder.getGuestAccessTokenHash())).isTrue();
    }

    private static CheckoutRequestDto buildRequest(String phone, String email) {
        CheckoutRequestDto.OrderItemRequestDto item = new CheckoutRequestDto.OrderItemRequestDto();
        item.setProductId(10L);
        item.setSize("M");
        item.setColor("Black");
        item.setQuantity(1);

        CheckoutRequestDto req = new CheckoutRequestDto();
        req.setCustomerName("Gokul N");
        req.setPhoneNumber(phone);
        req.setDeliveryAddress("42 Atelier Road, Chennai");
        req.setGuestEmail(email);
        req.setItems(List.of(item));
        return req;
    }
}
