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
public class PaymentResponse {

    private String paymentId;
    private String stripePaymentIntentId;
    private String status;
    private BigDecimal amount;
    private String currency;
    private String cardBrand;
    private String cardLast4;
    private String receiptUrl;
    private String message;
}
