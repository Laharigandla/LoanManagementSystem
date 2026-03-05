package com.lms.loan.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.lms.loan.security.jwt.JwtAuthenticationEntryPoint;
import com.lms.loan.security.jwt.JwtAuthenticationFilter;
import com.lms.loan.security.service.CustomUserDetailsService;

class SecurityConfigTest {

    @Test
    void beanMethods_createExpectedBeans() {
        SecurityConfig config = new SecurityConfig();
        ReflectionTestUtils.setField(config, "userDetailsService", org.mockito.Mockito.mock(CustomUserDetailsService.class));
        ReflectionTestUtils.setField(config, "jwtAuthenticationEntryPoint", org.mockito.Mockito.mock(JwtAuthenticationEntryPoint.class));
        ReflectionTestUtils.setField(config, "jwtAuthenticationFilter", org.mockito.Mockito.mock(JwtAuthenticationFilter.class));
        ReflectionTestUtils.setField(config, "auditFilter", org.mockito.Mockito.mock(com.lms.loan.filter.AuditFilter.class));
        ReflectionTestUtils.setField(config, "rateLimitFilter", org.mockito.Mockito.mock(com.lms.loan.filter.RateLimitFilter.class));

        PasswordEncoder encoder = config.passwordEncoder();
        DaoAuthenticationProvider provider = config.authenticationProvider();

        assertNotNull(encoder);
        assertNotNull(provider);
        assertTrue(encoder instanceof BCryptPasswordEncoder);
        assertTrue(encoder.matches("Abcd@1234", encoder.encode("Abcd@1234")));
    }
}
