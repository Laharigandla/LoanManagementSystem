package com.lms.loan.security.validator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordValidatorTest {

    private final PasswordValidator validator = new PasswordValidator();

    @Test
    void isValid_validPassword_returnsTrue() {
        assertTrue(validator.isValid("Abcd@1234"));
    }

    @Test
    void isValid_missingUppercase_returnsFalse() {
        assertFalse(validator.isValid("abcd@1234"));
    }
}
