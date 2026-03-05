package com.lms.loan.security.service;


import com.lms.loan.entity.Customer;
import com.lms.loan.enum_.LoginStatus;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.LoginAttemptRepository;
import com.lms.loan.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AccountLockService {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private LoginAttemptRepository loginAttemptRepository;

    @Autowired
    private EmailService emailService;

    @Value("${account.lock.max-attempts}")
    private int maxAttempts;

    @Value("${account.lock.duration-minutes}")
    private int lockDurationMinutes;

    // Check if account is locked
    public boolean isAccountLocked(Customer customer) {
        if (!customer.isAccountLocked()) {
            return false;
        }

        // Check if lock duration has passed
        if (customer.getLockUntil() != null && customer.getLockUntil().isBefore(LocalDateTime.now())) {
            // Unlock account
            customer.setAccountLocked(false);
            customer.setLockUntil(null);
            customerRepository.save(customer);
            return false;
        }

        return true;
    }

    // Record failed login attempt
    public boolean recordFailedAttempt(String email) {
        LocalDateTime windowStart = LocalDateTime.now().minusMinutes(15);

        long failedAttempts = loginAttemptRepository.countByEmailAndStatusAndAttemptTimeAfter(
                email,
                LoginStatus.FAILED,
                windowStart
        );

        if (failedAttempts >= maxAttempts - 1) {
            // Lock account
            customerRepository.findByEmail(email).ifPresent(customer -> {
                customer.setAccountLocked(true);
                customer.setLockUntil(LocalDateTime.now().plusMinutes(lockDurationMinutes));
                customerRepository.save(customer);
                emailService.sendSecurityAlert(
                        customer.getEmail(),
                        "Account Temporarily Locked",
                        "Your account was locked for " + lockDurationMinutes
                                + " minutes due to multiple failed login attempts."
                );
            });
            return true;
        }
        return false;
    }

    // Reset failed attempts on successful login
    public void resetFailedAttempts(String email) {
        customerRepository.findByEmail(email).ifPresent(customer -> {
            customer.setAccountLocked(false);
            customer.setLockUntil(null);
            customerRepository.save(customer);
        });
    }

    // Manually unlock account (admin)
    public void unlockAccount(String customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        customer.setAccountLocked(false);
        customer.setLockUntil(null);
        customerRepository.save(customer);
    }
}
