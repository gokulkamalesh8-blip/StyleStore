
package com.example.stylestore.service;

import com.example.stylestore.dto.CheckoutRequestDto;
import com.example.stylestore.dto.OrderResponseDto;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.OrderItem;
import com.example.stylestore.entity.Product;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class OrderService {

    private final CustomerOrderRepository orderRepository;
    private final ProductRepository productRepository;

    public OrderService(
            CustomerOrderRepository orderRepository,
            ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public OrderResponseDto placeOrder(CheckoutRequestDto request) {

        CustomerOrder order = new CustomerOrder();
        order.setCustomerName(request.getCustomerName().trim());
        order.setPhoneNumber(request.getPhoneNumber().trim());
        order.setDeliveryAddress(request.getDeliveryAddress().trim());
        order.setTotalAmount(BigDecimal.ZERO);
        order.setStatus("PLACED");

        BigDecimal total = BigDecimal.ZERO;

        for (CheckoutRequestDto.OrderItemRequestDto requestedItem
                : request.getItems()) {

            Product product = productRepository
                    .findById(requestedItem.getProductId())
                    .filter(Product::isActive)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Active product not found: "
                                            + requestedItem.getProductId()));

            int quantity = requestedItem.getQuantity();

            OrderItem item = new OrderItem();
            item.setCustomerOrder(order);
            item.setProduct(product);
            item.setProductName(product.getName());
            item.setUnitPrice(product.getPrice());
            item.setQuantity(quantity);

            total = total.add(
                    product.getPrice()
                            .multiply(BigDecimal.valueOf(quantity))
            );

            order.getItems().add(item);
        }

        order.setTotalAmount(total);

        CustomerOrder savedOrder = orderRepository.save(order);

        return new OrderResponseDto(
                savedOrder.getId(),
                savedOrder.getCustomerName(),
                savedOrder.getTotalAmount(),
                savedOrder.getStatus(),
                savedOrder.getOrderDate()
        );
    }
}

