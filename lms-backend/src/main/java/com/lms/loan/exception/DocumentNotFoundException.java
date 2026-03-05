package com.lms.loan.exception;

public class DocumentNotFoundException extends RuntimeException {

    public DocumentNotFoundException(String message) {
        super(message);
    }

    public DocumentNotFoundException(String documentId, String customerId) {
        super(String.format("Document not found with ID: %s for customer: %s",
                documentId, customerId));
    }
}