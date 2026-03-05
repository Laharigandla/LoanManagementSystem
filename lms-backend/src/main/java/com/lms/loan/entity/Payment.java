package com.lms.loan.entity;

import com.lms.loan.enum_.PaymentMethod;
import com.lms.loan.enum_.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

@Document(collection = "payments")
@CompoundIndexes({
        @CompoundIndex(name = "customer_loan_idx", def = "{'customerId': 1, 'loanId': 1, 'createdAt': -1}"),
        @CompoundIndex(name = "status_date_idx", def = "{'status': 1, 'createdAt': -1}")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    private String paymentId;

    @Indexed(unique = true)
    private String stripePaymentIntentId;

    @Indexed(unique = true)
    private String stripeCheckoutSessionId;

    @Indexed
    private String stripeChargeId;
    private String stripeCustomerId;

    @Indexed
    private String customerId;

    @Indexed
    private String loanId;

    private String emiScheduleId;

    private BigDecimal amount;
    private String currency;

    @Indexed
    private PaymentStatus status;
    private PaymentMethod method;
    private String receipt;

    private String description;
    private String purpose;

    private String customerName;
    private String customerEmail;
    private String customerPhone;

    @Indexed
    private Instant createdAt;
    private Instant succeededAt;
    private Instant failedAt;
    private Instant cancelledAt;

    private String errorCode;
    private String errorMessage;
    private String cardBrand;
    private String cardLast4;
    private String receiptUrl;

    private String clientSecret;

    private Boolean refunded;
    private BigDecimal refundedAmount;

    private String notes;
    private String ipAddress;
    private String userAgent;

    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;
}
