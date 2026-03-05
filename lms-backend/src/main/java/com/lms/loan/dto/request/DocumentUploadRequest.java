package com.lms.loan.dto.request;

import com.lms.loan.enum_.DocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentUploadRequest {

    @NotBlank(message = "Customer ID is required")
    private String customerId;

    @NotNull(message = "Document type is required")
    private DocumentType documentType;

    private String entityType;  // APPLICATION, LOAN, KYC

    private String entityId;

    private String description;

    private LocalDate documentDate;

    private LocalDate expiryDate;
}