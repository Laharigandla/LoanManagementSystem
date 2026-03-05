package com.lms.loan.entity;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Comprehensive audit log for tracking all changes in the system
 * Every state change, status update, and critical operation is logged here
 */
@Document(collection = "audit_logs")
@CompoundIndexes({
        @CompoundIndex(name = "entity_ref_idx", def = "{'entityType': 1, 'entityId': 1, 'timestamp': -1}"),
        @CompoundIndex(name = "user_action_idx", def = "{'performedBy': 1, 'action': 1, 'timestamp': -1}")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    private String auditId;

    // Entity information
    @Indexed
    private String entityType; // APPLICATION, LOAN, DISBURSEMENT, TRANSACTION, etc.

    @Indexed
    private String entityId; // The ID of the entity that was changed

    // Action details
    @Indexed
    private String action; // CREATED, UPDATED, APPROVED, REJECTED, DISBURSED, etc.

    private String actionDescription; // Human-readable description

    // User information
    @Indexed
    private String performedBy; // Username/ID of who performed the action

    @Indexed
    private String performedByRole; // CUSTOMER, ADMIN, MANAGER, SYSTEM

    // State change tracking
    private String previousState; // JSON or simple string

    private String newState; // JSON or simple string

    private String fieldChanges; // JSON of what fields changed

    // Additional context
    private String remarks;

    private String ipAddress;

    private String userAgent;

    // Timestamp
    @Indexed
    private Instant timestamp;

    // Related entities (for cross-reference)
    @Indexed
    private String customerId;

    @Indexed
    private String applicationId;

    @Indexed
    private String loanId;

    @Indexed
    private String disbursementId;

    @Indexed
    private String transactionId;

    // Request metadata
    @Indexed
    private String requestId; // For tracking entire request flow

    @Indexed
    private String sessionId; // For tracking user session
}
