package com.lms.loan.enum_;

public enum DocumentType {
    // KYC Documents
    AADHAR_CARD("Aadhar Card", "KYC"),
    PAN_CARD("PAN Card", "KYC"),
    PASSPORT("Passport", "KYC"),
    DRIVING_LICENSE("Driving License", "KYC"),
    VOTER_ID("Voter ID", "KYC"),

    // Address Proof
    UTILITY_BILL("Utility Bill", "ADDRESS_PROOF"),
    RENT_AGREEMENT("Rent Agreement", "ADDRESS_PROOF"),
    PROPERTY_TAX_RECEIPT("Property Tax Receipt", "ADDRESS_PROOF"),

    // Income Proof
    SALARY_SLIP("Salary Slip", "INCOME_PROOF"),
    BANK_STATEMENT("Bank Statement", "INCOME_PROOF"),
    ITR("Income Tax Return", "INCOME_PROOF"),
    FORM_16("Form 16", "INCOME_PROOF"),
    EMPLOYMENT_LETTER("Employment Letter", "INCOME_PROOF"),

    // Business Documents
    GST_CERTIFICATE("GST Certificate", "BUSINESS_PROOF"),
    BUSINESS_REGISTRATION("Business Registration", "BUSINESS_PROOF"),
    BALANCE_SHEET("Balance Sheet", "BUSINESS_PROOF"),
    PROFIT_LOSS_STATEMENT("Profit & Loss Statement", "BUSINESS_PROOF"),

    // Property Documents
    PROPERTY_PAPERS("Property Papers", "PROPERTY_PROOF"),
    SALE_AGREEMENT("Sale Agreement", "PROPERTY_PROOF"),
    ENCUMBRANCE_CERTIFICATE("Encumbrance Certificate", "PROPERTY_PROOF"),
    PROPERTY_VALUATION_REPORT("Property Valuation Report", "PROPERTY_PROOF"),
    NOC("No Objection Certificate", "PROPERTY_PROOF"),

    // Loan Specific
    LOAN_APPLICATION_FORM("Loan Application Form", "LOAN_DOCUMENTS"),
    DISBURSEMENT_AUTHORIZATION("Disbursement Authorization", "LOAN_DOCUMENTS"),
    LOAN_AGREEMENT("Loan Agreement", "LOAN_DOCUMENTS"),

    // Other
    PHOTOGRAPH("Photograph", "OTHER"),
    SIGNATURE("Signature", "OTHER"),
    CANCELLED_CHEQUE("Cancelled Cheque", "OTHER"),
    OTHER("Other Document", "OTHER");

    private final String displayName;
    private final String category;

    DocumentType(String displayName, String category) {
        this.displayName = displayName;
        this.category = category;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCategory() {
        return category;
    }
}