package com.lms.loan.security.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.lms.loan.dto.request.LoginRequest;
import com.lms.loan.dto.request.RegisterRequest;
import com.lms.loan.dto.response.AuthResponse;
import com.lms.loan.entity.Customer;
import com.lms.loan.entity.RefreshToken;
import com.lms.loan.enum_.CustomerStatus;
import com.lms.loan.enum_.Role;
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

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private LoginAttemptRepository loginAttemptRepository;
    @Mock
    private ActiveSessionRepository activeSessionRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private TwoFactorAuthService twoFactorAuthService;
    @Mock
    private SessionManagementService sessionManagementService;
    @Mock
    private AccountLockService accountLockService;
    @Mock
    private SuspiciousActivityService suspiciousActivityService;
    @Mock
    private EmailService emailService;
    @Mock
    private AuditService auditService;
    @Mock
    private IpAddressUtil ipAddressUtil;
    @Mock
    private DeviceInfoUtil deviceInfoUtil;

    @InjectMocks
    private AuthenticationService service;

    @Test
    void register_customerSuccess_returnsTokens() {
        RegisterRequest request = new RegisterRequest();
        request.setName("John");
        request.setEmail("john@example.com");
        request.setPassword("Abcd@1234");
        request.setPhoneNumber("9876543210");
        request.setAddress("Pune");
        request.setRole(Role.CUSTOMER);

        when(customerRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Abcd@1234")).thenReturn("ENC");
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setStatus(CustomerStatus.ACTIVE);
            return c;
        });
        when(jwtTokenProvider.generateAccessToken(any(), eq("john@example.com"), eq(Role.CUSTOMER))).thenReturn("AT1");
        when(jwtTokenProvider.getAccessTokenExpiry()).thenReturn(3600L);
        when(ipAddressUtil.getClientIp(any())).thenReturn("127.0.0.1");
        when(deviceInfoUtil.getDeviceInfo(any())).thenReturn("Chrome");
        when(refreshTokenService.createRefreshToken(any(), any(), any()))
                .thenReturn(RefreshToken.builder().token("RT1").expiryDate(LocalDateTime.now().plusDays(1)).build());

        AuthResponse response = service.register(request, new MockHttpServletRequest());

        assertEquals("AT1", response.getAccessToken());
        assertEquals("RT1", response.getRefreshToken());
        assertEquals(Role.CUSTOMER, response.getRole());
    }

    @Test
    void login_invalidPassword_throwsBadCredentials() {
        LoginRequest request = new LoginRequest("john@example.com", "wrong", null);
        Customer customer = Customer.builder()
                .customerId("C1")
                .email("john@example.com")
                .password("ENC")
                .role(Role.CUSTOMER)
                .build();

        when(ipAddressUtil.getClientIp(any())).thenReturn("127.0.0.1");
        when(deviceInfoUtil.getDeviceInfo(any())).thenReturn("Chrome");
        when(customerRepository.findByEmail("john@example.com")).thenReturn(Optional.of(customer));
        when(accountLockService.isAccountLocked(customer)).thenReturn(false);
        when(passwordEncoder.matches("wrong", "ENC")).thenReturn(false);
        when(accountLockService.recordFailedAttempt("john@example.com")).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> service.login(request, new MockHttpServletRequest()));
        verify(loginAttemptRepository).save(any());
    }

    @Test
    void login_twoFactorEnabledWithoutCode_throwsException() {
        LoginRequest request = new LoginRequest("john@example.com", "pass", null);
        Customer customer = Customer.builder()
                .customerId("C1")
                .email("john@example.com")
                .password("ENC")
                .twoFactorEnabled(true)
                .role(Role.CUSTOMER)
                .build();

        when(ipAddressUtil.getClientIp(any())).thenReturn("127.0.0.1");
        when(deviceInfoUtil.getDeviceInfo(any())).thenReturn("Chrome");
        when(customerRepository.findByEmail("john@example.com")).thenReturn(Optional.of(customer));
        when(accountLockService.isAccountLocked(customer)).thenReturn(false);
        when(passwordEncoder.matches("pass", "ENC")).thenReturn(true);
        when(suspiciousActivityService.isSuspiciousLogin("C1", "127.0.0.1")).thenReturn(false);

        assertThrows(TwoFactorRequiredException.class, () -> service.login(request, new MockHttpServletRequest()));
    }
}
