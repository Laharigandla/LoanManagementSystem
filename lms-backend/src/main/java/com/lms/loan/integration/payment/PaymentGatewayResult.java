package com.lms.loan.integration.payment;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PaymentGatewayResult {
    PaymentGatewayOutcome outcome;
    String gatewayReference;
    String bankReference;
    String failureReason;
}
