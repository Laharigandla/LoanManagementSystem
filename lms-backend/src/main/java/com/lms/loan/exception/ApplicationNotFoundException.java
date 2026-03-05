package com.lms.loan.exception;

import com.lms.loan.constant.ErrorConstants;
//resolved1
public class ApplicationNotFoundException extends RuntimeException {

    public ApplicationNotFoundException(String id) {
        super(String.format(ErrorConstants.MSG_APPLICATION_NOT_FOUND, id));
    }
}