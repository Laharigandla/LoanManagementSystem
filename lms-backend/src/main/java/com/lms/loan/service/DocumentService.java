package com.lms.loan.service;

import com.lms.loan.dto.request.DocumentUploadRequest;
import com.lms.loan.dto.request.DocumentVerificationRequest;
import com.lms.loan.dto.response.DocumentResponse;
import com.lms.loan.dto.response.DocumentUploadResponse;
import com.lms.loan.enum_.DocumentStatus;
import com.lms.loan.enum_.DocumentType;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DocumentService {

    /**
     * Upload document
     */
    DocumentUploadResponse uploadDocument(
            MultipartFile file,
            DocumentUploadRequest request,
            String uploadedBy
    );

    /**
     * Get document by ID
     */
    DocumentResponse getDocumentById(String documentId, String userId, String userRole);

    /**
     * Get all documents for a customer
     */
    List<DocumentResponse> getCustomerDocuments(String customerId);

    /**
     * Get documents for a customer (paginated)
     */
    Page<DocumentResponse> getCustomerDocuments(String customerId, Pageable pageable);

    /**
     * Get documents by entity
     */
    List<DocumentResponse> getEntityDocuments(String entityType, String entityId);

    /**
     * Get documents by type
     */
    List<DocumentResponse> getDocumentsByType(String customerId, DocumentType documentType);

    /**
     * Get documents by status
     */
    List<DocumentResponse> getDocumentsByStatus(DocumentStatus status);

    /**
     * Download document
     */
    Resource downloadDocument(String documentId, String userId, String userRole);

    /**
     * Verify document
     */
    DocumentResponse verifyDocument(
            String documentId,
            DocumentVerificationRequest request,
            String verifiedBy
    );

    /**
     * Delete document (soft delete)
     */
    void deleteDocument(String documentId, String deletedBy, String userRole);

    /**
     * Replace document (upload new version)
     */
    DocumentUploadResponse replaceDocument(
            String documentId,
            MultipartFile file,
            String uploadedBy
    );
}