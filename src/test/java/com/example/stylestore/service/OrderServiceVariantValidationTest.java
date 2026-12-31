package com.example.stylestore.service;

import com.example.stylestore.dto.CheckoutRequestDto;
import com.example.stylestore.dto.OrderResponseDto;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.ProductVariant;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.PaymentRepository;
import com.example.stylestore.repository.ProductRepository;
import com.example.stylestore.repository.ProductVariantRepository;
import com.example.stylestore.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService — F-07B Strict Product Variant Validation & Stock Enforcement")
class OrderServiceVariantValidationTest {

    @Mock private CustomerOrderRepository orderRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ProductVariantRepository variantRepository;
    @Mock private UserRepository userRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private CartService cartService;
    @Mock private CouponService couponService;
    @Mock private EmailService emailService;

    @InjectMocks
    private OrderService orderService;

    private Product variantProduct;
    private ProductVariant blackMedium;

    @BeforeEach
    void setUp() {
        variantProduct = new Product();
        ReflectionTestUtils.setField(variantProduct, "id", 10L);
        variantProduct.setName("Cashmere Trench");
        variantProduct.setPrice(new BigDecimal("4999.00"));
        variantProduct.setActive(true);

        blackMedium = new ProductVariant();
        ReflectionTestUtils.setField(blackMedium, "id", 100L);
        blackMedium.setProduct(variantProduct);
        blackMedium.setSize("M");
        blackMedium.setColor("Black");
        blackMedium.setStockQuantity(5);
    }

    @Test
    @DisplayName("Valid variant checkout decrements stock and saves order")
    void validVariantCheckout_succeeds() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(variantProduct));
        when(variantRepository.findByProductId(10L)).thenReturn(List.of(blackMedium));
        when(variantRepository.decrementStockIfAvailable(10L, "M", "Black", 2)).thenReturn(1);
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(inv -> {
            CustomerOrder o = inv.getArgument(0);
            ReflectionTestUtils.setField(o, "id", 1L);
            return o;
        });

        OrderResponseDto res = orderService.placeOrder(buildRequest(10L, "M", "Black", 2), null);

        assertThat(res.getOrderId()).isEqualTo(1L);
        assertThat(res.getTotalAmount()).isEqualByComparingTo("9998.00");
        verify(variantRepository).decrementStockIfAvailable(10L, "M", "Black", 2);
        verify(orderRepository).save(any(CustomerOrder.class));
    }

    @Test
    @DisplayName("Missing size is rejected for variant product without saving order")
    void missingSize_rejected() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(variantProduct));
        when(variantRepository.findByProductId(10L)).thenReturn(List.of(blackMedium));

        assertThatThrownBy(() -> orderService.placeOrder(buildRequest(10L, null, "Black", 1), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Size and color are required");

        verify(orderRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Missing color is rejected for variant product without saving order")
    void missingColor_rejected() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(variantProduct));
        when(variantRepository.findByProductId(10L)).thenReturn(List.of(blackMedium));

        assertThatThrownBy(() -> orderService.placeOrder(buildRequest(10L, "M", " ", 1), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Size and color are required");

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Invalid size/color combination or variant from another product is rejected")
    void invalidVariantCombination_rejected() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(variantProduct));
        when(variantRepository.findByProductId(10L)).thenReturn(List.of(blackMedium));

        assertThatThrownBy(() -> orderService.placeOrder(buildRequest(10L, "XL", "Red", 1), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid size/color combination");

        verify(variantRepository, never()).decrementStockIfAvailable(any(), any(), any(), any(Integer.class));
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Insufficient stock is rejected and rolls back order/payment save")
    void insufficientStock_rejected() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(variantProduct));
        when(variantRepository.findByProductId(10L)).thenReturn(List.of(blackMedium));
        when(variantRepository.decrementStockIfAvailable(10L, "M", "Black", 10)).thenReturn(0);

        assertThatThrownBy(() -> orderService.placeOrder(buildRequest(10L, "M", "Black", 10), null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock");

        verify(orderRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Non-variant product checkout succeeds without variant requirement")
    void nonVariantProductCheckout_succeeds() {
        Product accessory = new Product();
        ReflectionTestUtils.setField(accessory, "id", 20L);
        accessory.setName("Silk Pocket Square");
        accessory.setPrice(new BigDecimal("999.00"));
        accessory.setActive(true);

        when(productRepository.findById(20L)).thenReturn(Optional.of(accessory));
        when(variantRepository.findByProductId(20L)).thenReturn(List.of());
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(inv -> {
            CustomerOrder o = inv.getArgument(0);
            ReflectionTestUtils.setField(o, "id", 2L);
            return o;
        });

        OrderResponseDto res = orderService.placeOrder(buildRequest(20L, null, null, 1), null);

        assertThat(res.getOrderId()).isEqualTo(2L);
        verify(variantRepository, never()).decrementStockIfAvailable(any(), any(), any(), any(Integer.class));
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
