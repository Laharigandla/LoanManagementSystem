package com.lms.loan.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.lms.loan.enum_.LoanStatus;

import lombok.Builder;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanResponse {

    private String loanId;
    private String applicationId;
    private String customerId;
    private String customerName;
    private BigDecimal approvedAmount;
    private BigDecimal interestRate;
    private Integer tenureMonths;
    private LoanStatus status;
    private LocalDate startDate;
    private LocalDate endDate;

    // ✅ ADDED: Missing fields from Loan entity
    private BigDecimal outstandingPrincipal;
    private BigDecimal totalPaid;
    private BigDecimal totalPenalty;

    private String disbursementId;
    private LocalDate disbursementDate;
    private String accountHolderName;
    private String accountNumber;
    private String ifscCode;
    private String bankName;
    private String branchName;

    @Getter
    @Builder
    public static class EmiMonthlyBreakupDto {

        private Integer emiNumber;
        private LocalDate dueDate;

        private BigDecimal emiAmount;
        private BigDecimal principalComponent;
        private BigDecimal interestComponent;

        private BigDecimal remainingPrincipal;
    }
}
