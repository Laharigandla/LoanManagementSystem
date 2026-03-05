package com.lms.loan.security.service;


import com.lms.loan.dto.request.LoginRequest;
import com.lms.loan.dto.request.ChangePasswordRequest;
import com.lms.loan.dto.request.RegisterRequest;
import com.lms.loan.dto.response.AuthResponse;
import com.lms.loan.audit.AuditRequestContext;
import com.lms.loan.constant.AuditConstants;
import com.lms.loan.entity.ActiveSession;
import com.lms.loan.entity.Customer;
import com.lms.loan.entity.LoginAttempt;
import com.lms.loan.entity.RefreshToken;
import com.lms.loan.enum_.LoginStatus;
import com.lms.loan.enum_.Role;
import com.lms.loan.enum_.CustomerStatus;
import com.lms.loan.exception.AccountLockedException;
import com.lms.loan.exception.InvalidTokenException;
import com.lms.loan.exception.TwoFactorRequiredException;
import com.lms.loan.repository.ActiveSessionRepository;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.LoginAttemptRepository;
import com.lms.loan.security.jwt.JwtTokenProvider;
import com.lms.loan.service.AuditService;
import com.lms.loan.service.EmailService;
import com.lms.loan.service.SuspiciousActivityService;
import com.lms.loan.util.DeviceInfoUtil;
import com.lms.loan.util.IpAddressUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.Instant;
import java.util.UUID;

@Service
public class AuthenticationService {

    private static final String[] ADMIN_KEY_HEADER_CANDIDATES = {
            "X-Admin-Registration-Key",
            "X-Admin-Security-Key",
            "Admin-Security-Key",
            "Admin Security Key"
    };

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private LoginAttemptRepository loginAttemptRepository;

    @Autowired
    private ActiveSessionRepository activeSessionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private TwoFactorAuthService twoFactorAuthService;

    @Autowired
    private SessionManagementService sessionManagementService;

    @Autowired
    private AccountLockService accountLockService;

    @Autowired
    private SuspiciousActivityService suspiciousActivityService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private IpAddressUtil ipAddressUtil;

    @Autowired
    private DeviceInfoUtil deviceInfoUtil;

    @Value("${security.admin.registration.key:}")
    private String configuredAdminRegistrationKey;

