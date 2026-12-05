package com.example.stylestore.service;

import com.example.stylestore.dto.DashboardDtos.CreateReturnRequest;
import com.example.stylestore.dto.DashboardDtos.ReturnRequestDto;
import com.example.stylestore.entity.*;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.OrderItemRepository;
import com.example.stylestore.repository.ReturnRequestRepository;
import com.example.stylestore.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReturnService {

    private final ReturnRequestRepository returnRepository;
    private final CustomerOrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;

    @Value("${app.returns.window-days:30}")
    private int returnWindowDays;

    public ReturnService(
            ReturnRequestRepository returnRepository,
            CustomerOrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            UserRepository userRepository) {
        this.returnRepository = returnRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ReturnRequestDto> getMyReturns(Long userId) {
        return returnRepository.findByUserIdOrderByRequestedAtDesc(userId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public ReturnRequestDto createReturn(Long userId, CreateReturnRequest req) {
        CustomerOrder order = orderRepository.findByIdAndUserId(req.orderId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found or unauthorized"));

        if (!"DELIVERED".equalsIgnoreCase(order.getStatus())) {
            throw new IllegalArgumentException("Only delivered orders are eligible for return or exchange");
        }

        LocalDateTime basisDate = order.getDeliveredAt() != null ? order.getDeliveredAt() : order.getOrderDate();
        if (basisDate.plusDays(returnWindowDays).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Return window of " + returnWindowDays + " days has expired for this order");
        }

        OrderItem item = orderItemRepository.findById(req.orderItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Order item not found"));

        if (!item.getCustomerOrder().getId().equals(order.getId())) {
            throw new IllegalArgumentException("Order item does not belong to the specified order");
        }

        if (req.quantity() == null || req.quantity() <= 0 || req.quantity() > item.getQuantity()) {
            throw new IllegalArgumentException("Return/exchange quantity cannot exceed purchased quantity (" + item.getQuantity() + ")");
        }

        if (returnRepository.existsByOrderItemIdAndStatusNot(item.getId(), "CANCELLED")) {
            throw new IllegalArgumentException("An active return or exchange request already exists for this item");
        }

        User user = userRepository.getReferenceById(userId);

        ReturnRequest returnRequest = new ReturnRequest();
        returnRequest.setOrder(order);
        returnRequest.setOrderItem(item);
        returnRequest.setUser(user);

        String reqType = req.requestType() != null && !req.requestType().isBlank()
                ? req.requestType().trim().toUpperCase()
                : "RETURN";
        returnRequest.setRequestType(reqType);

        returnRequest.setQuantity(req.quantity());
        returnRequest.setReasonCategory(req.reasonCategory() != null ? req.reasonCategory().trim() : "OTHER");
        returnRequest.setReason(req.reason() != null ? req.reason().trim() : "No detailed remarks provided");
        returnRequest.setExchangeSize(req.exchangeSize() != null ? req.exchangeSize().trim() : null);
        returnRequest.setExchangeColor(req.exchangeColor() != null ? req.exchangeColor().trim() : null);
        returnRequest.setPhotoUrl(req.photoUrl() != null ? req.photoUrl().trim() : null);

        // Compute prospective refund amount if it's a return
        if ("RETURN".equalsIgnoreCase(reqType)) {
            BigDecimal unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO;
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(req.quantity()));
            returnRequest.setRefundAmount(lineTotal);
            returnRequest.setRefundStatus("PENDING");
        } else {
            returnRequest.setRefundAmount(BigDecimal.ZERO);
            returnRequest.setRefundStatus("NOT_APPLICABLE");
        }

        returnRequest.setStatus("REQUESTED");

        return mapToDto(returnRepository.save(returnRequest));
    }

    @Transactional
    public ReturnRequestDto cancelReturn(Long userId, Long returnId) {
        ReturnRequest rr = returnRepository.findByIdAndUserId(returnId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Return request not found"));

        if (!"REQUESTED".equalsIgnoreCase(rr.getStatus())) {
            throw new IllegalArgumentException("Cannot cancel request in current status: " + rr.getStatus());
        }

        rr.setStatus("CANCELLED");
        return mapToDto(returnRepository.save(rr));
    }

    // Admin operations
    @Transactional(readOnly = true)
    public List<ReturnRequestDto> getAdminReturns(String status) {
        List<ReturnRequest> list = (status != null && !status.isBlank())
                ? returnRepository.findByStatusOrderByRequestedAtDesc(status.toUpperCase())
                : returnRepository.findAll();
        return list.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional
    public ReturnRequestDto updateReturnStatus(Long returnId, String newStatus, String adminNote, String refundStatus) {
        ReturnRequest rr = returnRepository.findById(returnId)
                .orElseThrow(() -> new ResourceNotFoundException("Return request not found"));

        if (newStatus != null && !newStatus.isBlank()) {
            rr.setStatus(newStatus.toUpperCase());
            // If approved for return, refund moves to pending or processed
            if ("REFUNDED".equalsIgnoreCase(newStatus)) {
                rr.setRefundStatus("PROCESSED");
            } else if ("EXCHANGED".equalsIgnoreCase(newStatus)) {
                rr.setRefundStatus("EXCHANGED");
            } else if ("REJECTED".equalsIgnoreCase(newStatus)) {
                rr.setRefundStatus("REJECTED");
            }
        }

        if (refundStatus != null && !refundStatus.isBlank()) {
            rr.setRefundStatus(refundStatus.toUpperCase());
        }

        if (adminNote != null) {
            rr.setAdminNote(adminNote.trim());
        }
        return mapToDto(returnRepository.save(rr));
    }

    private ReturnRequestDto mapToDto(ReturnRequest rr) {
        Product p = rr.getOrderItem().getProduct();
        String img = p != null ? p.getImageUrl() : null;
        return new ReturnRequestDto(
                rr.getId(),
                rr.getOrder().getId(),
                rr.getOrderItem().getId(),
                rr.getOrderItem().getProductName(),
                img,
                rr.getOrderItem().getSize(),
                rr.getOrderItem().getColor(),
                rr.getRequestType(),
                rr.getQuantity(),
                rr.getReasonCategory(),
                rr.getReason(),
                rr.getExchangeSize(),
                rr.getExchangeColor(),
                rr.getPhotoUrl(),
                rr.getStatus(),
                rr.getRefundStatus(),
                rr.getRefundAmount(),
                rr.getAdminNote(),
                rr.getRequestedAt()
        );
    }
}
