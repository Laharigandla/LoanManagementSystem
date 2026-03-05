package com.lms.loan.exception;

import com.lms.loan.constant.ErrorConstants;
//resolved1
public class DuplicateCustomerException extends RuntimeException {

    public DuplicateCustomerException(String email) {
        super(String.format(ErrorConstants.MSG_CUSTOMER_EMAIL_EXISTS, email));
    }
}