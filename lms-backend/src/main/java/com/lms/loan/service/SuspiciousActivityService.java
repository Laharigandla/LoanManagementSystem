package com.lms.loan.service;


import com.lms.loan.entity.LoginAttempt;
import com.lms.loan.enum_.LoginStatus;
import com.lms.loan.repository.LoginAttemptRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SuspiciousActivityService {

    @Autowired
    private LoginAttemptRepository loginAttemptRepository;

    @Value("${session.detect-suspicious-login}")
    private boolean detectSuspiciousLogin;

    // Detect suspicious login
    public boolean isSuspiciousLogin(String customerId, String currentIp) {
        if (!detectSuspiciousLogin) {
            return false;
        }

        // Get recent successful logins (last 30 days)
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        List<LoginAttempt> recentLogins = loginAttemptRepository.findByCustomerIdAndAttemptTimeAfter(
                customerId,
                thirtyDaysAgo
        );

        // Get unique IPs from successful logins
        Set<String> knownIps = recentLogins.stream()
                .filter(login -> login.getStatus() == LoginStatus.SUCCESS)
                .map(LoginAttempt::getIpAddress)
                .collect(Collectors.toSet());

        // If current IP is not in known IPs, it's suspicious
        if (!knownIps.isEmpty() && !knownIps.contains(currentIp)) {
            // Check if it's from a completely different network (simple check)
            boolean similarIpFound = knownIps.stream()
                    .anyMatch(knownIp -> isSimilarIp(knownIp, currentIp));

            if (!similarIpFound) {
                return true;
            }
        }

        return false;
    }

    // Check if IPs are from similar network (same first 3 octets)
    private boolean isSimilarIp(String ip1, String ip2) {
        if (ip1 == null || ip2 == null) {
            return false;
        }

        String[] parts1 = ip1.split("\\.");
        String[] parts2 = ip2.split("\\.");

        if (parts1.length < 3 || parts2.length < 3) {
            return false;
        }

        return parts1[0].equals(parts2[0]) &&
                parts1[1].equals(parts2[1]) &&
                parts1[2].equals(parts2[2]);
    }
}
