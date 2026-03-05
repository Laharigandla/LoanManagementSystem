package com.lms.loan.entity;

import com.lms.loan.enum_.DocumentCategory;
import com.lms.loan.enum_.DocumentStatus;
import com.lms.loan.enum_.DocumentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "documents")
@CompoundIndexes({
        @CompoundIndex(name = "customer_type_idx", def = "{'customerId': 1, 'documentType': 1}"),
        @CompoundIndex(name = "entity_type_idx", def = "{'entityType': 1, 'entityId': 1}"),
        @CompoundIndex(name = "status_date_idx", def = "{'status': 1, 'uploadedAt': -1}")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Documents {

    @Id
    private String documentId;

    // Customer who uploaded
    @Indexed
    private String customerId;

    // Related entity (Application, Loan, KYC, etc.)
    @Indexed
    private String entityType;  // APPLICATION, LOAN, KYC, DISBURSEMENT

    @Indexed
    private String entityId;    // Specific ID of the entity

    // Document classification
    @Indexed
    private DocumentType documentType;

    private DocumentCategory category;

    @Indexed
    private DocumentStatus status;

    // File information
    private String fileName;

    private String originalFileName;

    private String fileExtension;

    private String mimeType;

    private Long fileSize;  // in bytes

    // Storage information (LOCAL ONLY)
    private String storagePath;  // Relative path from base directory

    // Document metadata
    private String description;

    private LocalDate documentDate;  // Date on the document

    private LocalDate expiryDate;    // Expiry date (if applicable)

    // Verification
    private String verifiedBy;

    private Instant verifiedAt;

    private String rejectionReason;

    private String verificationRemarks;

    // Version control
    private Integer version;

    @Builder.Default
    private Boolean isLatest = true;

    private String previousVersionId;

    // Audit fields
    @Indexed
    private Instant uploadedAt;

    private String uploadedBy;

    private Instant updatedAt;

    private String updatedBy;

    // Soft delete
    @Builder.Default
    private Boolean deleted = false;

    private Instant deletedAt;

    private String deletedBy;

    // Security checksum (to verify file integrity)
    private String fileChecksum;  // SHA-256 hash
}