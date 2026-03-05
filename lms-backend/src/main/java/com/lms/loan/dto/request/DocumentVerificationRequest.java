package com.lms.loan.dto.request;

import com.lms.loan.enum_.DocumentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentVerificationRequest {

    @NotNull(message = "Status is required")
    private DocumentStatus status;  // VERIFIED or REJECTED

    private String remarks;

    private String rejectionReason;
}