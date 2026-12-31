package com.example.stylestore.repository;

import com.example.stylestore.entity.CheckoutIdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CheckoutIdempotencyRepository extends JpaRepository<CheckoutIdempotencyRecord, Long> {
    Optional<CheckoutIdempotencyRecord> findByScopeKeyAndIdempotencyKey(String scopeKey, String idempotencyKey);
}
