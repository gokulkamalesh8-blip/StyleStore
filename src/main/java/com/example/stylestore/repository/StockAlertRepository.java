package com.example.stylestore.repository;

import com.example.stylestore.entity.StockAlertSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockAlertRepository extends JpaRepository<StockAlertSubscription, Long> {
    boolean existsByProductIdAndEmailIgnoreCaseAndNotifiedFalse(Long productId, String email);
    List<StockAlertSubscription> findByProductIdAndNotifiedFalse(Long productId);
}
