package com.lms.loan.controller;

import com.lms.loan.dto.request.DocumentUploadRequest;
import com.lms.loan.dto.request.DocumentVerificationRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.DocumentResponse;
import com.lms.loan.dto.response.DocumentUploadResponse;
import com.lms.loan.dto.response.PageResponse;
import com.lms.loan.enum_.DocumentStatus;
import com.lms.loan.enum_.DocumentType;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.service.DocumentService;
import com.lms.loan.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Slf4j
public class DocumentController {

    private final DocumentService documentService;
    private final NotificationService notificationService;

    /**
     * Upload document
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DocumentUploadResponse> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("customerId") String customerId,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam(value = "entityType", required = false) String entityType,
            @RequestParam(value = "entityId", required = false) String entityId,
            @RequestParam(value = "description", required = false) String description) {

        log.info("Upload request: customer={}, type={}", customerId, documentType);

        AuthContext auth = getAuthContext();
        if (auth.customer() && !auth.userId().equals(customerId)) {
            throw new AccessDeniedException("Customers can only upload their own documents");
        }

        DocumentUploadRequest request = DocumentUploadRequest.builder()
                .customerId(customerId)
                .documentType(documentType)
                .entityType(entityType)
                .entityId(entityId)
                .description(description)
                .build();

        DocumentUploadResponse response = documentService.uploadDocument(
                file, request, auth.userId());

        // Send success notification instead of "document required"
        try {
            notificationService.createNotification(
                    NotificationType.DOCUMENT_UPLOADED,
                    customerId,
                    Map.of(
                            "documentType", documentType.toString(),
                            "fileName", response.getFileName()
                    )
            );
            log.info("✅ Document upload notification sent to customer: {}", customerId);
        } catch (Exception e) {
            log.warn("⚠️ Failed to send document upload notification: {}", e.getMessage());
        }

        return ApiResponse.success(response, "Document uploaded successfully");
    }

    /**
     * Get document by ID
     */
    @GetMapping("/{documentId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<DocumentResponse> getDocument(@PathVariable String documentId) {

        log.debug("Fetching document: {}", documentId);

        AuthContext auth = getAuthContext();
        DocumentResponse response = documentService.getDocumentById(documentId, auth.userId(), auth.role());
        return ApiResponse.success(response);
    }

    /**
     * Get all documents for a customer
     */
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<List<DocumentResponse>> getCustomerDocuments(@PathVariable String customerId) {

        log.debug("Fetching documents for customer: {}", customerId);

        List<DocumentResponse> documents = documentService.getCustomerDocuments(customerId);
        return ApiResponse.success(documents);
    }

    /**
     * Get customer documents (paginated)
     */
    @GetMapping("/customer/{customerId}/page")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<PageResponse<DocumentResponse>> getCustomerDocumentsPaginated(
            @PathVariable String customerId,
            @PageableDefault(size = 20, sort = "uploadedAt") Pageable pageable) {

        log.debug("Fetching documents for customer: {} (paginated)", customerId);

        Page<DocumentResponse> page = documentService.getCustomerDocuments(customerId, pageable);
        return ApiResponse.success(PageResponse.of(page));
    }

    /**
     * Get documents by entity
     */
    @GetMapping("/entity/{entityType}/{entityId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<DocumentResponse>> getEntityDocuments(
            @PathVariable String entityType,
            @PathVariable String entityId) {

        log.debug("Fetching documents for entity: type={}, id={}", entityType, entityId);

        List<DocumentResponse> documents = documentService.getEntityDocuments(entityType, entityId);
        return ApiResponse.success(documents);
    }

    /**
     * Get documents by type
     */
    @GetMapping("/customer/{customerId}/type/{documentType}")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<List<DocumentResponse>> getDocumentsByType(
            @PathVariable String customerId,
            @PathVariable DocumentType documentType) {

        log.debug("Fetching documents: customer={}, type={}", customerId, documentType);

        List<DocumentResponse> documents = documentService.getDocumentsByType(customerId, documentType);
        return ApiResponse.success(documents);
    }

