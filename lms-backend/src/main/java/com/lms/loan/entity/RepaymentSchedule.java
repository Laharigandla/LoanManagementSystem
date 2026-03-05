package com.lms.loan.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lms.loan.enum_.RepaymentStatus;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Document(collection = "repayment_schedule")
@CompoundIndexes({
        @CompoundIndex(name = "loan_emi_idx", def = "{'loanId': 1, 'emiNumber': 1}", unique = true)
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
//resolved1
public class RepaymentSchedule {

    @Id
    private String scheduleId;

    @NotBlank(message = "Loan ID is required")
    @Indexed
    private String loanId;

    @NotNull(message = "EMI number is required")
    @Min(value = 1, message = "EMI number must be at least 1")
    private Integer emiNumber;

    @NotNull(message = "Due date is required")
    @Indexed
    private LocalDate dueDate;

    @NotNull(message = "EMI amount is required")
    @DecimalMin(value = "0.01", message = "EMI amount must be greater than zero")
    private BigDecimal emiAmount;

    // Principal component of EMI
    private BigDecimal principalAmount;

    // Interest component of EMI
    private BigDecimal interestAmount;

    // Outstanding principal after this EMI
    private BigDecimal outstandingPrincipal;

    @NotNull(message = "Status is required")
    @Indexed
    private RepaymentStatus status;

    // Payment tracking
    private LocalDate paidDate;

    @Builder.Default
    private BigDecimal paidAmount = BigDecimal.ZERO;

    // Reference to last successful transaction
    private String lastTransactionId;

    // Penalty for late payment
    @Builder.Default
    private BigDecimal penaltyAmount = BigDecimal.ZERO;

    // Total amount due (EMI + penalty)
    private BigDecimal totalDue;

    // Audit fields
    private String createdBy;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    private String updatedBy;

    /**
     * Mark EMI as paid with transaction reference
     */
    public void markAsPaid(BigDecimal amount, String transactionId, LocalDate paymentDate, String paidBy) {
        this.status = RepaymentStatus.PAID;
        this.paidAmount = amount;
        this.paidDate = paymentDate;
        this.lastTransactionId = transactionId;
        this.updatedBy = paidBy;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Calculate total due including penalties
     */
    public BigDecimal calculateTotalDue() {
        return emiAmount.add(penaltyAmount != null ? penaltyAmount : BigDecimal.ZERO);
    }
}