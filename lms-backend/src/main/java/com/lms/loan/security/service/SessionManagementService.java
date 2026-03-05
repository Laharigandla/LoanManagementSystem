package com.lms.loan.security.service;

import com.lms.loan.dto.response.SessionInfoResponse;
import com.lms.loan.entity.ActiveSession;
import com.lms.loan.repository.ActiveSessionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SessionManagementService {

    @Autowired
    private ActiveSessionRepository activeSessionRepository;

    @Value("${session.max-concurrent-sessions}")
    private int maxConcurrentSessions;

    // Get all active sessions for customer
    public List<SessionInfoResponse> getActiveSessions(String customerId) {
        List<ActiveSession> sessions = activeSessionRepository.findByCustomerIdAndActiveTrue(customerId);

        return sessions.stream()
                .map(session -> SessionInfoResponse.builder()
                        .sessionId(session.getSessionId())
                        .deviceInfo(session.getDeviceInfo())
                        .ipAddress(session.getIpAddress())
                        .location(session.getLocation())
                        .loginTime(session.getLoginTime())
                        .lastActivity(session.getLastActivity())
                        .isCurrentSession(false) // Set this based on current request
                        .build())
                .collect(Collectors.toList());
    }

    // Terminate specific session
    public void terminateSession(String sessionId, String customerId) {
        ActiveSession session = activeSessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Session not found"));

        if (!session.getCustomerId().equals(customerId)) {
            throw new RuntimeException("Unauthorized to terminate this session");
        }

        session.setActive(false);
        activeSessionRepository.save(session);
    }

    // Check concurrent session limit
    public void checkConcurrentSessions(String customerId) {
        long activeCount = activeSessionRepository.countByCustomerIdAndActiveTrue(customerId);

        if (activeCount >= maxConcurrentSessions) {
            // Deactivate oldest session
            List<ActiveSession> sessions = activeSessionRepository.findByCustomerIdAndActiveTrue(customerId);
            sessions.stream()
                    .min((s1, s2) -> s1.getLoginTime().compareTo(s2.getLoginTime()))
                    .ifPresent(oldest -> {
                        oldest.setActive(false);
                        activeSessionRepository.save(oldest);
                    });
        }
    }

    // Cleanup expired sessions
    public void cleanupExpiredSessions() {
        List<ActiveSession> expiredSessions = activeSessionRepository.findByExpiresAtBefore(LocalDateTime.now());
        expiredSessions.forEach(session -> {
            session.setActive(false);
            activeSessionRepository.save(session);
        });
    }
}
