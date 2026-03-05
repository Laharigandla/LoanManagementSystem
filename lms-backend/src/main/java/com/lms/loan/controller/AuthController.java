package com.lms.loan.controller;


import com.lms.loan.dto.request.*;
import com.lms.loan.dto.response.AuthResponse;
import com.lms.loan.dto.response.TwoFactorSetupResponse;
import com.lms.loan.security.service.AuthenticationService;
import com.lms.loan.security.service.TwoFactorAuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private TwoFactorAuthService twoFactorAuthService;

    @Value("${auth.cookie.secure:true}")
    private boolean secureCookie;

    // Register
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request,
                                      HttpServletRequest httpRequest,
                                      HttpServletResponse httpResponse) {
        try {
            AuthResponse response = authenticationService.register(request, httpRequest);

            // Set refresh token as HttpOnly cookie
            setRefreshTokenCookie(httpResponse, response.getRefreshToken());
            response.setRefreshToken(null);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    // Login
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request,
                                   HttpServletRequest httpRequest,
                                   HttpServletResponse httpResponse) {
        try {
            AuthResponse response = authenticationService.login(request, httpRequest);

            // Set refresh token as HttpOnly cookie
            setRefreshTokenCookie(httpResponse, response.getRefreshToken());
            response.setRefreshToken(null);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
    }

    // Refresh token
    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody(required = false) RefreshTokenRequest request,
                                          HttpServletRequest httpRequest,
                                          HttpServletResponse httpResponse) {
        try {
            String refreshToken = extractRefreshToken(request, httpRequest);
            if (!StringUtils.hasText(refreshToken)) {
                Map<String, String> error = new HashMap<>();
                error.put("message", "Refresh token is required");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
            }

            AuthResponse response = authenticationService.refreshAccessToken(refreshToken, httpRequest);
            setRefreshTokenCookie(httpResponse, response.getRefreshToken());
            response.setRefreshToken(null);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
    }

    // Logout
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestBody Map<String, String> request,
                                    HttpServletRequest httpRequest,
                                    HttpServletResponse httpResponse) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String customerId = auth.getName();
            String refreshToken = request != null ? request.get("refreshToken") : null;
            if (!StringUtils.hasText(refreshToken)) {
                refreshToken = extractRefreshToken(null, httpRequest);
            }

            authenticationService.logout(customerId, refreshToken, httpRequest);

            // Clear refresh token cookie
            clearRefreshTokenCookie(httpResponse);

            Map<String, String> response = new HashMap<>();
            response.put("message", "Logged out successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    // Logout from all devices
    @PostMapping("/logout-all")
    public ResponseEntity<?> logoutAllDevices(HttpServletRequest httpRequest,
                                              HttpServletResponse httpResponse) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String customerId = auth.getName();

            authenticationService.logoutAllDevices(customerId, httpRequest);

            // Clear refresh token cookie
            clearRefreshTokenCookie(httpResponse);

            Map<String, String> response = new HashMap<>();
            response.put("message", "Logged out from all devices successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    // Change password
    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                            HttpServletRequest httpRequest) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String customerId = auth.getName();

            authenticationService.changePassword(customerId, request, httpRequest);

            Map<String, String> response = new HashMap<>();
            response.put("message", "Password changed successfully. Please login again.");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    // Setup 2FA
    @PostMapping("/2fa/setup")
    public ResponseEntity<?> setup2FA(HttpServletRequest httpRequest) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String customerId = auth.getName();

            TwoFactorSetupResponse response = twoFactorAuthService.setup2FA(customerId, httpRequest);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    // Verify and enable 2FA
    @PostMapping("/2fa/verify")
    public ResponseEntity<?> verify2FA(@Valid @RequestBody Verify2FARequest request,
                                       HttpServletRequest httpRequest) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String customerId = auth.getName();

            boolean verified = twoFactorAuthService.verifyAndEnable2FA(customerId, request.getTotpCode(), httpRequest);

            Map<String, Object> response = new HashMap<>();
            if (verified) {
                response.put("success", true);
                response.put("message", "Two-factor authentication enabled successfully");
            } else {
                response.put("success", false);
                response.put("message", "Invalid verification code");
            }

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    // Disable 2FA
    @PostMapping("/2fa/disable")
    public ResponseEntity<?> disable2FA(HttpServletRequest httpRequest) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String customerId = auth.getName();

            twoFactorAuthService.disable2FA(customerId, httpRequest);

            Map<String, String> response = new HashMap<>();
            response.put("message", "Two-factor authentication disabled successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    // Helper methods
    private void setRefreshTokenCookie(HttpServletResponse response, String refreshToken) {
        ResponseCookie cookie = ResponseCookie.from("refreshToken", refreshToken)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/")
                .maxAge(30L * 24 * 60 * 60)
                .build();
        response.addHeader("Set-Cookie", cookie.toString());
    }

    private void clearRefreshTokenCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader("Set-Cookie", cookie.toString());
    }

    private String extractRefreshToken(RefreshTokenRequest request, HttpServletRequest httpRequest) {
        if (request != null && StringUtils.hasText(request.getRefreshToken())) {
            return request.getRefreshToken();
        }
        Cookie[] cookies = httpRequest.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if ("refreshToken".equals(cookie.getName()) && StringUtils.hasText(cookie.getValue())) {
                return cookie.getValue();
            }
        }
        return null;
    }

}
