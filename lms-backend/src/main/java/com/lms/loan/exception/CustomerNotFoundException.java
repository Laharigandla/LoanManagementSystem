package com.lms.loan.exception;

import com.lms.loan.constant.ErrorConstants;
//resolved1
public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(String customerId) {
        super(String.format(ErrorConstants.MSG_CUSTOMER_NOT_FOUND, customerId));
    }
}