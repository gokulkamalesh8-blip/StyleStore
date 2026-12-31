package com.example.stylestore.service;

import com.example.stylestore.dto.OrderTrackingDto.*;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.User;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.security.AppUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderTrackingService unit tests")
class OrderTrackingServiceTest {

    @Mock CustomerOrderRepository orderRepository;

    @InjectMocks OrderTrackingService orderTrackingService;

    private User owner;
    private User otherUser;
    private User adminUser;
    private CustomerOrder order;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        owner.setEmail("owner@stylestore.com");
        owner.setPassword("hashed");
        owner.setRole("ROLE_CUSTOMER");

        otherUser = new User();
        otherUser.setId(2L);
        otherUser.setEmail("attacker@stylestore.com");
        otherUser.setPassword("hashed");
        otherUser.setRole("ROLE_CUSTOMER");

        adminUser = new User();
        adminUser.setId(99L);
        adminUser.setEmail("admin@stylestore.com");
        adminUser.setPassword("hashed");
        adminUser.setRole("ROLE_ADMIN");

        order = new CustomerOrder();
        ReflectionTestUtils.setField(order, "id", 101L);
        order.setUser(owner);
        order.setCustomerName("Owner");
        order.setStatus("SHIPPED");
        order.setTotalAmount(new BigDecimal("4999.00"));
        ReflectionTestUtils.setField(order, "orderDate", LocalDateTime.now().minusDays(1));
    }

    @Test
    @DisplayName("getTrackingByOrderIdForUser — owner can access tracking with 6 milestones")
    void getTracking_ownerAllowed() {
        when(orderRepository.findById(101L)).thenReturn(Optional.of(order));

        OrderTrackingResponse res = orderTrackingService.getTrackingByOrderIdForUser(101L, new AppUserDetails(owner));

        assertThat(res.orderId()).isEqualTo(101L);
        assertThat(res.milestones()).hasSize(6);
    }

    @Test
    @DisplayName("getTrackingByOrderIdForUser — non-owner customer denied (IDOR protection)")
    void getTracking_nonOwnerDenied() {
        when(orderRepository.findById(101L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderTrackingService.getTrackingByOrderIdForUser(101L, new AppUserDetails(otherUser)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("getTrackingByOrderIdForUser — admin can inspect any order")
    void getTracking_adminAllowed() {
        when(orderRepository.findById(101L)).thenReturn(Optional.of(order));

        OrderTrackingResponse res = orderTrackingService.getTrackingByOrderIdForUser(101L, new AppUserDetails(adminUser));

        assertThat(res.orderId()).isEqualTo(101L);
    }

    @Test
    @DisplayName("searchTracking — owner can find by tracking number when numeric query misses")
    void searchTracking_byTrackingNumber() {
        order.setTrackingNumber("STY-EXP-800101");
        when(orderRepository.findByTrackingNumber("STY-EXP-800101")).thenReturn(Optional.of(order));

        OrderTrackingResponse res = orderTrackingService.searchTracking("sty-exp-800101", new AppUserDetails(owner), null);

        assertThat(res.trackingNumber()).isEqualTo("STY-EXP-800101");
        assertThat(res.recipientPhone()).isNull();
        assertThat(res.deliveryAddress()).isNull();
        assertThat(res.paymentMethod()).isNull();
    }

    @Test
    @DisplayName("searchTracking — unknown query throws ResourceNotFoundException")
    void searchTracking_unknown_throws() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());
        when(orderRepository.findByTrackingNumber("999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderTrackingService.searchTracking("#999", null, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("updateTrackingDetails — marking DELIVERED sets deliveredAt timestamp")
    void updateTracking_deliveredSetsTimestamp() {
        when(orderRepository.findById(101L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateTrackingRequest req = new UpdateTrackingRequest("DELIVERED", "DHL", "TRK123", "Mumbai", "Today");
        OrderTrackingResponse res = orderTrackingService.updateTrackingDetails(101L, req);

        assertThat(res.currentStatus()).isEqualTo("DELIVERED");
        assertThat(res.deliveredAt()).isNotNull();
    }
}
