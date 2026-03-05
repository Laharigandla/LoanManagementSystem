package com.lms.loan.exception;

import com.lms.loan.constant.ErrorConstants;
//resolved1
public class DuplicateKycException extends RuntimeException {

    public DuplicateKycException(String customerId) {
        super(String.format(ErrorConstants.MSG_KYC_ALREADY_EXISTS, customerId));
    }
}