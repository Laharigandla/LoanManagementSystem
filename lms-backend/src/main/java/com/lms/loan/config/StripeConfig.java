package com.lms.loan.config;

import com.stripe.Stripe;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class StripeConfig {

    @Value("${stripe.secret-key}")
    private String secretKey;

    @PostConstruct
    public void init() {
        Stripe.apiKey = secretKey;
        if (secretKey != null && secretKey.length() >= 4) {
            log.info("Stripe initialized (key prefix {}****)", secretKey.substring(0, 4));
        } else {
            log.info("Stripe initialized");
        }
    }
}
