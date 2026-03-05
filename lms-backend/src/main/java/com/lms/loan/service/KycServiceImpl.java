package com.lms.loan.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.lms.loan.enum_.NotificationType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lms.loan.constant.ErrorConstants;
import com.lms.loan.dto.request.KycCreateRequest;
import com.lms.loan.dto.request.KycStatusUpdateRequest;
import com.lms.loan.dto.response.KycResponse;
import com.lms.loan.entity.Customer;
import com.lms.loan.entity.Kyc;
import com.lms.loan.enum_.KycStatus;
import com.lms.loan.exception.CustomerNotFoundException;
import com.lms.loan.exception.DuplicateKycException;
import com.lms.loan.exception.InvalidKycStatusException;
import com.lms.loan.exception.KycNotFoundException;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.KycRepository;
import com.lms.loan.security.encryption.FieldEncryptionService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

@Service
@RequiredArgsConstructor
@Slf4j
public class KycServiceImpl implements KycService {

    private final KycRepository kycRepository;
    private final CustomerRepository customerRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final FieldEncryptionService encryptionService;

    @Override
    @Transactional
    public KycResponse createKyc(KycCreateRequest request) {
        log.info("Creating KYC for customer: {}", request.getCustomerId());

        // Validate customer exists
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new CustomerNotFoundException(request.getCustomerId()));

        Kyc existingKyc = kycRepository.findByCustomerId(request.getCustomerId()).stream().findFirst().orElse(null);
        if (existingKyc != null) {
            if (existingKyc.getStatus() != KycStatus.REJECTED) {
                throw new DuplicateKycException(request.getCustomerId());
            }
            int attempts = existingKyc.getReuploadAttempts() == null ? 0 : existingKyc.getReuploadAttempts();
            int maxAttempts = existingKyc.getMaxReuploadAttempts() == null ? 3 : existingKyc.getMaxReuploadAttempts();
            if (attempts >= maxAttempts) {
                throw new InvalidKycStatusException(existingKyc.getStatus().name(), "SUBMITTED");
            }

            Kyc oldKyc = cloneKyc(existingKyc);
            existingKyc.setDocumentType(request.getDocumentType());
            existingKyc.setDocumentNumber(encryptionService.encrypt(request.getDocumentNumber()));
            existingKyc.setStatus(KycStatus.SUBMITTED);
            existingKyc.setSubmittedAt(Instant.now());
            existingKyc.setRejectedAt(null);
            existingKyc.setApprovedAt(null);
            existingKyc.setReviewLockedAt(null);
            existingKyc.setReviewLockedBy(null);
            existingKyc.setReuploadAttempts(attempts + 1);
            existingKyc.setUpdatedAt(Instant.now());
            existingKyc.setUpdatedBy(request.getCustomerId());

            Kyc resubmitted = kycRepository.save(existingKyc);
            auditService.logUpdate("KYC", resubmitted.getKycId(), oldKyc, resubmitted, request.getCustomerId(), "CUSTOMER");
            notificationService.createNotification(
                    NotificationType.KYC_SUBMITTED,
                    resubmitted.getCustomerId(),
                    Map.of("kycId", resubmitted.getKycId())
            );
            return mapToResponse(resubmitted);
        }

        Kyc kyc = Kyc.builder()
                .customerId(request.getCustomerId())
                .documentType(request.getDocumentType())
                .documentNumber(encryptionService.encrypt(request.getDocumentNumber()))
                .status(KycStatus.SUBMITTED)
                .submittedAt(Instant.now())
                .approvedAt(null)
                .rejectedAt(null)
                .reviewLockedAt(null)
                .reviewLockedBy(null)
                .reuploadAttempts(0)
                .maxReuploadAttempts(3)
                .createdAt(Instant.now())
                .createdBy(request.getCustomerId())
                .build();

        Kyc saved = kycRepository.save(kyc);
        log.info("✅ KYC created with ID: {}", saved.getKycId());

        // ✅ AUDIT LOG
        auditService.logCreation(
                "KYC",
                saved.getKycId(),
                saved,
                request.getCustomerId(),
                "CUSTOMER"
        );

