package com.example.stylestore.repository;

import com.example.stylestore.entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findByUserIdOrderByOrderDateDesc(Long userId);
    Optional<CustomerOrder> findByIdAndUserId(Long id, Long userId);
    Optional<CustomerOrder> findByTrackingNumber(String trackingNumber);
}
