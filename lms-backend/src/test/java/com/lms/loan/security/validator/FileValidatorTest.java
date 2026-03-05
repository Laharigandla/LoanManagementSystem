package com.lms.loan.security.validator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

class FileValidatorTest {

    private FileValidator validator;

    @BeforeEach
    void setUp() {
        validator = new FileValidator();
        ReflectionTestUtils.setField(validator, "maxFileSize", 5L * 1024 * 1024);
        ReflectionTestUtils.setField(validator, "allowedTypes", "application/pdf,image/png,image/jpeg");
    }

    @Test
    void isValidFile_pdfUnderLimit_returnsTrue() {
        MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "application/pdf", "abc".getBytes());
        assertTrue(validator.isValidFile(file));
    }

    @Test
    void isValidFile_wrongMimeType_returnsFalse() {
        MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "text/plain", "abc".getBytes());
        assertFalse(validator.isValidFile(file));
    }
}
