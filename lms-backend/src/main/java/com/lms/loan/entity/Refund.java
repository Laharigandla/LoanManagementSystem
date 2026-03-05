package com.lms.loan.entity;

import com.lms.loan.enum_.RefundStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

@Document(collection = "refunds")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Refund {

    @Id
    private String refundId;

    @Indexed(unique = true)
    private String stripeRefundId;

    @Indexed
    private String paymentId;

    @Indexed
    private String stripeChargeId;

    private BigDecimal amount;
    private String currency;

    @Indexed
    private RefundStatus status;

    private String reason;
    private String notes;

    @Indexed
    private Instant createdAt;
    private Instant succeededAt;

    private String initiatedBy;
    private Instant updatedAt;
}
