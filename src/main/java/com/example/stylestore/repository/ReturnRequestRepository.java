package com.example.stylestore.repository;

import com.example.stylestore.entity.ReturnRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {
    List<ReturnRequest> findByUserIdOrderByRequestedAtDesc(Long userId);
    List<ReturnRequest> findByStatusOrderByRequestedAtDesc(String status);
    Optional<ReturnRequest> findByIdAndUserId(Long id, Long userId);
    boolean existsByOrderItemIdAndStatusNot(Long orderItemId, String status);
}
