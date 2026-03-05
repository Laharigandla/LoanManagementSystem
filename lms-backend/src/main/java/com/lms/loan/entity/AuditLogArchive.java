package com.lms.loan.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "audit_logs_archive")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogArchive {

    @Id
    private String archiveId;

    private AuditLog auditLog;

    @Indexed
    private Instant archivedAt;

    @Indexed
    private Instant originalTimestamp;

    private String checksum;

    private String previousChecksum;
}
