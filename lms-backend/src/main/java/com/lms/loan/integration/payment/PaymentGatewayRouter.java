package com.lms.loan.integration.payment;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PaymentGatewayRouter {

    private final List<PaymentGateway> gateways;

    @Value("${payment.gateway.provider:mock}")
    private String provider;

    public PaymentGateway resolve() {
        return gateways.stream()
                .filter(gateway -> gateway.provider().equalsIgnoreCase(provider))
                .findFirst()
                .orElseGet(() -> gateways.stream()
                        .filter(gateway -> gateway.provider().equalsIgnoreCase("mock"))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("No payment gateway provider available")));
    }
}
