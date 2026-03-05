package com.lms.loan.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.lms.loan.dto.response.RepaymentScheduleResponse;

public interface RepaymentScheduleService {

    /**
     * Generate repayment schedule for a loan
     * ✅ FIXED: Added disbursementDate parameter
     * Schedule should start from disbursement date, not loan creation date
     */
    void generateSchedule(String loanId, BigDecimal approvedAmount,
                          BigDecimal annualInterestRate, int tenureMonths,
                          LocalDate disbursementDate, String createdBy);

    /**
     * Get schedule by loan ID
     */
    List<RepaymentScheduleResponse> getScheduleByLoanId(String loanId, String actor, boolean adminUser);

    /**
     * Get schedule by ID
     */
    RepaymentScheduleResponse getScheduleById(String scheduleId, String actor, boolean adminUser);

    /**
     * Get pending schedules for a loan
     */
    List<RepaymentScheduleResponse> getPendingSchedules(String loanId, String actor, boolean adminUser);

    /**
     * Get all overdue schedules
     */
    List<RepaymentScheduleResponse> getOverdueSchedules();
}
