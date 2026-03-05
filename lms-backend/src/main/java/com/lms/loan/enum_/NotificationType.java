package com.lms.loan.enum_;

public enum NotificationType {
    // Application related
    APPLICATION_SUBMITTED("Application Submitted", "Your loan application has been submitted successfully"),
    APPLICATION_APPROVED("Application Approved", "Your loan application has been approved"),
    APPLICATION_REJECTED("Application Rejected", "Your loan application has been rejected"),
    APPLICATION_UNDER_REVIEW("Under Review", "Your loan application is under review"),

    // Loan related
    LOAN_SANCTIONED("Loan Sanctioned", "Your loan has been sanctioned"),
    LOAN_DISBURSED("Loan Disbursed", "Your loan amount has been disbursed"),
    DISBURSEMENT_PENDING("Disbursement Pending", "Your disbursement request is pending approval"),
    DISBURSEMENT_APPROVED("Disbursement Approved", "Your disbursement request has been approved"),
    DISBURSEMENT_REJECTED("Disbursement Rejected", "Your disbursement request has been rejected"),
    LOAN_CLOSED("Loan Closed", "Your loan has been closed successfully"),

    // Payment related
    PAYMENT_SUCCESS("Payment Successful", "Your payment has been processed successfully"),
    PAYMENT_FAILED("Payment Failed", "Your payment has failed"),
    PAYMENT_PENDING("Payment Pending", "Your payment is being processed"),

    // EMI related
    EMI_DUE_REMINDER("EMI Due Reminder", "Your EMI payment is due soon"),
    EMI_OVERDUE("EMI Overdue", "Your EMI payment is overdue"),
    EMI_PAID("EMI Paid", "Your EMI has been paid successfully"),

    // KYC related
    KYC_SUBMITTED("KYC Submitted", "Your KYC documents have been submitted"),
    KYC_VERIFIED("KYC Verified", "Your KYC has been verified successfully"),
    KYC_REJECTED("KYC Rejected", "Your KYC has been rejected"),
    KYC_PENDING("KYC Pending", "Your KYC verification is pending"),

    // Document related
    DOCUMENT_UPLOADED("Document Uploaded", "Your document has been uploaded successfully"),
    DOCUMENT_VERIFIED("Document Verified", "Your document has been verified"),
    DOCUMENT_REJECTED("Document Rejected", "Your document has been rejected"),
    DOCUMENT_REQUIRED("Document Required", "Please upload the required documents"),

    // Account related
    ACCOUNT_CREATED("Account Created", "Your account has been created successfully"),
    PASSWORD_CHANGED("Password Changed", "Your password has been changed successfully"),
    PROFILE_UPDATED("Profile Updated", "Your profile has been updated successfully"),

    // Security related
    LOGIN_SUSPICIOUS("Suspicious Login", "A suspicious login attempt was detected"),
    ACCOUNT_LOCKED("Account Locked", "Your account has been locked"),
    ACCOUNT_UNLOCKED("Account Unlocked", "Your account has been unlocked"),

    // General
    SYSTEM_MAINTENANCE("System Maintenance", "System maintenance scheduled"),
    GENERAL_ANNOUNCEMENT("Announcement", "New announcement"),
    WELCOME("Welcome", "Welcome to our loan management system");

    private final String defaultTitle;
    private final String defaultMessage;

    NotificationType(String defaultTitle, String defaultMessage) {
        this.defaultTitle = defaultTitle;
        this.defaultMessage = defaultMessage;
    }

    public String getDefaultTitle() {
        return defaultTitle;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
