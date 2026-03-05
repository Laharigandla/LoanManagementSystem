package com.lms.loan.controller;

import com.lms.loan.dto.response.SessionInfoResponse;
import com.lms.loan.security.service.SessionManagementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    @Autowired
    private SessionManagementService sessionManagementService;

    // Get all active sessions
    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<?> getActiveSessions() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String customerId = auth.getName();

            List<SessionInfoResponse> sessions = sessionManagementService.getActiveSessions(customerId);
            return ResponseEntity.ok(sessions);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    // Terminate specific session
    @DeleteMapping("/{sessionId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<?> terminateSession(@PathVariable String sessionId) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String customerId = auth.getName();

            sessionManagementService.terminateSession(sessionId, customerId);

            Map<String, String> response = new HashMap<>();
            response.put("message", "Session terminated successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
}
