package com.lms.loan.dto.response;

import java.time.Instant;

import com.lms.loan.enum_.KycDocumentType;
import com.lms.loan.enum_.KycStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
//resolved1
public class KycResponse {

    private String kycId;
    private String customerId;
    private String customerName;
    private KycDocumentType documentType;
    private String documentNumber;
    private KycStatus status;
    private Instant submittedAt;
    private Instant approvedAt;
    private Instant rejectedAt;
    private Instant reviewLockedAt;
    private String reviewLockedBy;
    private Integer reuploadAttempts;
    private Integer maxReuploadAttempts;
    private Instant createdAt;
    private Instant updatedAt;
}
