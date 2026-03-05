package com.lms.loan.security.service;


import com.lms.loan.dto.response.TwoFactorSetupResponse;
import com.lms.loan.audit.AuditRequestContext;
import com.lms.loan.constant.AuditConstants;
import com.lms.loan.entity.Customer;
import com.lms.loan.entity.TwoFactorAuth;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.TwoFactorAuthRepository;
import com.lms.loan.security.encryption.FieldEncryptionService;
import com.lms.loan.service.AuditService;
import com.lms.loan.util.DeviceInfoUtil;
import com.lms.loan.util.IpAddressUtil;
import com.lms.loan.util.TotpUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class TwoFactorAuthService {

    @Autowired
    private TwoFactorAuthRepository twoFactorAuthRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private FieldEncryptionService encryptionService;

    @Autowired
    private TotpUtil totpUtil;

    @Autowired
    private AuditService auditService;

    @Autowired
    private IpAddressUtil ipAddressUtil;

    @Autowired
    private DeviceInfoUtil deviceInfoUtil;

    @Value("${twofactor.issuer}")
    private String issuer;

    // Setup 2FA (generate secret and QR code)
    public TwoFactorSetupResponse setup2FA(String customerId, HttpServletRequest httpRequest) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        // Generate secret
        String secret = totpUtil.generateSecret();

        // Create or update 2FA record
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByCustomerId(customerId)
                .orElse(new TwoFactorAuth());

        twoFactorAuth.setCustomerId(customerId);
        twoFactorAuth.setSecret(encryptionService.encrypt(secret));
        twoFactorAuth.setEnabled(false);
        twoFactorAuth.setVerified(false);
        twoFactorAuth.setCreatedAt(LocalDateTime.now());

        twoFactorAuthRepository.save(twoFactorAuth);

        // Generate QR code URL
        String qrCodeUrl = totpUtil.generateQrCodeUrl(secret, customer.getEmail(), issuer);

        // Audit log
        auditService.logAction(
                customerId,
                AuditConstants.ROLE_CUSTOMER,
                "2FA_SETUP_INITIATED",
                AuditConstants.ENTITY_TWO_FACTOR_AUTH,
                twoFactorAuth.getId(),
                "Two-factor authentication setup initiated",
                ipAddressUtil.getClientIp(httpRequest),
                deviceInfoUtil.getDeviceInfo(httpRequest),
                AuditRequestContext.getRequestId(),
                AuditRequestContext.getSessionId()
        );

        return TwoFactorSetupResponse.builder()
                .secret(secret)
                .qrCodeUrl(qrCodeUrl)
                .manualEntryKey(secret)
                .message("Scan the QR code with Google Authenticator or enter the manual key")
                .build();
    }

    // Verify and enable 2FA
    public boolean verifyAndEnable2FA(String customerId, String totpCode, HttpServletRequest httpRequest) {
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new RuntimeException("2FA not set up for this customer"));

        String secret = encryptionService.decrypt(twoFactorAuth.getSecret());

        if (totpUtil.verifyCode(secret, totpCode)) {
            twoFactorAuth.setEnabled(true);
            twoFactorAuth.setVerified(true);
            twoFactorAuth.setEnabledAt(LocalDateTime.now());
            twoFactorAuthRepository.save(twoFactorAuth);

            // Update customer
            Customer customer = customerRepository.findById(customerId)
                    .orElseThrow(() -> new RuntimeException("Customer not found"));
            customer.setTwoFactorEnabled(true);
            customerRepository.save(customer);

            // Audit log
            auditService.logAction(
                    customerId,
                    AuditConstants.ROLE_CUSTOMER,
                    "2FA_ENABLED",
                    AuditConstants.ENTITY_TWO_FACTOR_AUTH,
                    twoFactorAuth.getId(),
                    "Two-factor authentication enabled",
                    ipAddressUtil.getClientIp(httpRequest),
                    deviceInfoUtil.getDeviceInfo(httpRequest),
                    AuditRequestContext.getRequestId(),
                    AuditRequestContext.getSessionId()
            );

            return true;
        }

        return false;
    }

    // Verify TOTP code during login
    public boolean verifyTotp(String customerId, String totpCode) {
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new RuntimeException("2FA not enabled for this customer"));

        if (!twoFactorAuth.isEnabled()) {
            return false;
        }

        String secret = encryptionService.decrypt(twoFactorAuth.getSecret());
        return totpUtil.verifyCode(secret, totpCode);
    }

    // Disable 2FA
    public void disable2FA(String customerId, HttpServletRequest httpRequest) {
        TwoFactorAuth twoFactorAuth = twoFactorAuthRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new RuntimeException("2FA not found"));

        twoFactorAuth.setEnabled(false);
        twoFactorAuthRepository.save(twoFactorAuth);

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));
        customer.setTwoFactorEnabled(false);
        customerRepository.save(customer);

        // Audit log
        auditService.logAction(
                customerId,
                AuditConstants.ROLE_CUSTOMER,
                "2FA_DISABLED",
                AuditConstants.ENTITY_TWO_FACTOR_AUTH,
                twoFactorAuth.getId(),
                "Two-factor authentication disabled",
                ipAddressUtil.getClientIp(httpRequest),
                deviceInfoUtil.getDeviceInfo(httpRequest),
                AuditRequestContext.getRequestId(),
                AuditRequestContext.getSessionId()
        );
    }
}
