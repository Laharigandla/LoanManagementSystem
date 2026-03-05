package com.lms.loan.controller;

import com.lms.loan.constant.AuditConstants;
import com.lms.loan.dto.request.ManualSettlementRequest;
import com.lms.loan.dto.request.SuspiciousFlagRequest;
import com.lms.loan.dto.response.*;
import com.lms.loan.service.AdminRepaymentMonitoringService;
import com.lms.loan.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/repayment-monitoring")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminRepaymentMonitoringController {

    private final AdminRepaymentMonitoringService monitoringService;
    private final TransactionService transactionService;

    @GetMapping("/overview")
    public ApiResponse<PageResponse<LoanRepaymentMonitoringResponse>> overview(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String loanStatus,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<LoanRepaymentMonitoringResponse> page = monitoringService.getLoanRepaymentOverview(search, loanStatus, pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    @GetMapping("/overdues")
    public ApiResponse<PageResponse<RepaymentScheduleResponse>> overdues(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<RepaymentScheduleResponse> page = monitoringService.getOverdueSchedules(pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    @GetMapping("/failed-transactions")
    public ApiResponse<PageResponse<TransactionResponse>> failedTransactions(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<TransactionResponse> page = monitoringService.getFailedTransactions(pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    @GetMapping("/suspicious-transactions")
    public ApiResponse<PageResponse<TransactionResponse>> suspiciousTransactions(
            @PageableDefault(size = 20) Pageable pageable) {
        Page<TransactionResponse> page = monitoringService.getSuspiciousTransactions(pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    @PostMapping("/retry/{transactionId}")
    public ApiResponse<TransactionResponse> retryFailedTransaction(@PathVariable String transactionId) {
        TransactionResponse response = transactionService.retryTransaction(transactionId, AuditConstants.ADMIN_USER, true);
        return ApiResponse.success(response, "Retry initiated");
    }

    @PostMapping("/manual-settlement/{scheduleId}")
    public ApiResponse<RepaymentScheduleResponse> manualSettlement(
            @PathVariable String scheduleId,
            @Valid @RequestBody ManualSettlementRequest request) {
        RepaymentScheduleResponse response = transactionService.markManualSettlement(scheduleId, request, AuditConstants.ADMIN_USER);
        return ApiResponse.success(response, "Manual settlement completed");
    }

    @PostMapping("/flag-suspicious/{transactionId}")
    public ApiResponse<TransactionResponse> flagSuspicious(
            @PathVariable String transactionId,
            @Valid @RequestBody SuspiciousFlagRequest request) {
        TransactionResponse response = transactionService.flagSuspiciousActivity(transactionId, request, AuditConstants.ADMIN_USER);
        return ApiResponse.success(response, "Transaction flagged as suspicious");
    }
}