    // Register new customer
    public AuthResponse register(RegisterRequest request, HttpServletRequest httpRequest) {
        // Check if email already exists
        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        Role assignedRole = resolveRequestedRole(request, httpRequest);


        // Create user record (stored in customers collection for now)
        Customer customer = new Customer();
        customer.setCustomerId(generateUserId(assignedRole));
        customer.setName(request.getName());
        customer.setEmail(request.getEmail());
        customer.setPassword(passwordEncoder.encode(request.getPassword()));
        customer.setPhone(request.getPhoneNumber());
        customer.setPhoneNumber(request.getPhoneNumber());
        customer.setAddress(request.getAddress());
        customer.setRole(assignedRole);
        customer.setCreatedAt(Instant.now());
        customer.setStatus(CustomerStatus.ACTIVE);

        Customer savedCustomer = customerRepository.save(customer);

        // Audit log
        auditService.logAction(
                savedCustomer.getCustomerId(),
                assignedRole.name(),
                assignedRole == Role.ADMIN ? "ADMIN_REGISTERED" : "CUSTOMER_REGISTERED",
                AuditConstants.ENTITY_CUSTOMER,
                savedCustomer.getCustomerId(),
                assignedRole == Role.ADMIN ? "New admin registration" : "New customer registration",
                ipAddressUtil.getClientIp(httpRequest),
                deviceInfoUtil.getDeviceInfo(httpRequest),
                AuditRequestContext.getRequestId(),
                AuditRequestContext.getSessionId()
        );

        // Generate tokens
        String accessToken = jwtTokenProvider.generateAccessToken(
                savedCustomer.getCustomerId(),
                savedCustomer.getEmail(),
                savedCustomer.getRole()
        );

        RefreshToken refreshToken = refreshTokenService.createRefreshToken(
                savedCustomer.getCustomerId(),
                ipAddressUtil.getClientIp(httpRequest),
                deviceInfoUtil.getDeviceInfo(httpRequest)
        );

        // Create active session
        createActiveSession(savedCustomer, refreshToken, httpRequest);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getAccessTokenExpiry())
                .customerId(savedCustomer.getCustomerId())
                .email(savedCustomer.getEmail())
                .name(savedCustomer.getName())
                .role(savedCustomer.getRole())
                .requires2FA(false)
                .is2FAEnabled(false)
                .message("Registration successful")
                .build();
    }

    private Role resolveRequestedRole(RegisterRequest request, HttpServletRequest httpRequest) {
        Role requestedRole = request.getRole();
        if (requestedRole == null) {
            return Role.CUSTOMER;
        }

        if (requestedRole == Role.ADMIN) {
            validateAdminRegistrationKey(extractAdminRegistrationKey(httpRequest));
        }

        return requestedRole;
    }

    private void validateAdminRegistrationKey(String providedKey) {
        String expectedKey = sanitizeSecret(configuredAdminRegistrationKey);
        if (!StringUtils.hasText(expectedKey)) {
            throw new RuntimeException("Admin registration is disabled. Set SECURITY_ADMIN_REGISTRATION_KEY.");
        }
        String submittedKey = sanitizeSecret(providedKey);
        if (!StringUtils.hasText(submittedKey)) {
            throw new RuntimeException("adminRegistrationKey is required for ADMIN registration");
        }
        if (!expectedKey.equals(submittedKey)) {
            throw new RuntimeException("Invalid admin registration key");
        }
    }

    private String sanitizeSecret(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String trimmed = value.trim();
        if ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
                || (trimmed.startsWith("'") && trimmed.endsWith("'"))) {
            return trimmed.substring(1, trimmed.length() - 1).trim();
        }
        return trimmed;
    }

    private String extractAdminRegistrationKey(HttpServletRequest httpRequest) {
        for (String headerName : ADMIN_KEY_HEADER_CANDIDATES) {
            String value = httpRequest.getHeader(headerName);
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

    // Login
    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String ipAddress = ipAddressUtil.getClientIp(httpRequest);
        String deviceInfo = deviceInfoUtil.getDeviceInfo(httpRequest);

        // Find customer by email
        Customer customer = customerRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    logFailedLogin(request.getEmail(), null, "User not found", ipAddress, deviceInfo);
                    return new BadCredentialsException("Invalid email or password");
                });

        // Check if account is locked
        if (accountLockService.isAccountLocked(customer)) {
            logFailedLogin(request.getEmail(), customer.getCustomerId(), "Account locked", ipAddress, deviceInfo);
            throw new AccountLockedException("Account is locked due to multiple failed login attempts");
        }

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), customer.getPassword())) {
            boolean justLocked = accountLockService.recordFailedAttempt(customer.getEmail());
            logFailedLogin(request.getEmail(), customer.getCustomerId(), "Invalid password", ipAddress, deviceInfo);
            if (justLocked) {
                throw new AccountLockedException("Account locked for 15 minutes due to multiple failed attempts");
            }
            throw new BadCredentialsException("Invalid email or password");
        }

        // Check for suspicious activity
        if (suspiciousActivityService.isSuspiciousLogin(customer.getCustomerId(), ipAddress)) {
            logSuspiciousLogin(request.getEmail(), customer.getCustomerId(), ipAddress, deviceInfo);
            emailService.sendSecurityAlert(
                    customer.getEmail(),
                    "Suspicious Login Detected",
                    "A login attempt was detected from IP: " + ipAddress + " device: " + deviceInfo
            );
        }

        // Check if 2FA is enabled
        boolean mustUseTwoFactor = customer.isTwoFactorEnabled();
        if (mustUseTwoFactor) {
            if (request.getTotpCode() == null || request.getTotpCode().isEmpty()) {
                throw new TwoFactorRequiredException("Two-factor authentication code required");
            }

            // Verify TOTP code
            if (!twoFactorAuthService.verifyTotp(customer.getCustomerId(), request.getTotpCode())) {
                logFailedLogin(request.getEmail(), customer.getCustomerId(), "Invalid 2FA code", ipAddress, deviceInfo);
                throw new BadCredentialsException("Invalid two-factor authentication code");
            }
        }

        // Reset failed attempts on successful login
        accountLockService.resetFailedAttempts(customer.getEmail());

        // Update last login
        customer.setLastLoginAt(LocalDateTime.now());
        customerRepository.save(customer);

        // Log successful login
        logSuccessfulLogin(request.getEmail(), customer.getCustomerId(), ipAddress, deviceInfo);

        // Audit log
        auditService.logAction(
                customer.getCustomerId(),
                customer.getRole().name(),
                "LOGIN",
                AuditConstants.ENTITY_CUSTOMER,
                customer.getCustomerId(),
                "Successful login",
                ipAddress,
                deviceInfo,
                AuditRequestContext.getRequestId(),
                AuditRequestContext.getSessionId()
        );

        // Generate tokens
        String accessToken = jwtTokenProvider.generateAccessToken(
                customer.getCustomerId(),
                customer.getEmail(),
                customer.getRole()
        );

        RefreshToken refreshToken = refreshTokenService.createRefreshToken(
                customer.getCustomerId(),
                ipAddress,
                deviceInfo
        );

        // Create active session
        sessionManagementService.checkConcurrentSessions(customer.getCustomerId());
        createActiveSession(customer, refreshToken, httpRequest);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getAccessTokenExpiry())
                .customerId(customer.getCustomerId())
                .email(customer.getEmail())
                .name(customer.getName())
                .role(customer.getRole())
                .requires2FA(false)
                .is2FAEnabled(customer.isTwoFactorEnabled())
                .message("Login successful")
                .build();
    }

    // Refresh access token
    public AuthResponse refreshAccessToken(String token, HttpServletRequest httpRequest) {
        RefreshToken refreshToken = refreshTokenService.validateRefreshToken(token);

        Customer customer = customerRepository.findById(refreshToken.getCustomerId())
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        String accessToken = jwtTokenProvider.generateAccessToken(
                customer.getCustomerId(),
                customer.getEmail(),
                customer.getRole()
        );

        RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(
                customer.getCustomerId(),
                ipAddressUtil.getClientIp(httpRequest),
                deviceInfoUtil.getDeviceInfo(httpRequest)
        );
        refreshTokenService.revokeToken(refreshToken.getToken());
        activeSessionRepository.findByRefreshToken(refreshToken.getToken()).ifPresent(session -> {
            session.setActive(false);
            activeSessionRepository.save(session);
        });
        createActiveSession(customer, newRefreshToken, httpRequest);

        // Audit log
        auditService.logAction(
                customer.getCustomerId(),
                customer.getRole().name(),
                "TOKEN_REFRESH",
                AuditConstants.ENTITY_REFRESH_TOKEN,
                refreshToken.getId(),
                "Access token refreshed and refresh token rotated",
                ipAddressUtil.getClientIp(httpRequest),
                deviceInfoUtil.getDeviceInfo(httpRequest),
                AuditRequestContext.getRequestId(),
                AuditRequestContext.getSessionId()
        );

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(newRefreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getAccessTokenExpiry())
                .customerId(customer.getCustomerId())
                .email(customer.getEmail())
                .name(customer.getName())
                .role(customer.getRole())
                .requires2FA(false)
                .is2FAEnabled(customer.isTwoFactorEnabled())
                .message("Token refreshed successfully")
                .build();
    }

    // Logout
    public void logout(String customerId, String refreshToken, HttpServletRequest httpRequest) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        // Revoke refresh token
        refreshTokenService.revokeToken(refreshToken);

        // Deactivate session
        activeSessionRepository.findByRefreshToken(refreshToken)
                .ifPresent(session -> {
                    session.setActive(false);
                    activeSessionRepository.save(session);
                });

        // Audit log
        auditService.logAction(
                customerId,
                AuditConstants.ROLE_CUSTOMER,
                "LOGOUT",
                AuditConstants.ENTITY_CUSTOMER,
                customerId,
                "User logged out",
                ipAddressUtil.getClientIp(httpRequest),
                deviceInfoUtil.getDeviceInfo(httpRequest),
                AuditRequestContext.getRequestId(),
                AuditRequestContext.getSessionId()
        );
    }

    // Logout from all devices
    public void logoutAllDevices(String customerId, HttpServletRequest httpRequest) {
        // Revoke all refresh tokens
        refreshTokenService.revokeAllTokensForCustomer(customerId);

        // Deactivate all sessions
        activeSessionRepository.findByCustomerIdAndActiveTrue(customerId)
                .forEach(session -> {
                    session.setActive(false);
                    activeSessionRepository.save(session);
                });

        // Audit log
        auditService.logAction(
                customerId,
                AuditConstants.ROLE_CUSTOMER,
                "LOGOUT_ALL_DEVICES",
                AuditConstants.ENTITY_CUSTOMER,
                customerId,
                "Logged out from all devices",
                ipAddressUtil.getClientIp(httpRequest),
                deviceInfoUtil.getDeviceInfo(httpRequest),
                AuditRequestContext.getRequestId(),
                AuditRequestContext.getSessionId()
        );
    }

    // Change password
    public void changePassword(String customerId, ChangePasswordRequest request, HttpServletRequest httpRequest) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        // Verify current password
        if (!passwordEncoder.matches(request.getCurrentPassword(), customer.getPassword())) {
            throw new BadCredentialsException("Current password is incorrect");
        }

        // Update password
        customer.setPassword(passwordEncoder.encode(request.getNewPassword()));
        customer.setUpdatedAt(Instant.now());
        customerRepository.save(customer);

        // Revoke all tokens and sessions (force re-login)
        logoutAllDevices(customerId, httpRequest);

        // Audit log
        auditService.logAction(
                customerId,
                customer.getRole().name(),
                "PASSWORD_CHANGED",
                AuditConstants.ENTITY_CUSTOMER,
                customerId,
                "Password changed successfully",
                ipAddressUtil.getClientIp(httpRequest),
                deviceInfoUtil.getDeviceInfo(httpRequest),
                AuditRequestContext.getRequestId(),
                AuditRequestContext.getSessionId()
        );
    }

    // Helper methods
    private void createActiveSession(Customer customer, RefreshToken refreshToken, HttpServletRequest httpRequest) {
        ActiveSession session = ActiveSession.builder()
                .sessionId(UUID.randomUUID().toString())
                .customerId(customer.getCustomerId())
                .refreshToken(refreshToken.getToken())
                .ipAddress(ipAddressUtil.getClientIp(httpRequest))
                .deviceInfo(deviceInfoUtil.getDeviceInfo(httpRequest))
                .location("Unknown") // Implement geolocation if needed
                .loginTime(LocalDateTime.now())
                .lastActivity(LocalDateTime.now())
                .expiresAt(refreshToken.getExpiryDate())
                .active(true)
                .build();

        activeSessionRepository.save(session);
    }

    private void logSuccessfulLogin(String email, String customerId, String ipAddress, String deviceInfo) {
        LoginAttempt attempt = LoginAttempt.builder()
                .email(email)
                .customerId(customerId)
                .ipAddress(ipAddress)
                .deviceInfo(deviceInfo)
                .status(LoginStatus.SUCCESS)
                .attemptTime(LocalDateTime.now())
                .suspicious(false)
                .build();

        loginAttemptRepository.save(attempt);
    }

    private void logFailedLogin(String email, String customerId, String reason, String ipAddress, String deviceInfo) {
        LoginAttempt attempt = LoginAttempt.builder()
                .email(email)
                .customerId(customerId)
                .ipAddress(ipAddress)
                .deviceInfo(deviceInfo)
                .status(LoginStatus.FAILED)
                .failureReason(reason)
                .attemptTime(LocalDateTime.now())
                .suspicious(false)
                .build();

        loginAttemptRepository.save(attempt);
    }

    private void logSuspiciousLogin(String email, String customerId, String ipAddress, String deviceInfo) {
        LoginAttempt attempt = LoginAttempt.builder()
                .email(email)
                .customerId(customerId)
                .ipAddress(ipAddress)
                .deviceInfo(deviceInfo)
                .status(LoginStatus.SUSPICIOUS_ACTIVITY)
                .attemptTime(LocalDateTime.now())
                .suspicious(true)
                .suspiciousReason("Login from unusual location or device")
                .build();

        loginAttemptRepository.save(attempt);
    }

    private String generateUserId(Role role) {
        String prefix = role == Role.ADMIN ? "ADMIN" : "CUST";
        return prefix + System.currentTimeMillis();
    }
}
