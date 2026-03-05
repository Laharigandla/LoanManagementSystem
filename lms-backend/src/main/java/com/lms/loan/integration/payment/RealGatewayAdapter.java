package com.lms.loan.integration.payment;

import org.springframework.stereotype.Component;

@Component
public class RealGatewayAdapter implements PaymentGateway {

    @Override
    public String provider() {
        return "real";
    }

    @Override
    public PaymentGatewayResult process(PaymentGatewayRequest request) {
        // Production adapter placeholder for Razorpay/Stripe/UPI SDK integration.
        // Until SDK wiring is provided, deterministic failure prevents false positives.
        return PaymentGatewayResult.builder()
                .outcome(PaymentGatewayOutcome.FAILED)
                .gatewayReference(request.getPaymentGatewayReference())
                .bankReference(request.getBankReference())
                .failureReason("Real gateway adapter not configured. Switch provider to 'mock' for test runs.")
                .build();
    }
}
