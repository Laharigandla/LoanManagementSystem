package com.lms.loan.security.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.test.util.ReflectionTestUtils;

import com.lms.loan.entity.RefreshToken;
import com.lms.loan.exception.InvalidTokenException;
import com.lms.loan.repository.RefreshTokenRepository;
import com.lms.loan.security.jwt.JwtTokenProvider;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "refreshTokenExpiry", 7200000L);
    }

    @Test
    void createRefreshToken_success() {
        when(jwtTokenProvider.generateRefreshToken("C1")).thenReturn("R1");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        RefreshToken token = service.createRefreshToken("C1", "127.0.0.1", "Chrome");

        assertEquals("R1", token.getToken());
        assertEquals("C1", token.getCustomerId());
    }

    @Test
    void validateRefreshToken_revoked_throwsException() {
        RefreshToken token = RefreshToken.builder()
                .token("R1")
                .customerId("C1")
                .revoked(true)
                .expiryDate(LocalDateTime.now().plusHours(1))
                .build();

        when(jwtTokenProvider.validateToken("R1")).thenReturn(true);
        when(jwtTokenProvider.isRefreshToken("R1")).thenReturn(true);
        when(refreshTokenRepository.findByToken("R1")).thenReturn(Optional.of(token));

        assertThrows(InvalidTokenException.class, () -> service.validateRefreshToken("R1"));
    }

    @Test
    void revokeAllTokensForCustomer_updatesAll() {
        RefreshToken t1 = RefreshToken.builder().token("R1").customerId("C1").revoked(false).build();
        RefreshToken t2 = RefreshToken.builder().token("R2").customerId("C1").revoked(false).build();
        when(refreshTokenRepository.findByCustomerIdAndRevokedFalse("C1")).thenReturn(List.of(t1, t2));

        service.revokeAllTokensForCustomer("C1");

        verify(refreshTokenRepository).saveAll(org.mockito.ArgumentMatchers.<List<RefreshToken>>any());
    }
}