        notificationService.createNotification(
                NotificationType.KYC_SUBMITTED,
                saved.getCustomerId(),
                Map.of("kycId", saved.getKycId())
        );

        return mapToResponse(saved);
    }

    @Override
    public KycResponse getKycById(String kycId, String actor, boolean adminUser) {
        log.debug("Fetching KYC by ID: {}", kycId);

        Kyc kyc = kycRepository.findById(kycId)
                .orElseThrow(() -> new KycNotFoundException(
                        String.format(ErrorConstants.MSG_KYC_NOT_FOUND, kycId)));
        if (!adminUser && (actor == null || actor.isBlank() || !actor.equals(kyc.getCustomerId()))) {
            throw new AccessDeniedException("You are not authorized to access this KYC record.");
        }

        return mapToResponse(kyc);
    }

    @Override
    public KycResponse getKycByCustomerId(String customerId) {
        log.debug("Fetching KYC for customer: {}", customerId);

        Kyc kyc = kycRepository.findByCustomerId(customerId)
                .stream()
                .findFirst()
                .orElseThrow(() -> new KycNotFoundException(
                        String.format(ErrorConstants.MSG_KYC_NOT_FOUND_FOR_CUSTOMER, customerId)));

        return mapToResponse(kyc);
    }

    @Override
    public List<KycResponse> getAllKycs() {
        log.debug("Fetching all KYCs");

        return kycRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public KycResponse updateKycStatus(String kycId, KycStatusUpdateRequest request) {
        KycStatus requestedStatus = normalizeIncomingStatus(request.getStatus());
        log.info("Updating KYC status for: {} to {}", kycId, requestedStatus);

        Kyc kyc = kycRepository.findById(kycId)
                .orElseThrow(() -> new KycNotFoundException(
                        String.format(ErrorConstants.MSG_KYC_NOT_FOUND, kycId)));

        // Store old state for audit
        Kyc oldKyc = cloneKyc(kyc);

        validateTransition(kyc.getStatus(), requestedStatus);
        kyc.setStatus(requestedStatus);
        kyc.setUpdatedAt(Instant.now());
        kyc.setUpdatedBy("ADMIN");
        applyStatusAuditFields(kyc, requestedStatus);

        Kyc saved = kycRepository.save(kyc);
        log.info("✅ KYC status updated successfully");

        // ✅ AUDIT LOG - Update
        auditService.logUpdate(
                "KYC",
                saved.getKycId(),
                oldKyc,
                saved,
                "ADMIN",
                "ADMIN"
        );

        // ✅ AUDIT LOG - Verification specific
        auditService.logKycVerification(
                saved.getKycId(),
                saved.getCustomerId(),
                saved.getStatus().name(),
                "ADMIN",
                "KYC status updated to " + saved.getStatus()
        );

        if (saved.getStatus().isApprovedEquivalent()) {
            notificationService.createNotification(
                    NotificationType.KYC_VERIFIED,
                    saved.getCustomerId(),
                    Map.of("kycId", saved.getKycId())
            );
        } else if (saved.getStatus() == KycStatus.REJECTED) {
            notificationService.createNotification(
                    NotificationType.KYC_REJECTED,
                    saved.getCustomerId(),
                    Map.of("kycId", saved.getKycId())
            );
        }

        return mapToResponse(saved);
    }

    // ============================================
    // HELPER METHODS
    // ============================================

    private Kyc cloneKyc(Kyc kyc) {
        return Kyc.builder()
                .kycId(kyc.getKycId())
                .customerId(kyc.getCustomerId())
                .documentType(kyc.getDocumentType())
                .documentNumber(kyc.getDocumentNumber())
                .status(kyc.getStatus())
                .submittedAt(kyc.getSubmittedAt())
                .approvedAt(kyc.getApprovedAt())
                .rejectedAt(kyc.getRejectedAt())
                .reviewLockedAt(kyc.getReviewLockedAt())
                .reviewLockedBy(kyc.getReviewLockedBy())
                .reuploadAttempts(kyc.getReuploadAttempts())
                .maxReuploadAttempts(kyc.getMaxReuploadAttempts())
                .createdAt(kyc.getCreatedAt())
                .createdBy(kyc.getCreatedBy())
                .updatedAt(kyc.getUpdatedAt())
                .updatedBy(kyc.getUpdatedBy())
                .build();
    }

    private KycResponse mapToResponse(Kyc kyc) {
        String customerName = customerRepository.findById(kyc.getCustomerId())
                .map(Customer::getName)
                .orElse(null);

        String documentNumber;
        try {
            documentNumber = encryptionService.decrypt(kyc.getDocumentNumber());
        } catch (RuntimeException ex) {
            log.warn("Unable to decrypt document number for KYC {} (customer {}). Returning masked value.",
                    kyc.getKycId(), kyc.getCustomerId(), ex);
            documentNumber = "UNAVAILABLE";
        }

        return KycResponse.builder()
                .kycId(kyc.getKycId())
                .customerId(kyc.getCustomerId())
                .customerName(customerName)
                .documentType(kyc.getDocumentType())
                .documentNumber(documentNumber)
                .status(normalizeStatusForResponse(kyc.getStatus()))
                .submittedAt(kyc.getSubmittedAt())
                .approvedAt(kyc.getApprovedAt())
                .rejectedAt(kyc.getRejectedAt())
                .reviewLockedAt(kyc.getReviewLockedAt())
                .reviewLockedBy(kyc.getReviewLockedBy())
                .reuploadAttempts(kyc.getReuploadAttempts())
                .maxReuploadAttempts(kyc.getMaxReuploadAttempts())
                .createdAt(kyc.getCreatedAt())
                .updatedAt(kyc.getUpdatedAt())
                .build();
    }

    private void validateTransition(KycStatus current, KycStatus requested) {
        if (current == requested) {
            return;
        }
        boolean allowed = switch (current) {
            case DRAFT -> requested == KycStatus.SUBMITTED;
            case SUBMITTED -> requested == KycStatus.UNDER_REVIEW || requested == KycStatus.REJECTED || requested == KycStatus.APPROVED;
            case UNDER_REVIEW -> requested == KycStatus.REJECTED || requested == KycStatus.APPROVED;
            case REJECTED -> requested == KycStatus.SUBMITTED;
            case APPROVED, VERIFIED -> false;
            case PENDING -> requested == KycStatus.UNDER_REVIEW || requested == KycStatus.REJECTED || requested == KycStatus.APPROVED;
        };
        if (!allowed) {
            throw new InvalidKycStatusException(current.name(), requested.name());
        }
    }

    private void applyStatusAuditFields(Kyc kyc, KycStatus status) {
        if (status == KycStatus.UNDER_REVIEW) {
            kyc.setReviewLockedAt(Instant.now());
            kyc.setReviewLockedBy("ADMIN");
            return;
        }
        if (status == KycStatus.REJECTED) {
            kyc.setRejectedAt(Instant.now());
            kyc.setReviewLockedAt(null);
            kyc.setReviewLockedBy(null);
            kyc.setApprovedAt(null);
            return;
        }
        if (status == KycStatus.APPROVED) {
            kyc.setApprovedAt(Instant.now());
            kyc.setReviewLockedAt(null);
            kyc.setReviewLockedBy(null);
            kyc.setRejectedAt(null);
            return;
        }
        if (status == KycStatus.SUBMITTED) {
            kyc.setSubmittedAt(Instant.now());
            kyc.setReviewLockedAt(null);
            kyc.setReviewLockedBy(null);
        }
    }

    private KycStatus normalizeStatusForResponse(KycStatus status) {
        if (status == null) {
            return null;
        }
        if (status == KycStatus.VERIFIED) {
            return KycStatus.APPROVED;
        }
        if (status == KycStatus.PENDING) {
            return KycStatus.SUBMITTED;
        }
        return status;
    }

    private KycStatus normalizeIncomingStatus(KycStatus status) {
        if (status == KycStatus.VERIFIED) {
            return KycStatus.APPROVED;
        }
        if (status == KycStatus.PENDING) {
            return KycStatus.SUBMITTED;
        }
        return status;
    }
}
