package com.lms.loan.exception;

public class DocumentSizeLimitExceededException extends RuntimeException {

    public DocumentSizeLimitExceededException(String message) {
        super(message);
    }

    public DocumentSizeLimitExceededException(long fileSize, long maxSize) {
        super(String.format("File size %d bytes exceeds maximum allowed size %d bytes",
                fileSize, maxSize));
    }
}