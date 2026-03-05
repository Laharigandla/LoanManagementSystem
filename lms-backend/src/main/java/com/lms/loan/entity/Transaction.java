package com.lms.loan.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lms.loan.enum_.PaymentMode;
import com.lms.loan.enum_.TransactionStatus;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Transaction entity representing payment events for loan repayments
 * Follows BFS-grade design principles:
 * - Separates obligation (schedule) from payment event (transaction)
 * - Supports retries, failures, and full auditability
 * - Multiple transactions can reference same schedule (retry scenarios)
 */
@Document(collection = "transactions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
//resolved1
public class Transaction {

    @Id
    private String transactionId;

    @Indexed(unique = true)
    private String idempotencyKey;

    @NotBlank(message = "Loan ID is required")
    @Indexed
    private String loanId;

    @NotBlank(message = "Schedule ID is required")
    @Indexed
    private String scheduleId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    @NotNull(message = "Payment mode is required")
    private PaymentMode mode;

    @NotNull(message = "Transaction status is required")
    @Indexed
    private TransactionStatus status;

    @CreatedDate
    @Indexed
    private LocalDateTime transactionDate;

    // Payment gateway reference (for reconciliation)
    private String paymentGatewayReference;

    // Bank transaction reference (UTR/RRN)
    private String bankReference;

    // Failure reason (if status = FAILED)
    private String failureReason;

    // Remarks
    private String remarks;

    @Builder.Default
    private boolean suspicious = false;

    private String suspiciousReason;

    // Audit fields
    private String createdBy;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    private String updatedBy;
}
