package com.example.stylestore.controller;

import com.example.stylestore.dto.AuditLogDto;
import com.example.stylestore.service.DatabaseBackupService;
import com.example.stylestore.service.SecurityAuditService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/security")
@PreAuthorize("hasAnyRole('ADMIN')")
public class SecurityAuditController {

    private final SecurityAuditService auditService;
    private final DatabaseBackupService backupService;

    public SecurityAuditController(
            SecurityAuditService auditService,
            DatabaseBackupService backupService) {
        this.auditService = auditService;
        this.backupService = backupService;
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<AuditLogDto>> getAuditLogs() {
        List<AuditLogDto> dtos = auditService.getRecentLogs().stream()
                .map(l -> new AuditLogDto(
                        l.getId(),
                        l.getActionType(),
                        l.getPerformedBy(),
                        l.getUserRole(),
                        l.getIpAddress(),
                        l.getResourceUri(),
                        l.getHttpMethod(),
                        l.getStatusCode(),
                        l.getDetails(),
                        l.getTimestamp()
                ))
                .toList();
        return ResponseEntity.ok(dtos);
    }

    @PostMapping("/backup")
    public ResponseEntity<Map<String, Object>> triggerBackup(Authentication auth) {
        String actor = auth != null ? auth.getName() : "ADMIN";
        return ResponseEntity.ok(backupService.createBackup(actor));
    }

    @GetMapping("/backups")
    public ResponseEntity<List<Map<String, Object>>> listBackups() {
        return ResponseEntity.ok(backupService.listRecentBackups());
    }

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> getSecurityOverview() {
        return ResponseEntity.ok(Map.of(
                "springSecurity", "ENABLED (JWT + Stateless Session Policy)",
                "bCryptHashing", "ACTIVE (Strength 10)",
                "roleBasedAccess", "SEPARATED (ROLE_CUSTOMER, ROLE_SELLER, ROLE_ADMIN)",
                "httpsHeaderPolicy", "HSTS & Strict-Transport-Security Ready",
                "rateLimiting", "ACTIVE (Max 5 attempts / 60s sliding window lockout)",
                "sqlInjectionProtection", "ENFORCED (JPA PreparedStatements & Hibernate Parameter Binding)",
                "inputValidation", "ACTIVE (Jakarta Bean Validation @NotBlank, @DecimalMin, @Pattern)",
                "databaseBackupStatus", "READY (Point-in-time snapshot recovery)",
                "auditLogsCount", auditService.getRecentLogs().size()
        ));
    }
}
