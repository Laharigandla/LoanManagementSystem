package com.lms.loan.security.service;


import com.lms.loan.entity.RefreshToken;
import com.lms.loan.exception.InvalidTokenException;
import com.lms.loan.repository.RefreshTokenRepository;
import com.lms.loan.security.jwt.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RefreshTokenService {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Value("${jwt.refresh-token-expiry}")
    private long refreshTokenExpiry;

    // Create refresh token
    public RefreshToken createRefreshToken(String customerId, String ipAddress, String deviceInfo) {
        String tokenString = jwtTokenProvider.generateRefreshToken(customerId);

        RefreshToken refreshToken = RefreshToken.builder()
                .token(tokenString)
                .customerId(customerId)
                .expiryDate(LocalDateTime.now().plusSeconds(refreshTokenExpiry / 1000))
                .createdAt(LocalDateTime.now())
                .ipAddress(ipAddress)
                .deviceInfo(deviceInfo)
                .revoked(false)
                .build();

        return refreshTokenRepository.save(refreshToken);
    }

    // Validate refresh token
    public RefreshToken validateRefreshToken(String token) {
        if (!jwtTokenProvider.validateToken(token) || !jwtTokenProvider.isRefreshToken(token)) {
            throw new InvalidTokenException("Invalid refresh token");
        }

        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        if (refreshToken.isRevoked()) {
            throw new InvalidTokenException("Refresh token has been revoked");
        }

        if (refreshToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new InvalidTokenException("Refresh token has expired");
        }

        return refreshToken;
    }

    // Revoke token
    public void revokeToken(String token) {
        refreshTokenRepository.findByToken(token).ifPresent(refreshToken -> {
            refreshToken.setRevoked(true);
            refreshToken.setRevokedAt(LocalDateTime.now());
            refreshTokenRepository.save(refreshToken);
        });
    }

    // Revoke all tokens for customer
    public void revokeAllTokensForCustomer(String customerId) {
        List<RefreshToken> tokens = refreshTokenRepository.findByCustomerIdAndRevokedFalse(customerId);
        tokens.forEach(token -> {
            token.setRevoked(true);
            token.setRevokedAt(LocalDateTime.now());
        });
        refreshTokenRepository.saveAll(tokens);
    }

    // Delete expired tokens (cleanup job)
    public void deleteExpiredTokens() {
        refreshTokenRepository.deleteByExpiryDateBefore(LocalDateTime.now());
    }
}
