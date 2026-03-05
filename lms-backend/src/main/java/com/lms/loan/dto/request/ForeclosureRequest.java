package com.lms.loan.dto.request;

import java.math.BigDecimal;

import com.lms.loan.enum_.PaymentMode;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ForeclosureRequest {

    @NotBlank(message = "Loan ID is required")
    private String loanId;

    @NotNull(message = "Foreclosure amount is required")
    @DecimalMin(value = "0.01", message = "Foreclosure amount must be greater than zero")
    private BigDecimal amount;

    @NotNull(message = "Payment mode is required")
    private PaymentMode paymentMode;

    private String remarks;
}
