package com.lms.loan.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
//resolved1
public class LoanCreateRequest {

    @NotBlank(message = "Application ID is required")
    private String applicationId;

    //  FIXED: Changed from Long to String
    @NotBlank(message = "Customer ID is required")
    private String customerId; //  Now matches Customer.customerId

    private String customerName;

    @NotNull(message = "Approved amount is required")
    @DecimalMin(value = "10000.00", message = "Minimum loan amount is ₹10,000")
    private BigDecimal approvedAmount;

    @NotNull(message = "Interest rate is required")
    @DecimalMin(value = "1.0", message = "Interest rate must be at least 1%")
    private BigDecimal interestRate;

    @NotNull(message = "Tenure is required")
    @Min(value = 6, message = "Minimum tenure is 6 months")
    private Integer tenureMonths;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    private String accountHolderName;

    private String accountNumber;

    private String ifscCode;

    private String bankName;

    private String branchName;
}
