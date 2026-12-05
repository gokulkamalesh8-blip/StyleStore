package com.example.stylestore.repository;

import com.example.stylestore.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop100ByOrderByTimestampDesc();
    List<AuditLog> findByActionTypeOrderByTimestampDesc(String actionType);
    List<AuditLog> findByPerformedByOrderByTimestampDesc(String performedBy);
}
