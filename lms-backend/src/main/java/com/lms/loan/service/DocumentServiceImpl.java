package com.lms.loan.service;

import com.lms.loan.constant.DocumentConstants;
import com.lms.loan.dto.request.DocumentUploadRequest;
import com.lms.loan.dto.request.DocumentVerificationRequest;
import com.lms.loan.dto.response.DocumentResponse;
import com.lms.loan.dto.response.DocumentUploadResponse;
import com.lms.loan.entity.Documents;
import com.lms.loan.entity.Kyc;
import com.lms.loan.enum_.DocumentCategory;
import com.lms.loan.enum_.DocumentStatus;
import com.lms.loan.enum_.DocumentType;
import com.lms.loan.enum_.KycStatus;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.exception.DocumentNotFoundException;
import com.lms.loan.exception.DocumentUploadException;
import com.lms.loan.exception.InvalidDocumentException;
import com.lms.loan.repository.DocumentRepository;
import com.lms.loan.repository.KycRepository;
import com.lms.loan.security.DocumentAccessValidator;
import com.lms.loan.service.AuditService;
import com.lms.loan.service.DocumentService;
import com.lms.loan.service.NotificationService;
import com.lms.loan.integration.storage.LocalStorageService;
import com.lms.loan.util.DocumentValidator;
import com.lms.loan.util.FileUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final LocalStorageService storageService;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final DocumentAccessValidator accessValidator;
    private final KycRepository kycRepository;

    @Override
    @Transactional
    public DocumentUploadResponse uploadDocument(
            MultipartFile file,
            DocumentUploadRequest request,
            String uploadedBy) {

        log.info("Uploading document: type={}, customer={}",
                request.getDocumentType(), request.getCustomerId());

        // 1. VALIDATE FILE
        DocumentValidator.validateUpload(file, request.getDocumentType());
        DocumentValidator.validateExpiryDate(request.getExpiryDate(),
                request.getDocumentType());

        // 2. DETERMINE FOLDER
        String folder = getFolderForDocumentType(request.getDocumentType());

        // 3. CALCULATE CHECKSUM
        String checksum;
        try {
            checksum = FileUtil.calculateChecksum(file.getInputStream());
            log.debug("File checksum calculated: {}", checksum);
        } catch (IOException e) {
            log.error("Failed to calculate checksum", e);
            throw new DocumentUploadException("Failed to calculate file checksum", e);
        }

        // 4. UPLOAD TO LOCAL STORAGE
        String storagePath = storageService.uploadFile(
                file,
                request.getCustomerId(),
                folder
        );

        log.debug("File uploaded to storage: {}", storagePath);

        // 5. CREATE DOCUMENT ENTITY
        Documents document = Documents.builder()
                .customerId(request.getCustomerId())
                .entityType(request.getEntityType())
                .entityId(request.getEntityId())
                .documentType(request.getDocumentType())
                .category(DocumentCategory.valueOf(
                        request.getDocumentType().getCategory()))
                .status(DocumentStatus.UPLOADED)
                .fileName(FileUtil.generateUniqueFileName(file.getOriginalFilename()))
                .originalFileName(file.getOriginalFilename())
                .fileExtension(FileUtil.getFileExtension(file.getOriginalFilename()))
                .mimeType(file.getContentType())
                .fileSize(file.getSize())
                .storagePath(storagePath)
                .description(request.getDescription())
                .documentDate(request.getDocumentDate())
                .expiryDate(request.getExpiryDate())
                .fileChecksum(checksum)
                .version(1)
                .isLatest(true)
                .uploadedAt(Instant.now())
                .uploadedBy(uploadedBy)
                .deleted(false)
                .build();

        // 6. SAVE TO DATABASE
        Documents saved = documentRepository.save(document);
        reopenRejectedKycIfResubmitted(saved, uploadedBy);

        log.info("Document saved to database: ID={}", saved.getDocumentId());

        // 7. AUDIT LOG
        auditService.logCreation(
                "DOCUMENT",
                saved.getDocumentId(),
                saved,
                uploadedBy,
                "CUSTOMER"
        );

        // 8. SEND NOTIFICATION
        notificationService.createNotification(
                NotificationType.DOCUMENT_UPLOADED,
                request.getCustomerId(),
                Map.of(
                        "documentType", request.getDocumentType().getDisplayName(),
                        "documentId", saved.getDocumentId(),
                        "fileName", saved.getOriginalFileName()
                )
        );

        // 9. RETURN RESPONSE
        return DocumentUploadResponse.builder()
                .documentId(saved.getDocumentId())
                .fileName(saved.getOriginalFileName())
                .fileSize(FileUtil.formatFileSize(saved.getFileSize()))
                .message("Document uploaded successfully")
                .build();
    }

    @Override
    public DocumentResponse getDocumentById(
            String documentId, String userId, String userRole) {

        log.debug("Fetching document: {}", documentId);

        Documents document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(
                        DocumentConstants.ERROR_DOCUMENT_NOT_FOUND + documentId));

        if (document.getDeleted()) {
            throw new DocumentNotFoundException("Document has been deleted");
        }

        // Validate access
        accessValidator.validateAccess(document, userId, userRole);

        return mapToResponse(document);
    }

    @Override
    public List<DocumentResponse> getCustomerDocuments(String customerId) {
        log.debug("Fetching all documents for customer: {}", customerId);

        return documentRepository
                .findByCustomerIdAndDeletedFalseOrderByUploadedAtDesc(customerId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public Page<DocumentResponse> getCustomerDocuments(
            String customerId, Pageable pageable) {

        log.debug("Fetching documents for customer: {} (paginated)", customerId);

        return documentRepository
                .findByCustomerIdAndDeletedFalseOrderByUploadedAtDesc(customerId, pageable)
                .map(this::mapToResponse);
    }

    @Override
    public List<DocumentResponse> getEntityDocuments(String entityType, String entityId) {
        log.debug("Fetching documents for entity: type={}, id={}",
                entityType, entityId);

        return documentRepository
                .findByEntityTypeAndEntityIdAndDeletedFalseOrderByUploadedAtDesc(
                        entityType, entityId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<DocumentResponse> getDocumentsByType(
            String customerId, DocumentType documentType) {

        log.debug("Fetching documents: customer={}, type={}",
                customerId, documentType);

        return documentRepository
                .findByCustomerIdAndDocumentTypeAndDeletedFalse(customerId, documentType)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<DocumentResponse> getDocumentsByStatus(DocumentStatus status) {
        log.debug("Fetching documents by status: {}", status);

        return documentRepository
                .findByStatusAndDeletedFalseOrderByUploadedAtDesc(status)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public Resource downloadDocument(
            String documentId, String userId, String userRole) {

        log.info("Downloading document: {}", documentId);

        Documents document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(
                        DocumentConstants.ERROR_DOCUMENT_NOT_FOUND + documentId));

        if (document.getDeleted()) {
            throw new DocumentNotFoundException("Document has been deleted");
        }

        // Validate access
        accessValidator.validateAccess(document, userId, userRole);

        try {
            InputStream inputStream = storageService.downloadFile(
                    document.getStoragePath());

            return new InputStreamResource(inputStream);

        } catch (Exception e) {
            log.error("Failed to download document", e);
            throw new InvalidDocumentException(
                    DocumentConstants.ERROR_DOWNLOAD_FAILED + e.getMessage());
        }
    }

    @Override
    @Transactional
    public DocumentResponse verifyDocument(
            String documentId,
            DocumentVerificationRequest request,
            String verifiedBy) {

        log.info("✓ Verifying document: ID={}, status={}",
                documentId, request.getStatus());

        Documents document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(
                        DocumentConstants.ERROR_DOCUMENT_NOT_FOUND + documentId));

        // Store old state for audit
        Documents oldDocument = cloneDocument(document);

        // Validate status transition
        if (document.getStatus() == DocumentStatus.VERIFIED) {
            throw new InvalidDocumentException("Document is already verified");
        }

        if (request.getStatus() == DocumentStatus.REJECTED &&
                (request.getRejectionReason() == null ||
                        request.getRejectionReason().isBlank())) {
            throw new InvalidDocumentException(
                    "Rejection reason is required when rejecting a document");
        }

        if ("KYC".equalsIgnoreCase(document.getEntityType())
                && document.getEntityId() != null
                && !document.getEntityId().isBlank()) {
            Kyc kyc = kycRepository.findById(document.getEntityId()).orElse(null);
            if (kyc != null && kyc.getStatus().isApprovedEquivalent()) {
                throw new InvalidDocumentException("Cannot review documents for an approved KYC.");
            }
            if (kyc != null && (kyc.getStatus() == KycStatus.SUBMITTED || kyc.getStatus() == KycStatus.PENDING)) {
                Kyc oldKyc = Kyc.builder()
                        .kycId(kyc.getKycId())
                        .status(kyc.getStatus())
                        .reviewLockedAt(kyc.getReviewLockedAt())
                        .reviewLockedBy(kyc.getReviewLockedBy())
                        .updatedAt(kyc.getUpdatedAt())
                        .updatedBy(kyc.getUpdatedBy())
                        .build();
                kyc.setStatus(KycStatus.UNDER_REVIEW);
                kyc.setReviewLockedAt(Instant.now());
                kyc.setReviewLockedBy(verifiedBy);
                kyc.setUpdatedAt(Instant.now());
                kyc.setUpdatedBy(verifiedBy);
                Kyc updatedKyc = kycRepository.save(kyc);
                auditService.logUpdate("KYC", updatedKyc.getKycId(), oldKyc, updatedKyc, verifiedBy, "ADMIN");
            }
        }

        // Update document
        document.setStatus(request.getStatus());
        document.setVerifiedBy(verifiedBy);
        document.setVerifiedAt(Instant.now());
        document.setVerificationRemarks(request.getRemarks());
        document.setRejectionReason(request.getRejectionReason());
        document.setUpdatedAt(Instant.now());
        document.setUpdatedBy(verifiedBy);

        Documents saved = documentRepository.save(document);

        log.info("Document verification completed: ID={}, status={}",
                documentId, request.getStatus());

        // Audit log
        auditService.logUpdate(
                "DOCUMENT",
                saved.getDocumentId(),
                oldDocument,
                saved,
                verifiedBy,
                "ADMIN"
        );

        // Send notification
        NotificationType notificationType = request.getStatus() == DocumentStatus.VERIFIED
                ? NotificationType.DOCUMENT_VERIFIED
                : NotificationType.DOCUMENT_REJECTED;

        notificationService.createNotification(
                notificationType,
                document.getCustomerId(),
                Map.of(
                        "documentType", document.getDocumentType().getDisplayName(),
                        "documentId", document.getDocumentId(),
                        "reason", request.getRejectionReason() != null
                                ? request.getRejectionReason() : ""
                )
        );

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public void deleteDocument(String documentId, String deletedBy, String userRole) {
        log.info("Deleting document: {}", documentId);

        Documents document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(
                        DocumentConstants.ERROR_DOCUMENT_NOT_FOUND + documentId));

        // Validate delete access
        accessValidator.validateDeleteAccess(document, deletedBy, userRole);

        // Store old state for audit
        Documents oldDocument = cloneDocument(document);

        // Soft delete
        document.setDeleted(true);
        document.setDeletedAt(Instant.now());
        document.setDeletedBy(deletedBy);
        document.setUpdatedAt(Instant.now());
        document.setUpdatedBy(deletedBy);

        documentRepository.save(document);

        log.info("Document soft-deleted: {}", documentId);

        // Audit log
        auditService.logDeletion(
                "DOCUMENT",
                document.getDocumentId(),
                oldDocument,
                deletedBy,
                userRole,
                "Document deleted"
        );

        // Physical file deletion can be done asynchronously or kept for recovery
        // For now, keeping the file in storage
    }

    @Override
    @Transactional
    public DocumentUploadResponse replaceDocument(
            String documentId,
            MultipartFile file,
            String uploadedBy) {

        log.info("Replacing document: {}", documentId);

        // Get existing document
        Documents oldDocument = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(
                        DocumentConstants.ERROR_DOCUMENT_NOT_FOUND + documentId));

        assertKycReuploadAllowed(oldDocument);

        // Validate file
        DocumentValidator.validateUpload(file, oldDocument.getDocumentType());

        // Mark old document as not latest
        oldDocument.setIsLatest(false);
        oldDocument.setUpdatedAt(Instant.now());
        oldDocument.setUpdatedBy(uploadedBy);
        documentRepository.save(oldDocument);

        // Calculate checksum for new file
        String checksum;
        try {
            checksum = FileUtil.calculateChecksum(file.getInputStream());
        } catch (IOException e) {
            throw new DocumentUploadException("Failed to calculate checksum", e);
        }

        // Upload new version
        String folder = getFolderForDocumentType(oldDocument.getDocumentType());
        String storagePath = storageService.uploadFile(
                file,
                oldDocument.getCustomerId(),
                folder
        );

        // Create new document version
        Documents newDocument = Documents.builder()
                .customerId(oldDocument.getCustomerId())
                .entityType(oldDocument.getEntityType())
                .entityId(oldDocument.getEntityId())
                .documentType(oldDocument.getDocumentType())
                .category(oldDocument.getCategory())
                .status(DocumentStatus.UPLOADED)
                .fileName(FileUtil.generateUniqueFileName(file.getOriginalFilename()))
                .originalFileName(file.getOriginalFilename())
                .fileExtension(FileUtil.getFileExtension(file.getOriginalFilename()))
                .mimeType(file.getContentType())
                .fileSize(file.getSize())
                .storagePath(storagePath)
                .description(oldDocument.getDescription())
                .documentDate(oldDocument.getDocumentDate())
                .expiryDate(oldDocument.getExpiryDate())
                .fileChecksum(checksum)
                .version(oldDocument.getVersion() + 1)
                .isLatest(true)
                .previousVersionId(oldDocument.getDocumentId())
                .uploadedAt(Instant.now())
                .uploadedBy(uploadedBy)
                .deleted(false)
                .build();

        Documents saved = documentRepository.save(newDocument);
        reopenRejectedKycIfResubmitted(saved, uploadedBy);

        log.info("Document replaced successfully: old={}, new={}",
                documentId, saved.getDocumentId());

        // Audit log
        auditService.logCreation(
                "DOCUMENT",
                saved.getDocumentId(),
                saved,
                uploadedBy,
                "CUSTOMER"
        );

        return DocumentUploadResponse.builder()
                .documentId(saved.getDocumentId())
                .fileName(saved.getOriginalFileName())
                .fileSize(FileUtil.formatFileSize(saved.getFileSize()))
                .message("Document replaced successfully (version " +
                        saved.getVersion() + ")")
                .build();
    }

    // ========================================
    // HELPER METHODS
    // ========================================

    private void reopenRejectedKycIfResubmitted(Documents document, String actor) {
        if (document == null) {
            return;
        }
        if (!"KYC".equalsIgnoreCase(document.getEntityType())) {
            return;
        }
        if (document.getEntityId() == null || document.getEntityId().isBlank()) {
            return;
        }

        Kyc kyc = kycRepository.findById(document.getEntityId()).orElse(null);
        if (kyc == null || kyc.getStatus() != KycStatus.REJECTED) {
            return;
        }

        int attempts = kyc.getReuploadAttempts() == null ? 0 : kyc.getReuploadAttempts();
        int maxAttempts = kyc.getMaxReuploadAttempts() == null ? 3 : kyc.getMaxReuploadAttempts();
        if (attempts >= maxAttempts) {
            throw new InvalidDocumentException("Re-upload attempt limit exceeded for this KYC.");
        }

        Kyc oldKyc = Kyc.builder()
                .kycId(kyc.getKycId())
                .customerId(kyc.getCustomerId())
                .status(kyc.getStatus())
                .submittedAt(kyc.getSubmittedAt())
                .approvedAt(kyc.getApprovedAt())
                .rejectedAt(kyc.getRejectedAt())
                .reviewLockedAt(kyc.getReviewLockedAt())
                .reviewLockedBy(kyc.getReviewLockedBy())
                .reuploadAttempts(kyc.getReuploadAttempts())
                .maxReuploadAttempts(kyc.getMaxReuploadAttempts())
                .updatedAt(kyc.getUpdatedAt())
                .updatedBy(kyc.getUpdatedBy())
                .build();

        kyc.setStatus(KycStatus.SUBMITTED);
        kyc.setSubmittedAt(Instant.now());
        kyc.setRejectedAt(null);
        kyc.setApprovedAt(null);
        kyc.setReviewLockedAt(null);
        kyc.setReviewLockedBy(null);
        kyc.setReuploadAttempts(attempts + 1);
        kyc.setUpdatedAt(Instant.now());
        kyc.setUpdatedBy(actor);
        Kyc updated = kycRepository.save(kyc);

        auditService.logUpdate(
                "KYC",
                updated.getKycId(),
                oldKyc,
                updated,
                actor,
                "CUSTOMER"
        );
    }

    private void assertKycReuploadAllowed(Documents document) {
        if (document == null || !"KYC".equalsIgnoreCase(document.getEntityType())) {
            return;
        }
        if (document.getEntityId() == null || document.getEntityId().isBlank()) {
            return;
        }
        Kyc kyc = kycRepository.findById(document.getEntityId()).orElse(null);
        if (kyc == null) {
            return;
        }
        if (kyc.getStatus() != KycStatus.REJECTED) {
            throw new InvalidDocumentException("KYC document re-upload is allowed only when KYC is REJECTED.");
        }
        int attempts = kyc.getReuploadAttempts() == null ? 0 : kyc.getReuploadAttempts();
        int maxAttempts = kyc.getMaxReuploadAttempts() == null ? 3 : kyc.getMaxReuploadAttempts();
        if (attempts >= maxAttempts) {
            throw new InvalidDocumentException("Re-upload attempt limit exceeded for this KYC.");
        }
    }

    private String getFolderForDocumentType(DocumentType documentType) {
        return switch (documentType.getCategory()) {
            case "KYC" -> "kyc";
            case "ADDRESS_PROOF" -> "address-proof";
            case "INCOME_PROOF" -> "income-proof";
            case "BUSINESS_PROOF" -> "business-docs";
            case "PROPERTY_PROOF" -> "property-docs";
            case "LOAN_DOCUMENTS" -> "loan-docs";
            default -> "other";
        };
    }

    private Documents cloneDocument(Documents doc) {
        return Documents.builder()
                .documentId(doc.getDocumentId())
                .status(doc.getStatus())
                .verifiedBy(doc.getVerifiedBy())
                .verifiedAt(doc.getVerifiedAt())
                .build();
    }

    private DocumentResponse mapToResponse(Documents document) {
        return DocumentResponse.builder()
                .documentId(document.getDocumentId())
                .customerId(document.getCustomerId())
                .entityType(document.getEntityType())
                .entityId(document.getEntityId())
                .documentType(document.getDocumentType())
                .category(document.getCategory())
                .status(document.getStatus())
                .fileName(document.getFileName())
                .originalFileName(document.getOriginalFileName())
                .fileExtension(document.getFileExtension())
                .mimeType(document.getMimeType())
                .fileSize(document.getFileSize())
                .fileSizeFormatted(FileUtil.formatFileSize(document.getFileSize()))
                .description(document.getDescription())
                .documentDate(document.getDocumentDate())
                .expiryDate(document.getExpiryDate())
                .verifiedBy(document.getVerifiedBy())
                .verifiedAt(document.getVerifiedAt())
                .rejectionReason(document.getRejectionReason())
                .verificationRemarks(document.getVerificationRemarks())
                .version(document.getVersion())
                .isLatest(document.getIsLatest())
                .uploadedAt(document.getUploadedAt())
                .uploadedBy(document.getUploadedBy())
                .build();
    }
}
