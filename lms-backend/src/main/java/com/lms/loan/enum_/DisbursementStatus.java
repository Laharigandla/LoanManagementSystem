package com.lms.loan.enum_;
//resolved1
public enum DisbursementStatus {
    PENDING,       // Disbursement requested, waiting for approval
    APPROVED,      // Approved by manager, ready for processing
    PROCESSING,    // Payment gateway processing
    DISBURSED,     // Successfully disbursed to customer account
    FAILED,        // Payment failed
    CANCELLED,     // Cancelled by admin
    REJECTED       // Rejected by approver
}