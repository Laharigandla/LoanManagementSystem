package com.lms.loan.enum_;
//resolved1
public enum KycStatus {
    DRAFT,
    SUBMITTED,
    UNDER_REVIEW,
    REJECTED,
    APPROVED,
    // Legacy persisted values kept for backward compatibility.
    PENDING,
    VERIFIED;

    public boolean isLegacyPendingEquivalent() {
        return this == SUBMITTED || this == UNDER_REVIEW || this == PENDING;
    }

    public boolean isApprovedEquivalent() {
        return this == APPROVED || this == VERIFIED;
    }
}
