package com.example.stylestore.repository;

import com.example.stylestore.entity.PaymentEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PaymentEventRepository extends JpaRepository<PaymentEvent, Long> {
    Optional<PaymentEvent> findByEventId(String eventId);
    boolean existsByEventId(String eventId);

    @Modifying
    @Query(
        value = "INSERT IGNORE INTO payment_events (event_id, event_type, payload, processed_at) " +
                "VALUES (:eventId, :eventType, :payload, :processedAt)",
        nativeQuery = true
    )
    int insertIgnore(
        @Param("eventId") String eventId,
        @Param("eventType") String eventType,
        @Param("payload") String payload,
        @Param("processedAt") LocalDateTime processedAt
    );
}
