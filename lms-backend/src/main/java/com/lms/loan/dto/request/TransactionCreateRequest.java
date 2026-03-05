package com.lms.loan.dto.request;

import java.math.BigDecimal;

import com.lms.loan.enum_.PaymentMode;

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
public class TransactionCreateRequest {

    @NotBlank(message = "Schedule ID is required")
    private String scheduleId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    @NotNull(message = "Payment mode is required")
    private PaymentMode mode;

    private String paymentGatewayReference;
    private String bankReference;
    private String remarks;
}