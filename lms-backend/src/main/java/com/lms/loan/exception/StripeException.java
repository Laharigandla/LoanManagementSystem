package com.lms.loan.exception;

public class StripeException extends RuntimeException {

    public StripeException(String message) {
        super(message);
    }

    public StripeException(String message, Throwable cause) {
        super(message, cause);
    }
}