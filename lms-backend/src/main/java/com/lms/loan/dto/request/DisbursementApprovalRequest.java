package com.lms.loan.dto.request;

import com.lms.loan.enum_.DisbursementStatus;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

//resolved1
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DisbursementApprovalRequest {

    @NotNull(message = "Status is required")
    private DisbursementStatus status; // APPROVED or REJECTED

    private String remarks;

    private String rejectionReason; // Required if status is REJECTED
}