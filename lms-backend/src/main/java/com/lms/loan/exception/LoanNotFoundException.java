package com.lms.loan.exception;
//resolved1
import com.lms.loan.constant.ErrorConstants;

public class LoanNotFoundException extends RuntimeException {

    public LoanNotFoundException(String loanId) {
        super(String.format(ErrorConstants.MSG_LOAN_NOT_FOUND, loanId));
    }
}
