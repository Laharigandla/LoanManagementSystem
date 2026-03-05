package com.lms.loan.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.RepaymentScheduleResponse;
import com.lms.loan.service.RepaymentScheduleService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for repayment schedule management
 */
@RestController
@RequestMapping("/api/repayment-schedules")
@RequiredArgsConstructor
@Slf4j
//resolved1
public class RepaymentScheduleController {

    private final RepaymentScheduleService scheduleService;

    private Authentication authentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private String actor(Authentication authentication) {
        return authentication != null ? authentication.getName() : "system";
    }

    /**
     * Get repayment schedule for a loan
     */
    @GetMapping("/loan/{loanId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<List<RepaymentScheduleResponse>> getScheduleByLoanId(@PathVariable String loanId) {
        Authentication authentication = authentication();
        log.debug("Fetching schedule for loan: {}", loanId);

        List<RepaymentScheduleResponse> schedules = scheduleService.getScheduleByLoanId(
                loanId,
                actor(authentication),
                isAdmin(authentication));
        return ApiResponse.success(schedules);
    }

    /**
     * Get schedule by ID
     */
    @GetMapping("/{scheduleId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<RepaymentScheduleResponse> getScheduleById(@PathVariable String scheduleId) {
        Authentication authentication = authentication();
        log.debug("Fetching schedule: {}", scheduleId);

        RepaymentScheduleResponse schedule = scheduleService.getScheduleById(
                scheduleId,
                actor(authentication),
                isAdmin(authentication));
        return ApiResponse.success(schedule);
    }

    /**
     * Get pending schedules for a loan
     */
    @GetMapping("/loan/{loanId}/pending")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<List<RepaymentScheduleResponse>> getPendingSchedules(@PathVariable String loanId) {
        Authentication authentication = authentication();
        log.debug("Fetching pending schedules for loan: {}", loanId);

        List<RepaymentScheduleResponse> schedules = scheduleService.getPendingSchedules(
                loanId,
                actor(authentication),
                isAdmin(authentication));
        return ApiResponse.success(schedules);
    }

    /**
     * Get all overdue schedules (admin only)
     */
    @GetMapping("/overdue")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<RepaymentScheduleResponse>> getOverdueSchedules() {
        log.debug("Fetching overdue schedules");

        List<RepaymentScheduleResponse> schedules = scheduleService.getOverdueSchedules();
        return ApiResponse.success(schedules);
    }
}
