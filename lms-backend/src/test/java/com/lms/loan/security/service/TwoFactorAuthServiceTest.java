package com.lms.loan.security.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import com.lms.loan.dto.response.TwoFactorSetupResponse;
import com.lms.loan.entity.Customer;
import com.lms.loan.entity.TwoFactorAuth;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.TwoFactorAuthRepository;
import com.lms.loan.security.encryption.FieldEncryptionService;
import com.lms.loan.service.AuditService;
import com.lms.loan.util.DeviceInfoUtil;
import com.lms.loan.util.IpAddressUtil;
import com.lms.loan.util.TotpUtil;

@ExtendWith(MockitoExtension.class)
class TwoFactorAuthServiceTest {

    @Mock
    private TwoFactorAuthRepository twoFactorAuthRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private FieldEncryptionService encryptionService;
    @Mock
    private TotpUtil totpUtil;
    @Mock
    private AuditService auditService;
    @Mock
    private IpAddressUtil ipAddressUtil;
    @Mock
    private DeviceInfoUtil deviceInfoUtil;

    @InjectMocks
    private TwoFactorAuthService service;

    @Test
    void setup2FA_success_returnsSecretAndQr() {
        ReflectionTestUtils.setField(service, "issuer", "LMS");

        Customer c = Customer.builder().customerId("C1").email("john@example.com").build();
        when(customerRepository.findById("C1")).thenReturn(Optional.of(c));
        when(twoFactorAuthRepository.findByCustomerId("C1")).thenReturn(Optional.empty());
        when(totpUtil.generateSecret()).thenReturn("SECRET1");
        when(encryptionService.encrypt("SECRET1")).thenReturn("ENC");
        when(totpUtil.generateQrCodeUrl("SECRET1", "john@example.com", "LMS")).thenReturn("otpauth://qr");
        when(ipAddressUtil.getClientIp(any())).thenReturn("127.0.0.1");
        when(deviceInfoUtil.getDeviceInfo(any())).thenReturn("Chrome");

        TwoFactorSetupResponse response = service.setup2FA("C1", new MockHttpServletRequest());

        assertEquals("SECRET1", response.getSecret());
        assertEquals("otpauth://qr", response.getQrCodeUrl());
    }

    @Test
    void verifyAndEnable2FA_success_updatesCustomerAnd2FA() {
        TwoFactorAuth twoFactor = TwoFactorAuth.builder().id("T1").customerId("C1").secret("ENC").enabled(false).build();
        Customer c = Customer.builder().customerId("C1").twoFactorEnabled(false).build();

        when(twoFactorAuthRepository.findByCustomerId("C1")).thenReturn(Optional.of(twoFactor));
        when(encryptionService.decrypt("ENC")).thenReturn("SECRET1");
        when(totpUtil.verifyCode("SECRET1", "123456")).thenReturn(true);
        when(customerRepository.findById("C1")).thenReturn(Optional.of(c));
        when(ipAddressUtil.getClientIp(any())).thenReturn("127.0.0.1");
        when(deviceInfoUtil.getDeviceInfo(any())).thenReturn("Chrome");

        boolean enabled = service.verifyAndEnable2FA("C1", "123456", new MockHttpServletRequest());

        assertTrue(enabled);
        verify(twoFactorAuthRepository).save(twoFactor);
        verify(customerRepository).save(c);
    }
}
