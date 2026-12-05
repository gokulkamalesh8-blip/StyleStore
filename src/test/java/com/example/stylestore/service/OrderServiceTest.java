package com.example.stylestore.service;

import com.example.stylestore.dto.CheckoutRequestDto;
import com.example.stylestore.dto.OrderResponseDto;
import com.example.stylestore.entity.*;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService unit tests")
class OrderServiceTest {

    @Mock CustomerOrderRepository orderRepository;
    @Mock ProductRepository productRepository;
    @Mock ProductVariantRepository variantRepository;
    @Mock PaymentRepository paymentRepository;
    @Mock UserRepository userRepository;
    @Mock CartService cartService;

    @InjectMocks OrderService orderService;

    private User customer;
    private CustomerOrder order;
    private Product product;
    private ProductVariant variant;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setId(1L);
        customer.setName("Rahul Singh");
        customer.setEmail("rahul@example.com");
        customer.setRole("ROLE_CUSTOMER");

        variant = new ProductVariant();
        variant.setId(20L);
        variant.setSize("M");
        variant.setColor("Black");
        variant.setStockQuantity(5);

        product = new Product();
        product.setId(10L);
        product.setName("Heritage Blazer");
        product.setPrice(new BigDecimal("12999.00"));
        product.setActive(true);
        product.setVariants(List.of(variant));

        order = new CustomerOrder();
        ReflectionTestUtils.setField(order, "id", 50L);
        order.setUser(customer);
        order.setCustomerName("Rahul Singh");
        order.setStatus("CONFIRMED");
        order.setTotalAmount(new BigDecimal("12999.00"));
    }

    @Test
    @DisplayName("getAllOrders — returns mapped DTOs sorted by date desc")
    void getAllOrders_returnsMappedDtos() {
        when(orderRepository.findAll(any(Sort.class))).thenReturn(List.of(order));

        List<OrderResponseDto> result = orderService.getAllOrders();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(50L);
        assertThat(result.get(0).getStatus()).isEqualTo("CONFIRMED");
    }

    @Test
    @DisplayName("updateOrderStatus — normalizes status to uppercase and sets deliveredAt when DELIVERED")
    void updateOrderStatus_deliveredSetsTimestamp() {
        when(orderRepository.findById(50L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponseDto result = orderService.updateOrderStatus(50L, "delivered");

        ArgumentCaptor<CustomerOrder> captor = ArgumentCaptor.forClass(CustomerOrder.class);
        verify(orderRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo("DELIVERED");
        assertThat(captor.getValue().getDeliveredAt()).isNotNull();
        assertThat(result.getStatus()).isEqualTo("DELIVERED");
    }

    @Test
    @DisplayName("updateOrderStatus — order not found throws ResourceNotFoundException")
    void updateOrderStatus_notFound_throws() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.updateOrderStatus(999L, "SHIPPED"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("placeOrder — computes server-side total, decrements variant stock atomically, saves Payment and clears cart")
    void placeOrder_validOrder_succeedsAtomically() {
        CheckoutRequestDto.OrderItemRequestDto itemReq = new CheckoutRequestDto.OrderItemRequestDto();
        itemReq.setProductId(10L);
        itemReq.setSize("M");
        itemReq.setColor("Black");
        itemReq.setQuantity(2);

        CheckoutRequestDto req = new CheckoutRequestDto();
        req.setCustomerName("Rahul Singh");
        req.setPhoneNumber("9876543210");
        req.setDeliveryAddress("12 MG Road, Bengaluru");
        req.setItems(List.of(itemReq));

        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(variantRepository.findByProductIdAndSizeIgnoreCaseAndColorIgnoreCase(10L, "M", "Black"))
                .thenReturn(Optional.of(variant));
        when(variantRepository.decrementStockIfAvailable(10L, "M", "Black", 2)).thenReturn(1);
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(inv -> {
            CustomerOrder saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 50L);
            return saved;
        });

        OrderResponseDto response = orderService.placeOrder(req, 1L);

        assertThat(response.getId()).isEqualTo(50L);
        assertThat(response.getTotalAmount()).isEqualByComparingTo(new BigDecimal("25998.00"));
        assertThat(response.getStatus()).isEqualTo("PLACED");

        verify(variantRepository).decrementStockIfAvailable(10L, "M", "Black", 2);
        verify(paymentRepository).save(any(Payment.class));
        verify(cartService).clear(1L);
    }

    @Test
    @DisplayName("placeOrder — atomic stock update returns 0 throws IllegalStateException and saves no order/payment")
    void placeOrder_insufficientStock_throwsAndRollsBack() {
        CheckoutRequestDto.OrderItemRequestDto itemReq = new CheckoutRequestDto.OrderItemRequestDto();
        itemReq.setProductId(10L);
        itemReq.setSize("M");
        itemReq.setColor("Black");
        itemReq.setQuantity(10);

        CheckoutRequestDto req = new CheckoutRequestDto();
        req.setCustomerName("Rahul Singh");
        req.setPhoneNumber("9876543210");
        req.setDeliveryAddress("12 MG Road, Bengaluru");
        req.setItems(List.of(itemReq));

        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(variantRepository.findByProductIdAndSizeIgnoreCaseAndColorIgnoreCase(10L, "M", "Black"))
                .thenReturn(Optional.of(variant));
        when(variantRepository.decrementStockIfAvailable(10L, "M", "Black", 10)).thenReturn(0);

        assertThatThrownBy(() -> orderService.placeOrder(req, 1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock");

        verify(orderRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    @DisplayName("placeOrder — inactive product throws ResourceNotFoundException")
    void placeOrder_inactiveProduct_throws() {
        product.setActive(false);
        CheckoutRequestDto.OrderItemRequestDto itemReq = new CheckoutRequestDto.OrderItemRequestDto();
        itemReq.setProductId(10L);
        itemReq.setQuantity(1);

        CheckoutRequestDto req = new CheckoutRequestDto();
        req.setCustomerName("Guest");
        req.setPhoneNumber("9876543210");
        req.setDeliveryAddress("Delhi");
        req.setItems(List.of(itemReq));

        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> orderService.placeOrder(req, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
