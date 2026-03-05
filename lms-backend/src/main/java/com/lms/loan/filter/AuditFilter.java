package com.lms.loan.filter;

import com.lms.loan.audit.AuditRequestContext;
import com.lms.loan.constant.AuditConstants;
import com.lms.loan.service.AuditService;
import com.lms.loan.util.DeviceInfoUtil;
import com.lms.loan.util.IpAddressUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AuditFilter extends OncePerRequestFilter {

    private final AuditService auditService;
    private final IpAddressUtil ipAddressUtil;
    private final DeviceInfoUtil deviceInfoUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long start = System.currentTimeMillis();
        String requestId = resolveRequestId(request);
        String sessionId = resolveSessionId(request);

        AuditRequestContext.setRequestId(requestId);
        AuditRequestContext.setSessionId(sessionId);
        response.setHeader(AuditConstants.HEADER_REQUEST_ID, requestId);
        if (sessionId != null) {
            response.setHeader(AuditConstants.HEADER_SESSION_ID, sessionId);
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String performedBy = (auth != null && auth.isAuthenticated())
                    ? auth.getName()
                    : AuditConstants.ANONYMOUS_USER;
            String performedByRole = resolveRole(auth);

            String action = request.getMethod() + " " + request.getRequestURI() + " [" + response.getStatus() + "]";
            String description = "durationMs=" + (System.currentTimeMillis() - start);

            auditService.logAction(
                    performedBy,
                    performedByRole,
                    action,
                    AuditConstants.ENTITY_API_REQUEST,
                    request.getRequestURI(),
                    description,
                    ipAddressUtil.getClientIp(request),
                    deviceInfoUtil.getDeviceInfo(request),
                    requestId,
                    sessionId
            );

            AuditRequestContext.clear();
        }
    }

    private String resolveRequestId(HttpServletRequest request) {
        String requestId = request.getHeader(AuditConstants.HEADER_REQUEST_ID);
        if (requestId == null || requestId.isBlank()) {
            requestId = "REQ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        return requestId;
    }

    private String resolveSessionId(HttpServletRequest request) {
        String sessionId = request.getHeader(AuditConstants.HEADER_SESSION_ID);
        if (sessionId != null && !sessionId.isBlank()) {
            return sessionId;
        }
        if (request.getSession(false) != null) {
            return request.getSession(false).getId();
        }
        return request.getRequestedSessionId();
    }

    private String resolveRole(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return AuditConstants.ROLE_ANONYMOUS;
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String value = authority.getAuthority();
            if (value != null && value.startsWith("ROLE_")) {
                return value.substring("ROLE_".length());
            }
        }
        return AuditConstants.ROLE_SYSTEM;
    }
}
