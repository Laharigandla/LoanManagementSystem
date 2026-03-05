package com.lms.loan.security;

import com.lms.loan.entity.Documents;
import com.lms.loan.exception.InvalidDocumentException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class DocumentAccessValidator {

    /**
     * Validate if user has access to document
     * In production, this should check against user's role and permissions
     */
    public void validateAccess(Documents document, String userId, String userRole) {

        // ADMIN can access all documents
        if ("ADMIN".equals(userRole) || "MANAGER".equals(userRole)) {
            log.debug("Admin/Manager access granted for document: {}",
                    document.getDocumentId());
            return;
        }

        // CUSTOMER can only access their own documents
        if ("CUSTOMER".equals(userRole)) {
            if (!document.getCustomerId().equals(userId)) {
                log.warn("Access denied: Customer {} tried to access document of customer {}",
                        userId, document.getCustomerId());
                throw new InvalidDocumentException(
                        "Access denied: You can only access your own documents");
            }
            log.debug("Customer access granted for own document: {}",
                    document.getDocumentId());
            return;
        }

        // Default: deny access
        log.warn("Access denied: Unknown role {} for user {}", userRole, userId);
        throw new InvalidDocumentException("Access denied to document");
    }

    /**
     * Check if document can be deleted by user
     */
    public void validateDeleteAccess(Documents document, String userId, String userRole) {

        // Only ADMIN can delete verified documents
        if (document.getStatus() == com.lms.loan.enum_.DocumentStatus.VERIFIED) {
            if (!"ADMIN".equals(userRole)) {
                throw new InvalidDocumentException(
                        "Only administrators can delete verified documents");
            }
        }

        // Customer can delete their own unverified documents
        if ("CUSTOMER".equals(userRole)) {
            if (!document.getCustomerId().equals(userId)) {
                throw new InvalidDocumentException(
                        "You can only delete your own documents");
            }
        }
    }
}