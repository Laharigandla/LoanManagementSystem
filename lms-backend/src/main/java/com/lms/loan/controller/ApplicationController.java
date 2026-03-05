package com.lms.loan.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.lms.loan.constant.AuditConstants;
import com.lms.loan.dto.ApplicationStatistics;
import com.lms.loan.dto.request.ApplicationCreateRequest;
import com.lms.loan.dto.request.ApplicationReviewRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.ApplicationResponse;
import com.lms.loan.dto.response.PageResponse;
import com.lms.loan.service.ApplicationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for loan application management
 */
@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
@Slf4j
public class ApplicationController {

    private final ApplicationService applicationService;

    /**
     * Create a new loan application
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<ApplicationResponse> createApplication(
            @Valid @RequestBody ApplicationCreateRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean customerUser = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()));
        if (customerUser) {
            request.setCustomerId(authentication.getName());
        }

        log.info("Creating application for customer: {}", request.getCustomerId());

        String actor = authentication != null ? authentication.getName() : AuditConstants.CUSTOMER_USER;
        ApplicationResponse response = applicationService.createApplication(request, actor);

        return ApiResponse.success(response, "Application created successfully");
    }

    /**
     * Get all applications (with pagination)
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<ApplicationResponse>> getAllApplications(
            @PageableDefault(size = 20, sort = "appliedDate") Pageable pageable) {

        log.debug("Fetching applications with pagination");

        Page<ApplicationResponse> page = applicationService.getAllPaginated(pageable);
        PageResponse<ApplicationResponse> pageResponse = PageResponse.of(page);

        return ApiResponse.success(pageResponse);
    }

    /**
     * Get all applications (non-paginated) - for backward compatibility
     */
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<ApplicationResponse>> getAllApplicationsList() {
        log.debug("Fetching all applications");

        List<ApplicationResponse> responses = applicationService.getAll();
        return ApiResponse.success(responses);
    }

    /**
     * Get application statistics
     */
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ApplicationStatistics> getStats() {
        log.debug("Fetching application statistics");

        // FIXED: Changed from stats() to getStatistics()
        ApplicationStatistics stats = applicationService.getStatistics();
        return ApiResponse.success(stats);
    }

    /**
     * Get applications by customer ID
     */
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<List<ApplicationResponse>> getByCustomerId(@PathVariable String customerId) {
        log.debug("Fetching applications for customer: {}", customerId);

        List<ApplicationResponse> responses = applicationService.getByCustomerId(customerId);
        return ApiResponse.success(responses);
    }

    /**
     * Get application by ID
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<ApplicationResponse> getById(@PathVariable String id) {
        log.debug("Fetching application: {}", id);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        ApplicationResponse response = applicationService.getById(id);
        boolean customerUser = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()));
        if (customerUser && !authentication.getName().equals(response.getCustomerId())) {
            throw new org.springframework.security.access.AccessDeniedException("Not allowed to access this application");
        }
        return ApiResponse.success(response);
    }

    /**
     * Review application (approve/reject/under-review)
     */
    @PutMapping("/{id}/review")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ApplicationResponse> reviewApplication(
            @PathVariable String id,
            @Valid @RequestBody ApplicationReviewRequest request) {

        log.info("Reviewing application: {} with status: {}", id, request.getStatus());

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication != null ? authentication.getName() : AuditConstants.ADMIN_USER;
        ApplicationResponse response = applicationService.review(id, request, actor);

        return ApiResponse.success(response, "Application reviewed successfully");
    }
    //resolved1
}
