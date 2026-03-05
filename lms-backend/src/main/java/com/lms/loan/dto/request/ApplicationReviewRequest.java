package com.lms.loan.dto.request;

import java.math.BigDecimal;

import com.lms.loan.enum_.ApplicationStatus;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
//resolved1
public class ApplicationReviewRequest {

    @NotNull
    private ApplicationStatus status;

    private String remarks;
    private String rejectionReason;

    private BigDecimal approvedAmount;
    private Integer approvedTenure;
    private BigDecimal approvedInterestRate;
}
