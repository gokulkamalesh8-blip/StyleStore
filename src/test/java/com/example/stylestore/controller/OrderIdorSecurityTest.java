package com.example.stylestore.controller;

import com.example.stylestore.dto.CheckoutRequestDto;
import com.example.stylestore.dto.OrderResponseDto;
import com.example.stylestore.dto.OrderTrackingDto.OrderTrackingResponse;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.User;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.PaymentRepository;
import com.example.stylestore.repository.ProductRepository;
import com.example.stylestore.repository.ProductVariantRepository;
import com.example.stylestore.repository.UserRepository;
import com.example.stylestore.security.AppUserDetails;
import com.example.stylestore.security.GuestOrderTokenService;
import com.example.stylestore.service.CartService;
import com.example.stylestore.service.InvoicePdfService;
import com.example.stylestore.service.OrderService;
import com.example.stylestore.service.OrderTrackingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderController — F-03 Guest Invoice & Tracking IDOR Protection")
class OrderIdorSecurityTest {

    @Mock private OrderService orderService;
    @Mock private CustomerOrderRepository orderRepository;
    @Mock private InvoicePdfService invoicePdfService;

    private OrderTrackingService trackingService;
    private OrderController orderController;

    private User customerA;
    private User customerB;
    private User admin;
    private CustomerOrder customerAOrder;
    private CustomerOrder guestOrder;
    private String guestRawToken;

    @BeforeEach
    void setUp() {
        trackingService = new OrderTrackingService(orderRepository);
        orderController = new OrderController(orderService, trackingService, orderRepository, invoicePdfService);

        customerA = new User();
        customerA.setId(1L);
        customerA.setEmail("a@stylestore.com");
        customerA.setRole("ROLE_CUSTOMER");

        customerB = new User();
        customerB.setId(2L);
        customerB.setEmail("b@stylestore.com");
        customerB.setRole("ROLE_CUSTOMER");

        admin = new User();
        admin.setId(99L);
        admin.setEmail("admin@stylestore.com");
        admin.setRole("ROLE_ADMIN");

        customerAOrder = new CustomerOrder();
        ReflectionTestUtils.setField(customerAOrder, "id", 10L);
        customerAOrder.setUser(customerA);
        customerAOrder.setCustomerName("Customer A");
        customerAOrder.setPhoneNumber("9876543210");
        customerAOrder.setDeliveryAddress("Address A");
        customerAOrder.setTotalAmount(new BigDecimal("1999.00"));
        customerAOrder.setTrackingNumber("STY-EXP-800010");
        ReflectionTestUtils.setField(customerAOrder, "orderDate", LocalDateTime.now());

        guestRawToken = GuestOrderTokenService.generateRawToken();
        guestOrder = new CustomerOrder();
        ReflectionTestUtils.setField(guestOrder, "id", 20L);
        guestOrder.setUser(null);
        guestOrder.setCustomerName("Guest Buyer");
        guestOrder.setPhoneNumber("9998887776");
        guestOrder.setDeliveryAddress("Guest Address");
        guestOrder.setTotalAmount(new BigDecimal("2999.00"));
        guestOrder.setTrackingNumber("STY-EXP-800020");
        guestOrder.setGuestAccessTokenHash(GuestOrderTokenService.hashToken(guestRawToken));
        ReflectionTestUtils.setField(guestOrder, "orderDate", LocalDateTime.now());
    }

    @Test
    @DisplayName("Guest with valid X-Guest-Token can download invoice and track order")
    void guestWithValidToken_allowed() {
        when(orderRepository.findById(20L)).thenReturn(Optional.of(guestOrder));
        when(invoicePdfService.generateGstInvoice(guestOrder)).thenReturn(new byte[]{1, 2, 3});

        ResponseEntity<byte[]> pdfRes = orderController.downloadGstInvoice(20L, null, guestRawToken);
        assertThat(pdfRes.getStatusCode().value()).isEqualTo(200);

        ResponseEntity<OrderTrackingResponse> trackRes = orderController.trackOrder(20L, null, guestRawToken);
        assertThat(trackRes.getBody().orderId()).isEqualTo(20L);
        assertThat(trackRes.getBody().recipientPhone()).isNull();
        assertThat(trackRes.getBody().deliveryAddress()).isNull();
    }

