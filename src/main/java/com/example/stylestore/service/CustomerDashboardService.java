package com.example.stylestore.service;

import com.example.stylestore.dto.AddressDto;
import com.example.stylestore.dto.AuthDtos.ChangePasswordRequest;
import com.example.stylestore.dto.AuthDtos.UpdateProfileRequest;
import com.example.stylestore.dto.DashboardDtos.*;
import com.example.stylestore.entity.*;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CustomerDashboardService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final CustomerOrderRepository orderRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final ReviewRepository reviewRepository;
    private final AuthService authService;

    @Value("${app.returns.window-days:30}")
    private int returnWindowDays;

    public CustomerDashboardService(
            UserRepository userRepository,
            AddressRepository addressRepository,
            CustomerOrderRepository orderRepository,
            ReturnRequestRepository returnRequestRepository,
            ReviewRepository reviewRepository,
            AuthService authService) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.orderRepository = orderRepository;
        this.returnRequestRepository = returnRequestRepository;
        this.reviewRepository = reviewRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public User getProfile(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional
    public User updateProfile(Long userId, UpdateProfileRequest req) {
        User user = getProfile(userId);
        user.setName(req.name().trim());
        if (req.phone() != null) {
            user.setPhone(req.phone().trim());
        }
        return userRepository.save(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        authService.changePassword(userId, req);
    }

    // Address management
    @Transactional(readOnly = true)
    public List<AddressDto> getAddresses(Long userId) {
        return addressRepository.findByUserId(userId).stream()
                .map(this::mapAddressToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public AddressDto addAddress(Long userId, AddressDto dto) {
        User user = getProfile(userId);
        Address address = new Address();
        address.setUser(user);
        copyAddressFields(dto, address);

        if (dto.isDefault() || addressRepository.findByUserId(userId).isEmpty()) {
            address.setDefault(true);
            clearOtherDefaults(userId, null);
        }

        return mapAddressToDto(addressRepository.save(address));
    }

    @Transactional
    public AddressDto updateAddress(Long userId, Long addressId, AddressDto dto) {
        Address address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        copyAddressFields(dto, address);

        if (dto.isDefault()) {
            address.setDefault(true);
            clearOtherDefaults(userId, address.getId());
        }

        return mapAddressToDto(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        Address address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        addressRepository.delete(address);
    }

    @Transactional
    public void setDefaultAddress(Long userId, Long addressId) {
        Address address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        clearOtherDefaults(userId, addressId);
        address.setDefault(true);
        addressRepository.save(address);
    }

    // Customer orders
    @Transactional(readOnly = true)
    public List<CustomerOrderSummaryDto> getCustomerOrders(Long userId) {
        List<CustomerOrder> orders = orderRepository.findByUserIdOrderByOrderDateDesc(userId);
        return orders.stream()
                .map(o -> mapOrderToDto(o, userId))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CustomerOrderSummaryDto getCustomerOrder(Long userId, Long orderId) {
        CustomerOrder order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        return mapOrderToDto(order, userId);
    }

    private CustomerOrderSummaryDto mapOrderToDto(CustomerOrder o, Long userId) {
        boolean isDelivered = "DELIVERED".equalsIgnoreCase(o.getStatus());
        LocalDateTime basisDate = o.getDeliveredAt() != null ? o.getDeliveredAt() : o.getOrderDate();
        boolean windowOpen = isDelivered && basisDate != null &&
                basisDate.plusDays(returnWindowDays).isAfter(LocalDateTime.now());

        List<CustomerOrderItemDto> items = o.getItems().stream().map(item -> {
            boolean hasReturn = returnRequestRepository.existsByOrderItemIdAndStatusNot(item.getId(), "CANCELLED");
            boolean hasReview = item.getProduct() != null && reviewRepository.existsByUserIdAndProductId(userId, item.getProduct().getId());
            BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));

            String img = item.getProduct() != null ? item.getProduct().getImageUrl() : null;
            Long prodId = item.getProduct() != null ? item.getProduct().getId() : null;

            return new CustomerOrderItemDto(
                    item.getId(),
                    prodId,
                    item.getProductName(),
                    img,
                    item.getSize(),
                    item.getColor(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    lineTotal,
                    hasReturn,
                    hasReview
            );
        }).collect(Collectors.toList());

        String primaryName = items.isEmpty() ? "StyleStore Creation" : items.get(0).productName();
        String primaryImg = items.isEmpty() ? null : items.get(0).imageUrl();
        int count = items.stream().mapToInt(CustomerOrderItemDto::quantity).sum();

        return new CustomerOrderSummaryDto(
                o.getId(),
                "ORD-" + o.getId(),
                o.getStatus(),
                o.getPaymentStatus() != null ? o.getPaymentStatus() : "PENDING",
                o.getPaymentMethod() != null ? o.getPaymentMethod() : "COD",
                o.getTotalAmount(),
                o.getOrderDate(),
                o.getDeliveredAt(),
                count,
                primaryName,
                primaryImg,
                items,
                o.getCustomerName(),
                o.getPhoneNumber(),
                o.getDeliveryAddress(),
                windowOpen,
                o.getTrackingNumber() != null ? o.getTrackingNumber() : "STY-EXP-" + (800000 + o.getId()),
                o.getCourierPartner() != null ? o.getCourierPartner() : "BlueDart Luxury Air Express",
                o.getCurrentLocation() != null ? o.getCurrentLocation() : "Atelier Sorting Facility, Mumbai",
                o.getEstimatedDelivery() != null ? o.getEstimatedDelivery() : "Expected within 3-4 Business Days"
        );
    }

    private void clearOtherDefaults(Long userId, Long keepId) {
        List<Address> addresses = addressRepository.findByUserId(userId);
        for (Address a : addresses) {
            if (keepId == null || !a.getId().equals(keepId)) {
                a.setDefault(false);
                addressRepository.save(a);
            }
        }
    }

    private AddressDto mapAddressToDto(Address a) {
        return new AddressDto(
                a.getId(),
                a.getFullName(),
                a.getPhone(),
                a.getStreetAddress(),
                a.getCity(),
                a.getState(),
                a.getPostalCode(),
                a.getCountry(),
                a.isDefault()
        );
    }

    private void copyAddressFields(AddressDto dto, Address a) {
        a.setFullName(dto.fullName().trim());
        a.setPhone(dto.phone().trim());
        a.setStreetAddress(dto.streetAddress().trim());
        a.setCity(dto.city().trim());
        a.setState(dto.state().trim());
        a.setPostalCode(dto.postalCode().trim());
        if (dto.country() != null && !dto.country().isBlank()) {
            a.setCountry(dto.country().trim());
        }
    }

    /**
     * DPDP Act 2023 Right to Erasure: deletes saved addresses and anonymizes personal PII
     * while retaining anonymized statutory GST order records.
     */
    @Transactional
    public void deleteAccountAndErasePii(Long userId) {
        User user = getProfile(userId);
        List<Address> addresses = addressRepository.findByUserId(userId);
        addressRepository.deleteAll(addresses);

        List<CustomerOrder> orders = orderRepository.findByUserIdOrderByOrderDateDesc(userId);
        for (CustomerOrder order : orders) {
            order.setCustomerName("Deleted Patron");
            order.setPhoneNumber("0000000000");
            order.setDeliveryAddress("Anonymized per DPDP erasure request");
            order.setGuestEmail(null);
            orderRepository.save(order);
        }

        user.setName("Deleted User");
        user.setEmail("deleted-" + userId + "-" + System.currentTimeMillis() + "@erased.local");
        user.setPhone(null);
        user.setPassword("ERASED_" + java.util.UUID.randomUUID());
        user.setVerified(false);
        userRepository.save(user);
    }
}
