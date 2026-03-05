package com.lms.loan.util;

import com.lms.loan.constant.DocumentConstants;
import com.lms.loan.enum_.DocumentType;
import com.lms.loan.exception.InvalidDocumentException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@Slf4j
public final class DocumentValidator {

    private DocumentValidator() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Validate document upload
     */
    public static void validateUpload(MultipartFile file, DocumentType documentType) {

        // Basic file validation
        FileUtil.validateFile(file, DocumentConstants.MAX_FILE_SIZE);

        // Type-specific validation
        switch (documentType) {
            case PHOTOGRAPH, SIGNATURE -> validateImageDocument(file);
            case AADHAR_CARD, PAN_CARD, PASSPORT, DRIVING_LICENSE ->
                    validateKycDocument(file);
            case PROPERTY_PAPERS, SALE_AGREEMENT ->
                    validatePropertyDocument(file);
            default -> log.debug("No specific validation for: {}", documentType);
        }
    }

    /**
     * Validate image document
     */
    private static void validateImageDocument(MultipartFile file) {
        if (!DocumentConstants.ALLOWED_IMAGE_TYPES.contains(file.getContentType())) {
            throw new InvalidDocumentException(
                    "Image documents must be JPEG or PNG format");
        }

        if (file.getSize() > DocumentConstants.MAX_IMAGE_SIZE) {
            throw new InvalidDocumentException(
                    "Image size exceeds maximum allowed size of " +
                            FileUtil.formatFileSize(DocumentConstants.MAX_IMAGE_SIZE));
        }
    }

    /**
     * Validate KYC document
     */
    private static void validateKycDocument(MultipartFile file) {
        String contentType = file.getContentType();

        if (!DocumentConstants.ALLOWED_IMAGE_TYPES.contains(contentType) &&
                !DocumentConstants.ALLOWED_PDF_TYPES.contains(contentType)) {
            throw new InvalidDocumentException(
                    "KYC documents must be PDF, JPEG, or PNG format");
        }
    }

    /**
     * Validate property document
     */
    private static void validatePropertyDocument(MultipartFile file) {
        if (!DocumentConstants.ALLOWED_PDF_TYPES.contains(file.getContentType())) {
            throw new InvalidDocumentException(
                    "Property documents must be in PDF format");
        }

        if (file.getSize() > DocumentConstants.MAX_PDF_SIZE) {
            throw new InvalidDocumentException(
                    "PDF size exceeds maximum allowed size of " +
                            FileUtil.formatFileSize(DocumentConstants.MAX_PDF_SIZE));
        }
    }

    /**
     * Validate expiry date
     */
    public static void validateExpiryDate(LocalDate expiryDate, DocumentType documentType) {
        if (expiryDate == null) {
            return;
        }

        if (expiryDate.isBefore(LocalDate.now())) {
            throw new InvalidDocumentException(
                    "Document has already expired on: " + expiryDate);
        }

        // Type-specific expiry validation
        if (documentType == DocumentType.PASSPORT) {
            LocalDate maxExpiry = LocalDate.now().plusYears(10);
            if (expiryDate.isAfter(maxExpiry)) {
                throw new InvalidDocumentException(
                        "Passport expiry date cannot be more than 10 years from now");
            }
        }
    }
}