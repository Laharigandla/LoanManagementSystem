package com.lms.loan.security.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.lms.loan.entity.Customer;
import com.lms.loan.enum_.LoginStatus;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.LoginAttemptRepository;
import com.lms.loan.service.EmailService;

@ExtendWith(MockitoExtension.class)
class AccountLockServiceTest {

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private LoginAttemptRepository loginAttemptRepository;
    @Mock
    private EmailService emailService;

    @InjectMocks
    private AccountLockService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "maxAttempts", 3);
        ReflectionTestUtils.setField(service, "lockDurationMinutes", 15);
    }

    @Test
    void isAccountLocked_expiredLock_unlocksAndReturnsFalse() {
        Customer c = Customer.builder()
                .customerId("C1")
                .email("john@example.com")
                .accountLocked(true)
                .lockUntil(LocalDateTime.now().minusMinutes(1))
                .build();

        boolean locked = service.isAccountLocked(c);

        assertFalse(locked);
        verify(customerRepository).save(c);
    }

    @Test
    void recordFailedAttempt_reachesThreshold_locksAccount() {
        Customer c = Customer.builder().customerId("C1").email("john@example.com").build();
        when(loginAttemptRepository.countByEmailAndStatusAndAttemptTimeAfter(any(), any(LoginStatus.class), any()))
                .thenReturn(2L);
        when(customerRepository.findByEmail("john@example.com")).thenReturn(Optional.of(c));

        boolean justLocked = service.recordFailedAttempt("john@example.com");

        assertTrue(justLocked);
        verify(customerRepository).save(c);
        verify(emailService).sendSecurityAlert(any(), any(), any());
    }
}
