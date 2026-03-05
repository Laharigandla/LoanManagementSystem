package com.lms.loan.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.lms.loan.enum_.RepaymentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
//resolved1
public class RepaymentScheduleResponse {

    private String scheduleId;
    private String loanId;
    private Integer emiNumber;
    private LocalDate dueDate;
    private BigDecimal emiAmount;
    private BigDecimal principalAmount;
    private BigDecimal interestAmount;
    private BigDecimal outstandingPrincipal;
    private RepaymentStatus status;
    private LocalDate paidDate;
    private BigDecimal paidAmount;
    private String lastTransactionId;
    private BigDecimal penaltyAmount;
    private BigDecimal totalDue;
}