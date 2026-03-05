    package com.lms.loan.exception;
    //resolved
    public class DisbursementNotFoundException extends RuntimeException {

        public DisbursementNotFoundException(String disbursementId) {
            super("Disbursement not found with ID: " + disbursementId);
        }
    }