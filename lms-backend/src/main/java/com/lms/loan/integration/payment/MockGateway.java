package com.lms.loan.integration.payment;

import org.springframework.stereotype.Component;

@Component
public class MockGateway implements PaymentGateway {

    @Override
    public String provider() {
        return "mock";
    }

    @Override
    public PaymentGatewayResult process(PaymentGatewayRequest request) {
        boolean failRequested = (request.getPaymentGatewayReference() != null &&
                request.getPaymentGatewayReference().toUpperCase().contains("FAIL")) ||
                (request.getBankReference() != null &&
                        request.getBankReference().toUpperCase().contains("FAIL"));

        if (failRequested) {
            return PaymentGatewayResult.builder()
                    .outcome(PaymentGatewayOutcome.FAILED)
                    .gatewayReference(request.getPaymentGatewayReference())
                    .bankReference(request.getBankReference())
                    .failureReason("Gateway rejected payment based on deterministic fail marker")
                    .build();
        }

        return PaymentGatewayResult.builder()
                .outcome(PaymentGatewayOutcome.SUCCESS)
                .gatewayReference(request.getPaymentGatewayReference() != null
                        ? request.getPaymentGatewayReference()
                        : "MOCK-GW-" + request.getTransactionId())
                .bankReference(request.getBankReference() != null
                        ? request.getBankReference()
                        : "MOCK-BANK-" + request.getTransactionId())
                .build();
    }
}
