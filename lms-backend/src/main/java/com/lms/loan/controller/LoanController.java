package com.lms.loan.controller;

import java.util.List;

import com.lms.loan.dto.response.LoanResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.lms.loan.constant.AuditConstants;
import com.lms.loan.dto.request.LoanCreateRequest;
import com.lms.loan.dto.request.LoanStatusUpdateRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.PageResponse;
import com.lms.loan.service.LoanService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for loan management
 */
@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
@Slf4j
//resolved1
public class LoanController {

    private final LoanService loanService;

    /**
     * Create a new loan (typically called by ApplicationService)
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LoanResponse> createLoan(@Valid @RequestBody LoanCreateRequest request) {
        log.info("Creating loan for application: {}", request.getApplicationId());

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication != null ? authentication.getName() : AuditConstants.SYSTEM_USER;
        LoanResponse response = loanService.createLoan(request, actor);

        return ApiResponse.success(response, "Loan created successfully");
    }

    /**
     * Get all loans (with pagination)
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<LoanResponse>> getAllLoans(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {

        log.debug("Fetching loans with pagination");

        Page<LoanResponse> page = loanService.getAllLoansPaginated(pageable);
        PageResponse<LoanResponse> pageResponse = PageResponse.of(page);

        return ApiResponse.success(pageResponse);
    }

    /**
     * Get loans by customer ID
     */
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<List<LoanResponse>> getLoansByCustomerId(@PathVariable String customerId) {
        log.debug("Fetching loans for customer: {}", customerId);

        List<LoanResponse> responses = loanService.getLoansByCustomerId(customerId);
        return ApiResponse.success(responses);
    }

    /**
     * Get loan by ID
     */
    @GetMapping("/{loanId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<LoanResponse> getLoanById(@PathVariable String loanId) {
        log.debug("Fetching loan: {}", loanId);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        LoanResponse response = loanService.getLoanById(loanId);
        boolean customerUser = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()));
        if (customerUser && !authentication.getName().equals(response.getCustomerId())) {
            throw new org.springframework.security.access.AccessDeniedException("Not allowed to access this loan");
        }
        return ApiResponse.success(response);
    }

    /**
     * Update loan status
     */
    @PutMapping("/{loanId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LoanResponse> updateLoanStatus(
            @PathVariable String loanId,
            @Valid @RequestBody LoanStatusUpdateRequest request) {

        log.info("Updating loan status for: {} to {}", loanId, request.getStatus());

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication != null ? authentication.getName() : AuditConstants.ADMIN_USER;
        LoanResponse response = loanService.updateLoanStatus(loanId, request, actor);

        return ApiResponse.success(response, "Loan status updated successfully");
    }

    /**
     * Soft-delete loan (mark as CLOSED)
     */
    @DeleteMapping("/{loanId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteLoan(@PathVariable String loanId) {log.info("Deleting loan: {}", loanId);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication != null ? authentication.getName() : AuditConstants.ADMIN_USER;
        loanService.deleteLoan(loanId, actor);

        return ApiResponse.success(null, "Loan deleted successfully");
    }
}
