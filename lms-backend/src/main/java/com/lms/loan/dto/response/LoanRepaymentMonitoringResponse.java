package com.lms.loan.dto.response;

import com.lms.loan.enum_.LoanStatus;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Value
@Builder
public class LoanRepaymentMonitoringResponse {
    String loanId;
    String customerId;
    String customerName;
    LoanStatus status;
    BigDecimal approvedAmount;
    BigDecimal outstandingPrincipal;
    long totalSchedules;
    long overdueCount;
    long pendingCount;
    long failedTransactionCount;
    long suspiciousTransactionCount;
    LocalDateTime updatedAt;
}
