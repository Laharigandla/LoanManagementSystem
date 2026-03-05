package com.lms.loan.constant;

import java.util.Set;

public final class DocumentConstants {

    private DocumentConstants() {
        throw new UnsupportedOperationException("This is a utility class");
    }

    // File size limits
    public static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10 MB
    public static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024; // 5 MB
    public static final long MAX_PDF_SIZE = 10 * 1024 * 1024; // 10 MB

    // Allowed file types
    public static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png"
    );

    public static final Set<String> ALLOWED_PDF_TYPES = Set.of(
            "application/pdf"
    );

    public static final Set<String> ALLOWED_DOCUMENT_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "application/pdf"
    );

    // File extensions
    public static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".jpg",
            ".jpeg",
            ".png",
            ".pdf"
    );

    // Storage paths - SECURE
    public static final String BASE_UPLOAD_DIR = "secure-documents"; // Outside web root
    public static final String TEMP_DIR = "temp-uploads";

    // Document retention
    public static final int DOCUMENT_RETENTION_YEARS = 7;

    // Error messages
    public static final String ERROR_FILE_TOO_LARGE = "File size exceeds maximum allowed size of ";
    public static final String ERROR_INVALID_FILE_TYPE = "Invalid file type. Allowed types: ";
    public static final String ERROR_FILE_EMPTY = "Uploaded file is empty";
    public static final String ERROR_DOCUMENT_NOT_FOUND = "Document not found with ID: ";
    public static final String ERROR_UPLOAD_FAILED = "Failed to upload document: ";
    public static final String ERROR_DOWNLOAD_FAILED = "Failed to download document: ";
    public static final String ERROR_DELETE_FAILED = "Failed to delete document: ";
    public static final String ERROR_ACCESS_DENIED = "Access denied to document: ";
    public static final String ERROR_INVALID_PATH = "Invalid file path detected";

    // Security
    public static final int MAX_PATH_LENGTH = 255;
    public static final String[] FORBIDDEN_PATH_SEQUENCES = {"..", "~", "\\", "//", ":"};
}