package com.lms.loan.enum_;

public enum DocumentCategory {
    KYC("KYC Documents"),
    ADDRESS_PROOF("Address Proof"),
    INCOME_PROOF("Income Proof"),
    BUSINESS_PROOF("Business Documents"),
    PROPERTY_PROOF("Property Documents"),
    LOAN_DOCUMENTS("Loan Documents"),
    OTHER("Other Documents");

    private final String displayName;

    DocumentCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}