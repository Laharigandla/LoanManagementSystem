package com.lms.loan.exception;
//resolved1
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class KycNotFoundException extends RuntimeException {

    public KycNotFoundException(String message) {
        super(message);
    }
}