    /**
     * Get documents by status
     */
    @GetMapping("/status/{status}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<DocumentResponse>> getDocumentsByStatus(@PathVariable DocumentStatus status) {

        log.debug("Fetching documents by status: {}", status);

        List<DocumentResponse> documents = documentService.getDocumentsByStatus(status);
        return ApiResponse.success(documents);
    }

    /**
     * Download document
     */
    @GetMapping("/{documentId}/download")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ResponseEntity<Resource> downloadDocument(@PathVariable String documentId) {

        log.info("Download request for document: {}", documentId);

        AuthContext auth = getAuthContext();
        Resource resource = documentService.downloadDocument(documentId, auth.userId(), auth.role());
        DocumentResponse document = documentService.getDocumentById(documentId, auth.userId(), auth.role());

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.getMimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + document.getOriginalFileName() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .header(HttpHeaders.EXPIRES, "0")
                .body(resource);
    }

    /**
     * Verify document
     */
    @PutMapping("/{documentId}/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DocumentResponse> verifyDocument(
            @PathVariable String documentId,
            @Valid @RequestBody DocumentVerificationRequest request) {

        log.info("Verification request for document: {}", documentId);

        AuthContext auth = getAuthContext();
        DocumentResponse response = documentService.verifyDocument(documentId, request, auth.userId());

        try {
            if (response.getStatus() == DocumentStatus.VERIFIED) {
                notificationService.createNotification(
                        NotificationType.DOCUMENT_VERIFIED,
                        response.getCustomerId(),
                        Map.of(
                                "documentId", documentId,
                                "documentType", response.getDocumentType().toString()
                        )
                );
            } else if (response.getStatus() == DocumentStatus.REJECTED) {
                notificationService.createNotification(
                        NotificationType.DOCUMENT_REJECTED,
                        response.getCustomerId(),
                        Map.of(
                                "documentId", documentId,
                                "documentType", response.getDocumentType().toString(),
                                "reason", response.getRejectionReason() != null ? response.getRejectionReason() : "N/A"
                        )
                );
            }
        } catch (Exception e) {
            log.warn("Failed to send document verification notification: {}", e.getMessage());
        }

        return ApiResponse.success(response, "Document verification completed");
    }

    /**
     * Replace document (upload new version)
     */
    @PostMapping(value = "/{documentId}/replace", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<DocumentUploadResponse> replaceDocument(
            @PathVariable String documentId,
            @RequestParam("file") MultipartFile file) {

        log.info("Replace request for document: {}", documentId);

        AuthContext auth = getAuthContext();
        // Reuse existing access check before replacement.
        documentService.getDocumentById(documentId, auth.userId(), auth.role());

        DocumentUploadResponse response = documentService.replaceDocument(documentId, file, auth.userId());
        return ApiResponse.success(response, "Document replaced successfully");
    }

    /**
     * Delete document
     */
    @DeleteMapping("/{documentId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ApiResponse<Void> deleteDocument(@PathVariable String documentId) {

        log.info("Delete request for document: {}", documentId);

        AuthContext auth = getAuthContext();
        documentService.deleteDocument(documentId, auth.userId(), auth.role());

        return ApiResponse.success(null, "Document deleted successfully");
    }

    private AuthContext getAuthContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }

        return new AuthContext(
                authentication.getName(),
                resolveUserRole(authentication),
                hasAuthority(authentication, "ROLE_CUSTOMER")
        );
    }

    private String resolveUserRole(Authentication authentication) {
        if (hasAuthority(authentication, "ROLE_ADMIN")) {
            return "ADMIN";
        }
        if (hasAuthority(authentication, "ROLE_MANAGER")) {
            return "MANAGER";
        }
        if (hasAuthority(authentication, "ROLE_CUSTOMER")) {
            return "CUSTOMER";
        }
        throw new AccessDeniedException("Unsupported role for document access");
    }

    private boolean hasAuthority(Authentication authentication, String authority) {
        return authentication.getAuthorities() != null
                && authentication.getAuthorities().stream()
                .anyMatch(grantedAuthority -> authority.equals(grantedAuthority.getAuthority()));
    }

    private record AuthContext(String userId, String role, boolean customer) {}
}

