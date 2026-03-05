package com.lms.loan.security.validator;


import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class PasswordValidator {

    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 20;

    private static final Pattern UPPERCASE_PATTERN = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE_PATTERN = Pattern.compile("[a-z]");
    private static final Pattern DIGIT_PATTERN = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL_CHAR_PATTERN = Pattern.compile("[!@#$%^&*(),.?\":{}|<>]");

    public boolean isValid(String password) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            return false;
        }

        return UPPERCASE_PATTERN.matcher(password).find() &&
                LOWERCASE_PATTERN.matcher(password).find() &&
                DIGIT_PATTERN.matcher(password).find() &&
                SPECIAL_CHAR_PATTERN.matcher(password).find();
    }

    public String getValidationMessage() {
        return "Password must be 8-20 characters long and contain at least one uppercase letter, " +
                "one lowercase letter, one digit, and one special character (!@#$%^&*(),.?\":{}|<>)";
    }
}