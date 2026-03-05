package com.lms.loan.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "rate.limit")
@Getter
@Setter
public class RateLimitConfig {

    private boolean enabled = true;
    private int loginRequests = 5;
    private int loginDurationMinutes = 1;
    private int apiRequests = 120;
    private int apiDurationMinutes = 1;
}
