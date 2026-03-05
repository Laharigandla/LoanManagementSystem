package com.lms.loan.security.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.lms.loan.enum_.Role;

class JwtTokenProviderTest {

    private JwtTokenProvider provider;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider();
        ReflectionTestUtils.setField(provider, "jwtSecret", "01234567890123456789012345678901");
        ReflectionTestUtils.setField(provider, "accessTokenExpiry", 3600000L);
        ReflectionTestUtils.setField(provider, "refreshTokenExpiry", 7200000L);
        ReflectionTestUtils.setField(provider, "issuer", "loan-service-test");
    }

    @Test
    void generateAccessToken_andReadClaims() {
        String token = provider.generateAccessToken("C1", "john@example.com", Role.CUSTOMER);

        assertTrue(provider.validateToken(token));
        assertTrue(provider.isAccessToken(token));
        assertFalse(provider.isRefreshToken(token));
        assertEquals("C1", provider.getCustomerIdFromToken(token));
        assertEquals("john@example.com", provider.getEmailFromToken(token));
        assertEquals("CUSTOMER", provider.getRoleFromToken(token));
    }

    @Test
    void generateRefreshToken_isRefreshToken() {
        String token = provider.generateRefreshToken("C1");

        assertTrue(provider.validateToken(token));
        assertTrue(provider.isRefreshToken(token));
        assertFalse(provider.isAccessToken(token));
    }
}
