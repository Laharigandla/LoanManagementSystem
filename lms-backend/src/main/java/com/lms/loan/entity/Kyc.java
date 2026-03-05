package com.lms.loan.entity;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lms.loan.enum_.KycDocumentType;
import com.lms.loan.enum_.KycStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "kyc")
//resolved1
public class Kyc {

    @Id
    private String kycId;

    @NotBlank(message = "Customer ID must not be blank")
    //  One KYC per customer at DB level
    private String customerId; //  String (matches Customer.customerId)

    @NotNull(message = "Document type must not be null")
    private KycDocumentType documentType;

    @NotBlank(message = "Document number must not be blank")
    @Size(min = 4, max = 30, message = "Document number length is invalid")
    private String documentNumber;

    @NotNull(message = "KYC status must not be null")
    @Indexed //  For querying by status
    private KycStatus status;

    private Instant submittedAt;
    private Instant approvedAt;
    private Instant rejectedAt;

    // Active review lock to avoid concurrent decisions.
    private Instant reviewLockedAt;
    private String reviewLockedBy;

    // Re-upload governance.
    @Builder.Default
    private Integer reuploadAttempts = 0;

    @Builder.Default
    private Integer maxReuploadAttempts = 3;

    //  AUDIT FIELDS
    private String createdBy;
    private Instant createdAt;
    private String updatedBy;
    private Instant updatedAt;
}
