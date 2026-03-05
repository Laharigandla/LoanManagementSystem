package com.lms.loan.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutSessionStatusResponse {

    private String sessionId;
    private String status;
    private String paymentStatus;
    private String paymentIntentId;
    private BigDecimal amount;
    private String currency;
    private String customerEmail;
    private String loanId;
    private String scheduleId;
}
