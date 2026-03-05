package com.lms.loan.enum_;

/**
 * Loan lifecycle status
 * SANCTIONED: Loan approved but not yet disbursed
 * ACTIVE: Loan disbursed and repayment schedule active
 * CLOSED: Loan fully repaid or closed
 * FORECLOSED: Loan closed via foreclosure settlement
 */
public enum LoanStatus {
    SANCTIONED,  // Loan approved, awaiting disbursement
    ACTIVE,      // Loan disbursed, repayments in progress
    CLOSED,      // Loan fully paid via regular repayments
    FORECLOSED   // Loan closed via foreclosure
}
