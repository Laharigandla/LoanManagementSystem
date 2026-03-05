    package com.lms.loan.exception;
    //resolved
    public class DuplicateDisbursementException extends RuntimeException {

        public DuplicateDisbursementException(String loanId) {
            super("Disbursement already exists for loan ID: " + loanId);
        }
    }