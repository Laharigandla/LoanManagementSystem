package com.lms.loan.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.lms.loan.dto.request.DisbursementApprovalRequest;
import com.lms.loan.dto.request.DisbursementCreateRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.DisbursementResponse;
import com.lms.loan.service.DisbursementService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/disbursements")
@RequiredArgsConstructor
public class DisbursementController {

    private final DisbursementService disbursementService;

    // ✅ IDEMPOTENT: Prevents duplicate disbursement creation
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DisbursementResponse>> createDisbursement(
            @Valid @RequestBody DisbursementCreateRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = auth != null ? auth.getName() : "admin";

        DisbursementResponse response = disbursementService.createDisbursement(request, actor);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Disbursement request created successfully"));
    }

    @GetMapping("/{disbursementId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ResponseEntity<ApiResponse<DisbursementResponse>> getDisbursementById(
            @PathVariable String disbursementId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        DisbursementResponse response = disbursementService.getDisbursementById(disbursementId);
        boolean customerUser = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()));
        if (customerUser && !auth.getName().equals(response.getCustomerId())) {
            throw new org.springframework.security.access.AccessDeniedException("Not allowed to access this disbursement");
        }

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/loan/{loanId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ResponseEntity<ApiResponse<DisbursementResponse>> getDisbursementByLoanId(
            @PathVariable String loanId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        DisbursementResponse response = disbursementService.getDisbursementByLoanId(loanId);
        boolean customerUser = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()));
        if (customerUser && !auth.getName().equals(response.getCustomerId())) {
            throw new org.springframework.security.access.AccessDeniedException("Not allowed to access this disbursement");
        }

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ResponseEntity<ApiResponse<List<DisbursementResponse>>> getDisbursementsByCustomerId(
            @PathVariable String customerId) {

        List<DisbursementResponse> response = disbursementService.getDisbursementsByCustomerId(customerId);

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<DisbursementResponse>>> getAllDisbursements() {

        List<DisbursementResponse> response = disbursementService.getAllDisbursements();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<DisbursementResponse>>> getDisbursementsByStatus(
            @PathVariable String status) {

        List<DisbursementResponse> response = disbursementService.getDisbursementsByStatus(status);

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ✅ IDEMPOTENT: Prevents duplicate approval
    @PutMapping("/{disbursementId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DisbursementResponse>> approveDisbursement(
            @PathVariable String disbursementId,
            @Valid @RequestBody DisbursementApprovalRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = auth != null ? auth.getName() : "manager";

        DisbursementResponse response = disbursementService.approveDisbursement(disbursementId, request, actor);

        return ResponseEntity.ok(ApiResponse.success(response, "Disbursement approval processed successfully"));
    }

    // ✅ IDEMPOTENT: Prevents duplicate payment processing
    @PostMapping("/{disbursementId}/process")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DisbursementResponse>> processDisbursement(
            @PathVariable String disbursementId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = auth != null ? auth.getName() : "system";

        DisbursementResponse response = disbursementService.processDisbursement(disbursementId, actor);

        return ResponseEntity.ok(ApiResponse.success(response, "Disbursement processing initiated"));
    }

    @PostMapping("/{disbursementId}/retry")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DisbursementResponse>> retryDisbursement(
            @PathVariable String disbursementId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = auth != null ? auth.getName() : "system";

        DisbursementResponse response = disbursementService.retryDisbursement(disbursementId, actor);

        return ResponseEntity.ok(ApiResponse.success(response, "Disbursement retry initiated"));
    }

    @DeleteMapping("/{disbursementId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DisbursementResponse>> cancelDisbursement(
            @PathVariable String disbursementId,
            @RequestParam(required = false) String reason) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = auth != null ? auth.getName() : "admin";

        DisbursementResponse response = disbursementService.cancelDisbursement(
                disbursementId, actor, reason != null ? reason : "Cancelled by admin");

        return ResponseEntity.ok(ApiResponse.success(response, "Disbursement cancelled successfully"));
    }
    //resolved1
}
