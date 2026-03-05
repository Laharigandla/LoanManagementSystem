package com.lms.loan.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.lms.loan.entity.Documents;
import com.lms.loan.enum_.DocumentStatus;
import com.lms.loan.exception.InvalidDocumentException;

class DocumentAccessValidatorTest {

    private final DocumentAccessValidator validator = new DocumentAccessValidator();

    @Test
    void validateAccess_adminAllowed() {
        Documents doc = Documents.builder().documentId("D1").customerId("C1").build();
        assertDoesNotThrow(() -> validator.validateAccess(doc, "A1", "ADMIN"));
    }

    @Test
    void validateAccess_customerOtherDocumentDenied() {
        Documents doc = Documents.builder().documentId("D1").customerId("C1").build();
        assertThrows(InvalidDocumentException.class, () -> validator.validateAccess(doc, "C2", "CUSTOMER"));
    }

    @Test
    void validateDeleteAccess_verifiedByCustomerDenied() {
        Documents doc = Documents.builder()
                .documentId("D1")
                .customerId("C1")
                .status(DocumentStatus.VERIFIED)
                .build();

        assertThrows(InvalidDocumentException.class, () -> validator.validateDeleteAccess(doc, "C1", "CUSTOMER"));
    }
}
