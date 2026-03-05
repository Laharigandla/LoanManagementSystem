package com.lms.loan.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lms.loan.enum_.ForeclosureStatus;
import com.lms.loan.enum_.PaymentMode;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Document(collection = "foreclosures")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Foreclosure {

    @Id
    private String foreclosureId;

    @Indexed
    private String loanId;

    @Indexed
    private String customerId;

    private BigDecimal outstandingAmount;

    private BigDecimal paidAmount;

    private BigDecimal accruedInterest;

    private BigDecimal foreclosureCharges;

    private BigDecimal pendingDues;

    private BigDecimal penaltyDues;

    private BigDecimal foreclosureChargeRate;

    @Indexed
    private ForeclosureStatus status;

    private PaymentMode paymentMode;

    private LocalDate requestedDate;

    private LocalDate processedDate;

    private String transactionReference;

    private String remarks;

    private String idempotencyKey;

    private String createdBy;

    @CreatedDate
    private LocalDateTime createdAt;

    private String updatedBy;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
