package com.lms.loan.constant;

public final class ErrorConstants {

    private ErrorConstants() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    // Error Codes
    public static final String CUSTOMER_NOT_FOUND = "CUSTOMER_NOT_FOUND";
    public static final String CUSTOMER_DUPLICATE = "CUSTOMER_DUPLICATE";
    public static final String KYC_NOT_FOUND = "KYC_NOT_FOUND";
    public static final String KYC_DUPLICATE = "KYC_DUPLICATE";
    public static final String KYC_INVALID_STATUS = "KYC_INVALID_STATUS";
    public static final String APPLICATION_NOT_FOUND = "APPLICATION_NOT_FOUND";
    public static final String APPLICATION_DUPLICATE = "APPLICATION_DUPLICATE";
    public static final String APPLICATION_INVALID_STATE = "APPLICATION_INVALID_STATE";
    public static final String LOAN_NOT_FOUND = "LOAN_NOT_FOUND";
    public static final String LOAN_INVALID_STATE = "LOAN_INVALID_STATE";
    public static final String SCHEDULE_NOT_FOUND = "SCHEDULE_NOT_FOUND";
    public static final String TRANSACTION_NOT_FOUND = "TRANSACTION_NOT_FOUND";
    public static final String TRANSACTION_INVALID = "TRANSACTION_INVALID";
    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String INTERNAL_SERVER_ERROR = "INTERNAL_SERVER_ERROR";

    // Error Messages
    public static final String MSG_CUSTOMER_NOT_FOUND = "Customer not found with ID: %s";
    public static final String MSG_CUSTOMER_EMAIL_EXISTS = "Customer already exists with email: %s";
    public static final String MSG_KYC_NOT_FOUND = "KYC record not found with ID: %s";
    public static final String MSG_KYC_NOT_FOUND_FOR_CUSTOMER = "No KYC found for customer ID: %s";
    public static final String MSG_KYC_ALREADY_EXISTS = "KYC already exists for customer ID: %s";
    public static final String MSG_KYC_NOT_VERIFIED = "KYC must be APPROVED before applying for a loan";
    public static final String MSG_APPLICATION_NOT_FOUND = "Application not found with ID: %s";
    public static final String MSG_APPLICATION_DUPLICATE = "A PENDING application already exists for this customer";
    public static final String MSG_APPLICATION_ALREADY_FINALIZED = "Application already finalized with status: %s";
    public static final String MSG_LOAN_NOT_FOUND = "Loan not found with ID: %s";
    public static final String MSG_LOAN_ALREADY_EXISTS = "Loan already exists for application ID: %s";
    public static final String MSG_LOAN_ALREADY_CLOSED = "Cannot update CLOSED loan. Current status: %s";
    public static final String MSG_SCHEDULE_NOT_FOUND = "Repayment schedule not found with ID: %s";
    public static final String MSG_SCHEDULE_ALREADY_PAID = "EMI already paid for schedule ID: %s";
    public static final String MSG_TRANSACTION_NOT_FOUND = "Transaction not found with ID: %s";
    public static final String MSG_TRANSACTION_AMOUNT_MISMATCH = "Transaction amount %.2f does not match EMI amount %.2f";
    public static final String MSG_INVALID_PAYMENT_AMOUNT = "Payment amount must be greater than zero";
    //resolved1
}
