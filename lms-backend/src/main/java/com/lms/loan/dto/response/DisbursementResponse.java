package com.lms.loan.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.lms.loan.enum_.DisbursementMode;
import com.lms.loan.enum_.DisbursementStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
//resolved1
public class DisbursementResponse {

    private String disbursementId;

    private String loanId;

    private String customerId;

    private String customerName;

    private String applicationId;

    private BigDecimal amount;

    private DisbursementMode mode;

    private DisbursementStatus status;

    private LocalDate requestedDate;

    private LocalDate disbursedDate;

    private String accountHolderName;

    private String accountNumber;

    private String ifscCode;

    private String bankName;

    private String branchName;

    private String transactionReference;

    private String utrNumber;

    private String chequeNumber;

    private String ddNumber;

    private String failureReason;

    private Integer retryCount;

    private String approvedBy;

    private LocalDate approvedDate;

    private String rejectedBy;

    private LocalDate rejectedDate;

    private String rejectionReason;

    private String remarks;
}
