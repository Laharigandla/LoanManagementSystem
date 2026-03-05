package com.lms.loan.enum_;
//resolved1
public enum TransactionStatus {
    INITIATED,      // Transaction created and submitted to gateway
    SUCCESS,        // Payment successful
    FAILED,         // Payment failed
    RETRY_PENDING,  // Failed transaction marked for retry
    REVERSED        // Payment reversed/refunded
}
