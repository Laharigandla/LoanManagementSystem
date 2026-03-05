package com.lms.loan.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "audit_logs_dead_letter")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogDeadLetter {

    @Id
    private String deadLetterId;

    private AuditLog auditLog;

    private String errorMessage;

    @Builder.Default
    private int retryCount = 0;

    @Builder.Default
    private boolean resolved = false;

    @Indexed
    private Instant nextRetryAt;

    @Indexed
    private Instant createdAt;

    private Instant updatedAt;

    private Instant resolvedAt;
}
