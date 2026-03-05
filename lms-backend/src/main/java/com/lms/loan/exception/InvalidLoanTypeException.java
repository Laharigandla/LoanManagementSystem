package com.lms.loan.exception;

import com.lms.loan.enum_.LoanType;

public class InvalidLoanTypeException extends RuntimeException {

    public InvalidLoanTypeException(LoanType loanType) {
        super("Invalid or unsupported loan type: " + loanType);
    }
}
