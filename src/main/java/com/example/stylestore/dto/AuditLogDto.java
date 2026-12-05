package com.example.stylestore.dto;

import java.time.LocalDateTime;

public record AuditLogDto(
        Long id,
        String actionType,
        String performedBy,
        String userRole,
        String ipAddress,
        String resourceUri,
        String httpMethod,
        Integer statusCode,
        String details,
        LocalDateTime timestamp
) {}
