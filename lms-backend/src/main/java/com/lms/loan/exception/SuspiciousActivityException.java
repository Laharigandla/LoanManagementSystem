package com.lms.loan.exception;

public class SuspiciousActivityException extends RuntimeException {
    public SuspiciousActivityException(String message) {
        super(message);
    }
}
