package com.lms.loan.integration.payment;

import com.lms.loan.enum_.PaymentMode;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class PaymentGatewayRequest {
    String transactionId;
    String idempotencyKey;
    String loanId;
    String scheduleId;
    BigDecimal amount;
    PaymentMode mode;
    String paymentGatewayReference;
    String bankReference;
}
