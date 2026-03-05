package com.lms.loan.service;

import com.lms.loan.dto.response.LoanRepaymentMonitoringResponse;
import com.lms.loan.dto.response.RepaymentScheduleResponse;
import com.lms.loan.dto.response.TransactionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdminRepaymentMonitoringService {
    Page<LoanRepaymentMonitoringResponse> getLoanRepaymentOverview(String search, String loanStatus, Pageable pageable);
    Page<RepaymentScheduleResponse> getOverdueSchedules(Pageable pageable);
    Page<TransactionResponse> getFailedTransactions(Pageable pageable);
    Page<TransactionResponse> getSuspiciousTransactions(Pageable pageable);
}
