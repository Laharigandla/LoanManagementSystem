package com.lms.loan.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.lms.loan.enum_.PaymentMode;
import com.lms.loan.enum_.TransactionStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
//resolved1
public class TransactionResponse {

    private String transactionId;
    private String loanId;
    private String customerId;
    private String customerName;
    private String scheduleId;
    private BigDecimal amount;
    private PaymentMode mode;
    private TransactionStatus status;
    private LocalDateTime transactionDate;
    private String paymentGatewayReference;
    private String bankReference;
    private String failureReason;
    private String remarks;
    private boolean suspicious;
    private String suspiciousReason;
}
