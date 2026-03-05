package com.lms.loan.dto.request;

import com.lms.loan.enum_.LoanStatus;

import com.lms.loan.enum_.LoanType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
//resolved1
public class LoanStatusUpdateRequest {

    @NotNull
    private LoanStatus status;

    @Getter
    @Setter
    public static class EmiCalculateRequest {

        @NotNull(message = "Loan type is required")
        private LoanType loanType;

        @NotNull(message = "Loan amount is required")
        @DecimalMin(value = "10000.00", message = "Minimum loan amount is ₹10,000")
        private BigDecimal loanAmount;

        @NotNull(message = "Tenure is required")
        @Min(value = 6, message = "Minimum tenure is 6 months")
        private Integer tenureMonths;
    }
}
