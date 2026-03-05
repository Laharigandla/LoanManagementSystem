package com.lms.loan.controller;

import java.util.List;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.lms.loan.dto.request.KycCreateRequest;
import com.lms.loan.dto.request.DocumentUploadRequest;
import com.lms.loan.dto.request.KycStatusUpdateRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.KycResponse;
import com.lms.loan.enum_.DocumentType;
import com.lms.loan.enum_.KycDocumentType;
import com.lms.loan.exception.KycNotFoundException;
import com.lms.loan.service.KycService;
import com.lms.loan.service.DocumentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;


/**
 * REST controller for KYC management
 */
//resolved
@Slf4j
@RestController
@RequestMapping("/api/kyc")
@RequiredArgsConstructor
public class KycController {

    private final KycService kycService;
    private final DocumentService documentService;

    /**
     * Create KYC for a customer
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<KycResponse> createKyc(@Valid @RequestBody KycCreateRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()))) {
            request.setCustomerId(authentication.getName());
        }

        log.info("Creating KYC for customer: {}", request.getCustomerId());

        KycResponse response = kycService.createKyc(request);
        return ApiResponse.success(response, "KYC created successfully");
    }

    @PostMapping(value = "/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<KycResponse> submitKycWithDocuments(
            @RequestParam("customerId") String customerId,
            @RequestParam("documentType") KycDocumentType documentType,
            @RequestParam("documentNumber") String documentNumber,
            @RequestParam("documentFile") MultipartFile documentFile,
            @RequestParam("photoFile") MultipartFile photoFile,
            @RequestParam("incomeProofFile") MultipartFile incomeProofFile) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()))) {
            customerId = authentication.getName();
        }

        if (documentFile == null || documentFile.isEmpty()) {
            throw new IllegalArgumentException("Identity document upload is mandatory");
        }
        if (photoFile == null || photoFile.isEmpty()) {
            throw new IllegalArgumentException("Photo upload is mandatory");
        }
        if (incomeProofFile == null || incomeProofFile.isEmpty()) {
            throw new IllegalArgumentException("Income proof upload is mandatory");
        }

        KycCreateRequest request = new KycCreateRequest();
        request.setCustomerId(customerId);
        request.setDocumentType(documentType);
        request.setDocumentNumber(documentNumber);

        KycResponse response = kycService.createKyc(request);

        uploadKycDocument(customerId, response.getKycId(), documentFile, mapPrimaryDocumentType(documentType), "Primary KYC document");
        uploadKycDocument(customerId, response.getKycId(), photoFile, DocumentType.PHOTOGRAPH, "Applicant photograph");
        uploadKycDocument(customerId, response.getKycId(), incomeProofFile, DocumentType.SALARY_SLIP, "Income proof");

        return ApiResponse.success(response, "KYC and mandatory documents submitted successfully");
    }

    /**
     * Get KYC by KYC ID
     */
    @GetMapping("/{kycId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<KycResponse> getKycById(
            @PathVariable @NotBlank(message = "KYC ID must not be blank") String kycId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean adminUser = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        String actor = authentication != null ? authentication.getName() : "system";
        log.debug("Fetching KYC: {}", kycId);

        KycResponse response = kycService.getKycById(kycId, actor, adminUser);
        return ApiResponse.success(response);
    }

    /**
     * Get ALL KYC records
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<KycResponse>> getAllKycs() {
        log.debug("Fetching all KYCs");

        List<KycResponse> responses = kycService.getAllKycs();
        return ApiResponse.success(responses);
    }

    /**
     * Get KYC by Customer ID
     */
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasRole('ADMIN') or #customerId == authentication.name")
    public ApiResponse<KycResponse> getKycByCustomerId(
            @PathVariable @NotBlank(message = "Customer ID must not be blank") String customerId) {

        log.debug("Fetching KYC for customer: {}", customerId);
        try {
            KycResponse response = kycService.getKycByCustomerId(customerId);
            return ApiResponse.success(response);
        } catch (KycNotFoundException ex) {
            return ApiResponse.success(null, "No KYC submitted yet");
        }
    }

    /**
     * Update KYC status
     */
    @PutMapping("/{kycId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<KycResponse> updateKycStatus(
            @PathVariable String kycId,
            @Valid @RequestBody KycStatusUpdateRequest request) {

        log.info("Updating KYC status for: {} to {}", kycId, request.getStatus());

        KycResponse response = kycService.updateKycStatus(kycId, request);
        return ApiResponse.success(response, "KYC status updated successfully");
    }

    private void uploadKycDocument(String customerId, String kycId, MultipartFile file, DocumentType documentType, String description) {
        DocumentUploadRequest uploadRequest = DocumentUploadRequest.builder()
                .customerId(customerId)
                .documentType(documentType)
                .entityType("KYC")
                .entityId(kycId)
                .description(description)
                .build();
        documentService.uploadDocument(file, uploadRequest, customerId);
    }

    private DocumentType mapPrimaryDocumentType(KycDocumentType documentType) {
        return switch (documentType) {
            case PAN -> DocumentType.PAN_CARD;
            case AADHAR -> DocumentType.AADHAR_CARD;
            case PASSPORT -> DocumentType.PASSPORT;
            case DRIVING_LICENSE -> DocumentType.DRIVING_LICENSE;
        };
    }
}
