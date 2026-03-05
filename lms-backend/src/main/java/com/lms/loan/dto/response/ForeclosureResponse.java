package com.lms.loan.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.lms.loan.enum_.ForeclosureStatus;
import com.lms.loan.enum_.PaymentMode;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ForeclosureResponse {

    private String foreclosureId;
    private String loanId;
    private String customerId;
    private BigDecimal outstandingAmount;
    private BigDecimal paidAmount;
    private BigDecimal accruedInterest;
    private BigDecimal foreclosureCharges;
    private BigDecimal pendingDues;
    private BigDecimal penaltyDues;
    private BigDecimal foreclosureChargeRate;
    private ForeclosureStatus status;
    private PaymentMode paymentMode;
    private LocalDate requestedDate;
    private LocalDate processedDate;
    private String transactionReference;
    private String remarks;
    private LocalDateTime createdAt;
}
