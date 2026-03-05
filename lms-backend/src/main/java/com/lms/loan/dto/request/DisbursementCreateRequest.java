package com.lms.loan.dto.request;

import java.math.BigDecimal;

import com.lms.loan.enum_.DisbursementMode;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
//resolved1
public class DisbursementCreateRequest {

    @NotBlank(message = "Loan ID is required")
    private String loanId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "1.0", message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotNull(message = "Disbursement mode is required")
    private DisbursementMode mode;

    // Optional: sourced from sanctioned loan/application during disbursement creation
    private String accountHolderName;

    // Optional: sourced from sanctioned loan/application during disbursement creation
    private String accountNumber;

    // Optional: sourced from sanctioned loan/application during disbursement creation
    private String ifscCode;

    // Optional: sourced from sanctioned loan/application during disbursement creation
    private String bankName;

    private String branchName;

    private String remarks;
}
