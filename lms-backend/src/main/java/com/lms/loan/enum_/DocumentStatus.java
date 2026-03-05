package com.lms.loan.enum_;

public enum DocumentStatus {
    UPLOADED,           // Just uploaded, pending verification
    PENDING_REVIEW,     // Submitted for review
    VERIFIED,           // Verified and approved
    REJECTED,           // Rejected during verification
    EXPIRED,            // Document expired
    ARCHIVED            // Archived after loan closure
}