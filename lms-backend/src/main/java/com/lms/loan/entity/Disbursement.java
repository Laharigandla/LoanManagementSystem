package com.lms.loan.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lms.loan.enum_.DisbursementMode;
import com.lms.loan.enum_.DisbursementStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Document(collection = "disbursements")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
//resolved1
public class



Disbursement {

    @Id
    private String disbursementId;

    private String loanId;

    private String customerId;

    private String customerName;

    private String applicationId;

    private BigDecimal amount;

    private DisbursementMode mode; // NEFT, RTGS, IMPS, CHEQUE, DD

    private DisbursementStatus status; // PENDING, PROCESSING, DISBURSED, FAILED, CANCELLED

    private LocalDate requestedDate;

    private LocalDate disbursedDate;

    // Bank account details
    private String accountHolderName;

    private String accountNumber;

    private String ifscCode;

    private String bankName;

    private String branchName;

    // Payment gateway / transaction references
    private String transactionReference;

    private String utrNumber; // Unique Transaction Reference for NEFT/RTGS/IMPS

    private String chequeNumber; // For CHEQUE mode

    private String ddNumber; // For DD mode

    // Failure tracking
    private String failureReason;

    private Integer retryCount;

    private Integer maxRetries;

    // Approval tracking
    private String approvedBy;

    private LocalDate approvedDate;

    private String rejectedBy;

    private LocalDate rejectedDate;

    private String rejectionReason;

    // Remarks
    private String remarks;

    // Audit fields
    @CreatedDate
    private Instant createdAt;

    @CreatedBy
    private String createdBy;

    @LastModifiedDate
    private Instant updatedAt;

    @LastModifiedBy
    private String updatedBy;
}
