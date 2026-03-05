package com.lms.loan.integration.payment;

public interface PaymentGateway {
    String provider();
    PaymentGatewayResult process(PaymentGatewayRequest request);
}
