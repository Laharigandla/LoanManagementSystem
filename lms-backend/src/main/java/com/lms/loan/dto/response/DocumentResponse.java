package com.lms.loan.dto.response;

import com.lms.loan.enum_.DocumentCategory;
import com.lms.loan.enum_.DocumentStatus;
import com.lms.loan.enum_.DocumentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentResponse {

    private String documentId;
    private String customerId;
    private String entityType;
    private String entityId;
    private DocumentType documentType;
    private DocumentCategory category;
    private DocumentStatus status;
    private String fileName;
    private String originalFileName;
    private String fileExtension;
    private String mimeType;
    private Long fileSize;
    private String fileSizeFormatted;  // Human-readable size
    private String description;
    private LocalDate documentDate;
    private LocalDate expiryDate;
    private String verifiedBy;
    private Instant verifiedAt;
    private String rejectionReason;
    private String verificationRemarks;
    private Integer version;
    private Boolean isLatest;
    private Instant uploadedAt;
    private String uploadedBy;
}