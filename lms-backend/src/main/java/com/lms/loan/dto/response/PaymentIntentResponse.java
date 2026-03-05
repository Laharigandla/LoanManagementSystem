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
public class PaymentIntentResponse {

    private String paymentId;
    private String stripePaymentIntentId;
    private String clientSecret;
    private String stripePublishableKey;
    private BigDecimal amount;
    private Long amountInPaise;
    private String currency;
    private String status;
    private String receipt;
    private String customerEmail;
    private String description;
    private String message;
}