    @Test
    @DisplayName("Missing or invalid guest token is rejected on invoice and tracking")
    void missingOrInvalidGuestToken_rejected() {
        when(orderRepository.findById(20L)).thenReturn(Optional.of(guestOrder));

        assertThatThrownBy(() -> orderController.downloadGstInvoice(20L, null, null))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> orderController.downloadGstInvoice(20L, null, "wrong-token"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> orderController.trackOrder(20L, null, "wrong-token"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Customer B cannot access Customer A's invoice or tracking")
    void crossCustomer_rejected() {
        when(orderRepository.findById(10L)).thenReturn(Optional.of(customerAOrder));
        AppUserDetails principalB = new AppUserDetails(customerB);

        assertThatThrownBy(() -> orderController.downloadGstInvoice(10L, principalB, null))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> orderController.trackOrder(10L, principalB, null))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> orderController.searchTracking("10", principalB, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Authenticated customer cannot access guest order without valid guest token")
    void authenticatedUserCannotAccessGuestOrder() {
        when(orderRepository.findById(20L)).thenReturn(Optional.of(guestOrder));
        AppUserDetails principalA = new AppUserDetails(customerA);

        assertThatThrownBy(() -> orderController.downloadGstInvoice(20L, principalA, null))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> orderController.trackOrder(20L, principalA, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Public /api/orders/track cannot enumerate orders without ownership proof")
    void publicTrackCannotEnumerate() {
        when(orderRepository.findById(10L)).thenReturn(Optional.of(customerAOrder));
        when(orderRepository.findById(20L)).thenReturn(Optional.of(guestOrder));

        assertThatThrownBy(() -> orderController.searchTracking("10", null, null))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> orderController.searchTracking("20", null, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Admin can access both customer and guest invoice/tracking")
    void adminAllowed() {
        when(orderRepository.findById(20L)).thenReturn(Optional.of(guestOrder));
        when(invoicePdfService.generateGstInvoice(guestOrder)).thenReturn(new byte[]{1, 2, 3});
        AppUserDetails adminPrincipal = new AppUserDetails(admin);

        assertThat(orderController.downloadGstInvoice(20L, adminPrincipal, null).getStatusCode().value()).isEqualTo(200);
        assertThat(orderController.trackOrder(20L, adminPrincipal, null).getBody().orderId()).isEqualTo(20L);
    }

    @Test
    @DisplayName("Authenticated Customer A cannot access Customer B's order even when sending valid guestRawToken")
    void authenticatedCustomerACannotAccessCustomerBOrderWithGuestToken() {
        CustomerOrder customerBOrder = new CustomerOrder();
        ReflectionTestUtils.setField(customerBOrder, "id", 11L);
        customerBOrder.setUser(customerB);
        customerBOrder.setCustomerName("Customer B");
        customerBOrder.setPhoneNumber("9876543211");
        customerBOrder.setDeliveryAddress("Address B");
        customerBOrder.setTotalAmount(new BigDecimal("1499.00"));
        customerBOrder.setTrackingNumber("STY-EXP-800011");
        ReflectionTestUtils.setField(customerBOrder, "orderDate", LocalDateTime.now());

        when(orderRepository.findById(11L)).thenReturn(Optional.of(customerBOrder));
        AppUserDetails principalA = new AppUserDetails(customerA);

        assertThatThrownBy(() -> orderController.downloadGstInvoice(11L, principalA, guestRawToken))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> orderController.trackOrder(11L, principalA, guestRawToken))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Authenticated checkout (non-null userId) returns guestAccessToken == null")
    void authenticatedCheckout_returnsNullGuestAccessToken() {
        OrderService realOrderService = createRealOrderService(true);
        CheckoutRequestDto request = createCheckoutRequest();

        OrderResponseDto response = realOrderService.placeOrder(request, customerA.getId());

        assertThat(response.getGuestAccessToken()).isNull();
    }

    @Test
    @DisplayName("Guest checkout (userId == null) returns non-null guestAccessToken")
    void guestCheckout_returnsNonNullGuestAccessToken() {
        OrderService realOrderService = createRealOrderService(false);
        CheckoutRequestDto request = createCheckoutRequest();

        OrderResponseDto response = realOrderService.placeOrder(request, null);

        assertThat(response.getGuestAccessToken()).isNotBlank();
    }

    private OrderService createRealOrderService(boolean authenticated) {
        ProductRepository productRepository = mock(ProductRepository.class);
        ProductVariantRepository variantRepository = mock(ProductVariantRepository.class);
        PaymentRepository paymentRepository = mock(PaymentRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        CartService cartService = mock(CartService.class);

        Product product = new Product();
        ReflectionTestUtils.setField(product, "id", 100L);
        product.setName("Classic Tee");
        product.setPrice(new BigDecimal("999.00"));

        when(productRepository.findById(100L)).thenReturn(Optional.of(product));
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        if (authenticated) {
            when(userRepository.findById(customerA.getId())).thenReturn(Optional.of(customerA));
        }

        return new OrderService(
                orderRepository,
                productRepository,
                variantRepository,
                paymentRepository,
                userRepository,
                cartService
        );
    }

    private CheckoutRequestDto createCheckoutRequest() {
        CheckoutRequestDto.OrderItemRequestDto item = new CheckoutRequestDto.OrderItemRequestDto();
        item.setProductId(100L);
        item.setQuantity(1);

        CheckoutRequestDto request = new CheckoutRequestDto();
        request.setCustomerName("Test Buyer");
        request.setPhoneNumber("9876543210");
        request.setDeliveryAddress("123 Test Street");
        request.setItems(List.of(item));
        return request;
    }
}
