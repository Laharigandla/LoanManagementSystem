package com.lms.loan.controller;

import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.AuditExportResponse;
import com.lms.loan.dto.response.AuditSearchResponse;
import com.lms.loan.dto.response.PageResponse;
import com.lms.loan.entity.AuditLog;
import com.lms.loan.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * Admin-only APIs to expose audit logs for dashboard tables with pagination,
 * sorting and filters.
 */
@RestController
@RequestMapping({"/api/audit", "/api/admin/audit"})
@RequiredArgsConstructor
@Slf4j
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/{entityType}/{entityId}")
    public ApiResponse<List<AuditLog>> getEntityAuditTrail(
            @PathVariable String entityType,
            @PathVariable String entityId) {
        List<AuditLog> auditLogs = auditService.getAuditTrail(entityType, entityId);
        return ApiResponse.success(auditLogs, String.format("Found %d audit entries for %s", auditLogs.size(), entityType));
    }

    @GetMapping("/user/{username}")
    public ApiResponse<PageResponse<AuditLog>> getUserActivity(
            @PathVariable String username,
            @PageableDefault(size = 20, sort = "timestamp") Pageable pageable) {
        Page<AuditLog> page = auditService.getUserActivity(username, pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    @GetMapping("/customer/{customerId}")
    public ApiResponse<PageResponse<AuditLog>> getCustomerAuditLogs(
            @PathVariable String customerId,
            @PageableDefault(size = 50, sort = "timestamp") Pageable pageable) {
        Page<AuditLog> page = auditService.getCustomerAuditLogs(customerId, pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    @GetMapping("/loan/{loanId}")
    public ApiResponse<PageResponse<AuditLog>> getLoanAuditLogs(
            @PathVariable String loanId,
            @PageableDefault(size = 50, sort = "timestamp") Pageable pageable) {
        Page<AuditLog> page = auditService.getLoanAuditLogs(loanId, pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    @GetMapping("/action/{action}")
    public ApiResponse<PageResponse<AuditLog>> getLogsByAction(
            @PathVariable String action,
            @PageableDefault(size = 20, sort = "timestamp") Pageable pageable) {
        Page<AuditLog> page = auditService.getLogsByAction(action, pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    @GetMapping("/request/{requestId}")
    public ApiResponse<PageResponse<AuditLog>> getLogsByRequestId(
            @PathVariable String requestId,
            @PageableDefault(size = 200, sort = "timestamp") Pageable pageable) {
        Page<AuditLog> page = auditService.getLogsByRequestId(requestId, pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    @GetMapping("/date-range")
    public ApiResponse<PageResponse<AuditLog>> getLogsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 50, sort = "timestamp") Pageable pageable) {
        Page<AuditLog> page = auditService.getLogsByDateRange(from, to, pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    @GetMapping("/logs")
    public ApiResponse<AuditSearchResponse> searchLogs(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) String performedBy,
            @RequestParam(required = false) String performedByRole,
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String customerId,
            @RequestParam(required = false) String loanId,
            @RequestParam(required = false) String requestId,
            @RequestParam(required = false) String sessionId,
            @RequestParam(required = false) String ipAddress,
            @RequestParam(required = false) String apiPath,
            @RequestParam(required = false, defaultValue = "false") boolean excludeApi,
            @PageableDefault(size = 50, sort = "timestamp") Pageable pageable) {
        AuditSearchResponse response = auditService.searchLogsWithSummary(
                from, to, performedBy, performedByRole, customerName, entityType, entityId, action,
                customerId, loanId, requestId, sessionId, ipAddress, apiPath, excludeApi, pageable
        );
        return ApiResponse.success(response);
    }

    @GetMapping("/export/checksum")
    public ApiResponse<AuditExportResponse> exportChecksum(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        AuditExportResponse response = auditService.generateImmutableExportChecksum(from, to);
        return ApiResponse.success(response);
    }
}

