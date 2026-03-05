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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.lms.loan.entity.ActiveSession;
import com.lms.loan.repository.ActiveSessionRepository;

@ExtendWith(MockitoExtension.class)
class SessionManagementServiceTest {

    @Mock
    private ActiveSessionRepository activeSessionRepository;

    @InjectMocks
    private SessionManagementService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "maxConcurrentSessions", 2);
    }

    @Test
    void getActiveSessions_returnsMappedDtos() {
        ActiveSession s = ActiveSession.builder().sessionId("S1").customerId("C1").active(true).build();
        when(activeSessionRepository.findByCustomerIdAndActiveTrue("C1")).thenReturn(List.of(s));

        var result = service.getActiveSessions("C1");

        assertEquals(1, result.size());
        assertEquals("S1", result.get(0).getSessionId());
    }

    @Test
    void terminateSession_otherCustomer_throws() {
        ActiveSession s = ActiveSession.builder().sessionId("S1").customerId("C1").active(true).build();
        when(activeSessionRepository.findById("S1")).thenReturn(Optional.of(s));

        assertThrows(RuntimeException.class, () -> service.terminateSession("S1", "C2"));
    }

    @Test
    void checkConcurrentSessions_deactivatesOldestWhenLimitReached() {
        ActiveSession old = ActiveSession.builder().sessionId("S1").customerId("C1").active(true).loginTime(LocalDateTime.now().minusHours(2)).build();
        ActiveSession latest = ActiveSession.builder().sessionId("S2").customerId("C1").active(true).loginTime(LocalDateTime.now().minusHours(1)).build();
        when(activeSessionRepository.countByCustomerIdAndActiveTrue("C1")).thenReturn(2L);
        when(activeSessionRepository.findByCustomerIdAndActiveTrue("C1")).thenReturn(List.of(latest, old));

        service.checkConcurrentSessions("C1");

        verify(activeSessionRepository).save(any(ActiveSession.class));
    }
}
