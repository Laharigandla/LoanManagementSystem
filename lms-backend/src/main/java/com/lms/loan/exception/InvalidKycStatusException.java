package com.lms.loan.exception;
//resolved1
public class InvalidKycStatusException extends RuntimeException {

    public InvalidKycStatusException(String currentStatus, String requestedStatus) {
        super(String.format("Invalid KYC status transition from %s to %s", currentStatus, requestedStatus));
    }
}