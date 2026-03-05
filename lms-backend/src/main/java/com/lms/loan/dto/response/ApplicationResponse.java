package com.lms.loan.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.lms.loan.enum_.ApplicationStatus;
import com.lms.loan.enum_.LoanPurpose;

import lombok.Builder;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
//resolved1
public class ApplicationResponse {

    private String id; // Application ID

    // 🔥 FIXED: Changed from Long to String
    private String customerId; // ✅ Now matches Customer.customerId

    private String customerName;
    private String customerEmail;
    private String customerPhone;

    private BigDecimal requestedAmount;
    private Integer requestedTenure;

    private LoanPurpose purpose;
    private String purposeDescription;

    private BigDecimal monthlyIncome;
    private String employmentType;
    private String employerName;
    private Integer creditScore;
    private String accountHolderName;
    private String accountNumber;
    private String ifscCode;
    private String bankName;
    private String branchName;

    private ApplicationStatus status;

    private String remarks;
    private String rejectionReason;

    private LocalDate appliedDate;
    private LocalDate reviewedDate;
    private LocalDate approvedDate;

    private BigDecimal approvedAmount;
    private Integer approvedTenure;
    private BigDecimal approvedInterestRate;

    private String loanId; // Set when approved

    private String createdBy;
    private String reviewedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Map<String, Object> productDetails;
}
