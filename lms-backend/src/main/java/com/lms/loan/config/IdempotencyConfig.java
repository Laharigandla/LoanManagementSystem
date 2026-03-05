package com.lms.loan.config;

import com.lms.loan.filter.IdempotencyFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class IdempotencyConfig {

    private final IdempotencyFilter idempotencyFilter;

    @Bean
    public FilterRegistrationBean<IdempotencyFilter> idempotencyFilterRegistration() {
        FilterRegistrationBean<IdempotencyFilter> registrationBean =
                new FilterRegistrationBean<>();

        registrationBean.setFilter(idempotencyFilter);
        registrationBean.addUrlPatterns(
                "/api/loans/*",
                "/api/transactions/*",
                "/api/kyc/*",
                "/api/applications/*"
        );
        registrationBean.setOrder(1);

        return registrationBean;
    }
}
