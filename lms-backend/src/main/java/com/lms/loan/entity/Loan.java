package com.lms.loan.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lms.loan.enum_.LoanStatus;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Document(collection = "loans")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
//resolved1
public class Loan {

    @Id
    private String loanId;

    @NotBlank(message = "Application ID is required")
    @Indexed(unique = true)
    private String applicationId;

    @NotBlank(message = "Customer ID is required")
    @Indexed
    private String customerId;

    private String customerName;

    @NotNull(message = "Approved amount is required")
    @DecimalMin(value = "10000.00", message = "Minimum loan amount is ₹10,000")
    private BigDecimal approvedAmount;

    @NotNull(message = "Interest rate is required")
    @DecimalMin(value = "1.0", message = "Interest rate must be at least 1%")
    private BigDecimal interestRate;

    @NotNull(message = "Tenure is required")
    @Min(value = 6, message = "Minimum tenure is 6 months")
    private Integer tenureMonths;

    @NotNull(message = "Loan status is required")
    @Indexed
    private LoanStatus status;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    @NotNull(message = "End date is required")
    private LocalDate endDate;

    // Disbursement fields
    private String disbursementId;

    private LocalDate disbursementDate;

    private String accountHolderName;

    private String accountNumber;

    private String ifscCode;

    private String bankName;

    private String branchName;

    // Outstanding principal (updated after each payment)
    @Builder.Default
    private BigDecimal outstandingPrincipal = BigDecimal.ZERO;

    // Total amount paid so far
    @Builder.Default
    private BigDecimal totalPaid = BigDecimal.ZERO;

    // Total penalty charged
    @Builder.Default
    private BigDecimal totalPenalty = BigDecimal.ZERO;

    // Audit fields
    private String createdBy;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    private String updatedBy;

    /**
     * Update loan after payment
     */
    public void recordPayment(BigDecimal principalPaid, BigDecimal penaltyPaid) {
        BigDecimal safeOutstanding = this.outstandingPrincipal != null ? this.outstandingPrincipal : BigDecimal.ZERO;
        BigDecimal safeTotalPaid = this.totalPaid != null ? this.totalPaid : BigDecimal.ZERO;
        BigDecimal safePenalty = this.totalPenalty != null ? this.totalPenalty : BigDecimal.ZERO;
        BigDecimal safePrincipalPaid = principalPaid != null ? principalPaid : BigDecimal.ZERO;
        BigDecimal safePenaltyPaid = penaltyPaid != null ? penaltyPaid : BigDecimal.ZERO;

        this.outstandingPrincipal = safeOutstanding.subtract(safePrincipalPaid);
        this.totalPaid = safeTotalPaid.add(safePrincipalPaid);
        this.totalPenalty = safePenalty.add(safePenaltyPaid);

        // Auto-close loan if fully paid
        if (this.outstandingPrincipal.compareTo(BigDecimal.ZERO) <= 0) {
            this.outstandingPrincipal = BigDecimal.ZERO;
            this.status = LoanStatus.CLOSED;
        }
    }
}
