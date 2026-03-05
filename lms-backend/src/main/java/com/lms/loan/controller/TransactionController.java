package com.lms.loan.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.lms.loan.constant.AuditConstants;
import com.lms.loan.dto.request.ManualSettlementRequest;
import com.lms.loan.dto.request.SuspiciousFlagRequest;
import com.lms.loan.dto.request.TransactionCreateRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.PageResponse;
import com.lms.loan.dto.response.RepaymentScheduleResponse;
import com.lms.loan.dto.response.TransactionResponse;
import com.lms.loan.service.TransactionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for transaction management
 * Handles payment processing and transaction queries
 */
@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Slf4j
//resolved1
public class TransactionController {

    private final TransactionService transactionService;

    private Authentication authentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private String actor(Authentication authentication, String fallback) {
        return authentication != null ? authentication.getName() : fallback;
    }

    /**
     * Process a payment transaction
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ResponseEntity<ApiResponse<TransactionResponse>> processPayment(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TransactionCreateRequest request) {
        Authentication authentication = authentication();
        boolean adminUser = isAdmin(authentication);
        String actor = actor(authentication, AuditConstants.CUSTOMER_USER);

        TransactionResponse response =
                transactionService.processPayment(
                        request,
                        actor,
                        idempotencyKey,
                        adminUser);

        return ResponseEntity.ok(
                ApiResponse.success(response, "Payment processed"));
    }



    /**
     * Get transaction by ID
     */
    @GetMapping("/{transactionId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<TransactionResponse> getTransactionById(@PathVariable String transactionId) {
        Authentication authentication = authentication();
        String actor = actor(authentication, AuditConstants.CUSTOMER_USER);
        boolean adminUser = isAdmin(authentication);
        log.debug("Fetching transaction: {}", transactionId);

        TransactionResponse response = transactionService.getTransactionById(transactionId, actor, adminUser);
        return ApiResponse.success(response);
    }

    /**
     * Get all transactions for a loan
     */
    @GetMapping("/loan/{loanId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<List<TransactionResponse>> getTransactionsByLoanId(@PathVariable String loanId) {
        Authentication authentication = authentication();
        String actor = actor(authentication, AuditConstants.CUSTOMER_USER);
        boolean adminUser = isAdmin(authentication);
        log.debug("Fetching transactions for loan: {}", loanId);

        List<TransactionResponse> responses = transactionService.getTransactionsByLoanId(loanId, actor, adminUser);
        return ApiResponse.success(responses);
    }

    /**
     * Get all transactions for a schedule
     */
    @GetMapping("/schedule/{scheduleId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<List<TransactionResponse>> getTransactionsByScheduleId(@PathVariable String scheduleId) {
        Authentication authentication = authentication();
        String actor = actor(authentication, AuditConstants.CUSTOMER_USER);
        boolean adminUser = isAdmin(authentication);
        log.debug("Fetching transactions for schedule: {}", scheduleId);

        List<TransactionResponse> responses = transactionService.getTransactionsByScheduleId(scheduleId, actor, adminUser);
        return ApiResponse.success(responses);
    }

    /**
     * Get all transactions (paginated)
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<PageResponse<TransactionResponse>> getAllTransactions(
            @PageableDefault(size = 20, sort = "transactionDate", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable pageable) {
        Authentication authentication = authentication();
        String actor = actor(authentication, AuditConstants.CUSTOMER_USER);
        boolean adminUser = isAdmin(authentication);

        log.debug("Fetching all transactions with pagination");

        Page<TransactionResponse> page = transactionService.getAllTransactions(pageable, actor, adminUser);
        PageResponse<TransactionResponse> pageResponse = PageResponse.of(page);

        return ApiResponse.success(pageResponse);
    }

    /**
     * Retry a failed transaction
     */
    @PostMapping("/{transactionId}/retry")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<TransactionResponse> retryTransaction(@PathVariable String transactionId) {
        Authentication authentication = authentication();
        String actor = actor(authentication, AuditConstants.CUSTOMER_USER);
        boolean adminUser = isAdmin(authentication);
        log.info("Retrying transaction: {}", transactionId);

        TransactionResponse response =
                transactionService.retryTransaction(transactionId, actor, adminUser);

        return ApiResponse.success(response, "Transaction retry initiated");
    }

    @PostMapping("/schedule/{scheduleId}/manual-settlement")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<RepaymentScheduleResponse> manualSettlement(
            @PathVariable String scheduleId,
            @Valid @RequestBody ManualSettlementRequest request) {
        RepaymentScheduleResponse response = transactionService.markManualSettlement(scheduleId, request, AuditConstants.ADMIN_USER);
        return ApiResponse.success(response, "Manual settlement recorded");
    }

    @PostMapping("/{transactionId}/flag-suspicious")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TransactionResponse> flagSuspicious(
            @PathVariable String transactionId,
            @Valid @RequestBody SuspiciousFlagRequest request) {
        TransactionResponse response = transactionService.flagSuspiciousActivity(transactionId, request, AuditConstants.ADMIN_USER);
        return ApiResponse.success(response, "Transaction flagged as suspicious");
    }
}
