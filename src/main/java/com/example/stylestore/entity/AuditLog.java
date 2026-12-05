package com.example.stylestore.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "action_type", nullable = false, length = 60)
    private String actionType; // LOGIN_ATTEMPT, LOGIN_SUCCESS, LOGIN_FAILURE, ORDER_PLACED, PAYMENT_VERIFIED, SELLER_REGISTERED, ADMIN_ACTION

    @Column(name = "performed_by", length = 120)
    private String performedBy; // email or username or GUEST

    @Column(name = "user_role", length = 40)
    private String userRole; // ROLE_CUSTOMER, ROLE_SELLER, ROLE_ADMIN, ANONYMOUS

    @Column(name = "ip_address", length = 60)
    private String ipAddress;

    @Column(name = "resource_uri", length = 200)
    private String resourceUri;

    @Column(name = "http_method", length = 10)
    private String httpMethod;

    @Column(name = "status_code")
    private Integer statusCode;

    @Column(length = 1000)
    private String details;

    @Column(name = "timestamp", columnDefinition = "DATETIME", nullable = false, updatable = false)
    private LocalDateTime timestamp;

    @PrePersist
    protected void onCreate() {
        this.timestamp = LocalDateTime.now();
    }

    public AuditLog() {}

    public AuditLog(String actionType, String performedBy, String userRole, String ipAddress, String resourceUri, String httpMethod, Integer statusCode, String details) {
        this.actionType = actionType;
        this.performedBy = performedBy;
        this.userRole = userRole;
        this.ipAddress = ipAddress;
        this.resourceUri = resourceUri;
        this.httpMethod = httpMethod;
        this.statusCode = statusCode;
        this.details = details;
        this.timestamp = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }

    public String getPerformedBy() { return performedBy; }
    public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }

    public String getUserRole() { return userRole; }
    public void setUserRole(String userRole) { this.userRole = userRole; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getResourceUri() { return resourceUri; }
    public void setResourceUri(String resourceUri) { this.resourceUri = resourceUri; }

    public String getHttpMethod() { return httpMethod; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }

    public Integer getStatusCode() { return statusCode; }
    public void setStatusCode(Integer statusCode) { this.statusCode = statusCode; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public LocalDateTime getTimestamp() { return timestamp; }
}
