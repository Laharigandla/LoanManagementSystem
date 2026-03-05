package com.lms.loan.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.lms.loan.dto.request.DisbursementApprovalRequest;
import com.lms.loan.dto.request.DisbursementCreateRequest;
import com.lms.loan.dto.response.DisbursementResponse;
import com.lms.loan.entity.Disbursement;
import com.lms.loan.entity.Loan;
import com.lms.loan.enum_.DisbursementStatus;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.exception.DisbursementNotFoundException;
import com.lms.loan.exception.DuplicateDisbursementException;
import com.lms.loan.exception.InvalidDisbursementStateException;
import com.lms.loan.exception.LoanNotFoundException;
import com.lms.loan.repository.DisbursementRepository;
import com.lms.loan.repository.LoanRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DisbursementServiceImpl implements DisbursementService {

    private final DisbursementRepository disbursementRepository;
    private final LoanRepository loanRepository;
    private final RepaymentScheduleService repaymentScheduleService;
    private final AuditService auditService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public DisbursementResponse createDisbursement(DisbursementCreateRequest request, String createdBy) {
        log.info("Creating disbursement for loan: {}", request.getLoanId());

        Loan loan = loanRepository.findById(request.getLoanId())
                .orElseThrow(() -> new LoanNotFoundException(request.getLoanId()));

        if (loan.getStatus() != LoanStatus.SANCTIONED) {
            throw new InvalidDisbursementStateException(
                    "Loan must be in SANCTIONED status for disbursement. Current status: " + loan.getStatus());
        }

        if (disbursementRepository.existsByLoanId(request.getLoanId())) {
            throw new DuplicateDisbursementException(request.getLoanId());
        }

        if (request.getAmount().compareTo(loan.getApprovedAmount()) != 0) {
            throw new InvalidDisbursementStateException(
                    String.format("Disbursement amount (%s) must match approved loan amount (%s)",
                            request.getAmount(), loan.getApprovedAmount()));
        }

        String accountHolderName = loan.getAccountHolderName();
        String accountNumber = loan.getAccountNumber();
        String ifscCode = loan.getIfscCode();
        String bankName = loan.getBankName();
        String branchName = loan.getBranchName();

        if (isBlank(accountHolderName) || isBlank(accountNumber) || isBlank(ifscCode) || isBlank(bankName) || isBlank(branchName)) {
            throw new InvalidDisbursementStateException(
                    "Bank details are missing on the sanctioned loan/application. Update loan application data first.");
        }

        Disbursement disbursement = Disbursement.builder()
                .loanId(loan.getLoanId())
                .customerId(loan.getCustomerId())
                .customerName(loan.getCustomerName())
                .applicationId(loan.getApplicationId())
                .amount(request.getAmount())
                .mode(request.getMode())
                .status(DisbursementStatus.PENDING)
                .requestedDate(LocalDate.now())
                .accountHolderName(accountHolderName)
                .accountNumber(accountNumber)
                .ifscCode(ifscCode)
                .bankName(bankName)
                .branchName(branchName)
                .remarks(request.getRemarks())
                .retryCount(0)
                .maxRetries(3)
                .createdBy(createdBy)
                .build();

        Disbursement saved = disbursementRepository.save(disbursement);

        auditService.logCreation("DISBURSEMENT", saved.getDisbursementId(), saved, createdBy, "ADMIN");
        auditService.logDisbursement(
                saved.getDisbursementId(),
                "PENDING",
                loan.getLoanId(),
                loan.getCustomerId(),
                createdBy,
                "Disbursement request created"
        );

        return mapToResponse(saved);
    }

    @Override
    public DisbursementResponse getDisbursementById(String disbursementId) {
        Disbursement disbursement = disbursementRepository.findById(disbursementId)
                .orElseThrow(() -> new DisbursementNotFoundException(disbursementId));

        return mapToResponse(disbursement);
    }

    @Override
    public DisbursementResponse getDisbursementByLoanId(String loanId) {
        if (!loanRepository.existsById(loanId)) {
            throw new LoanNotFoundException(loanId);
        }

        Disbursement disbursement = disbursementRepository.findByLoanId(loanId)
                .orElseThrow(() -> new DisbursementNotFoundException("No disbursement found for loan: " + loanId));

        return mapToResponse(disbursement);
    }

    @Override
    public List<DisbursementResponse> getDisbursementsByCustomerId(String customerId) {
        return disbursementRepository.findByCustomerId(customerId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<DisbursementResponse> getAllDisbursements() {
        return disbursementRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<DisbursementResponse> getDisbursementsByStatus(String status) {
        DisbursementStatus disbursementStatus;
        try {
            disbursementStatus = DisbursementStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidDisbursementStateException("Invalid disbursement status: " + status);
        }

        return disbursementRepository.findByStatus(disbursementStatus)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DisbursementResponse approveDisbursement(String disbursementId, DisbursementApprovalRequest request, String approvedBy) {
        Disbursement disbursement = disbursementRepository.findById(disbursementId)
                .orElseThrow(() -> new DisbursementNotFoundException(disbursementId));

        Loan loan = loanRepository.findById(disbursement.getLoanId())
                .orElseThrow(() -> new LoanNotFoundException(disbursement.getLoanId()));
        if (loan.getStatus() != LoanStatus.SANCTIONED) {
            throw new InvalidDisbursementStateException(
                    "Cannot approve disbursement unless loan is SANCTIONED. Current loan status: " + loan.getStatus());
        }

        Disbursement oldDisbursement = cloneDisbursement(disbursement);

        if (disbursement.getStatus() != DisbursementStatus.PENDING) {
            throw new InvalidDisbursementStateException(
                    "Only PENDING disbursements can be approved. Current status: " + disbursement.getStatus());
        }

        // Approval-only: admin approve endpoint always approves.
        disbursement.setStatus(DisbursementStatus.APPROVED);
        disbursement.setApprovedBy(approvedBy);
        disbursement.setApprovedDate(LocalDate.now());
        disbursement.setRemarks(request.getRemarks());
        disbursement.setRejectedBy(null);
        disbursement.setRejectedDate(null);
        disbursement.setRejectionReason(null);
        disbursement.setUpdatedBy(approvedBy);

        Disbursement updated = disbursementRepository.save(disbursement);

        auditService.logUpdate("DISBURSEMENT", updated.getDisbursementId(), oldDisbursement, updated, approvedBy, "MANAGER");
        auditService.logDisbursement(
                updated.getDisbursementId(),
                "APPROVED",
                updated.getLoanId(),
                updated.getCustomerId(),
                approvedBy,
                "Disbursement approved"
        );

        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public DisbursementResponse processDisbursement(String disbursementId, String processedBy) {
        Disbursement disbursement = disbursementRepository.findById(disbursementId)
                .orElseThrow(() -> new DisbursementNotFoundException(disbursementId));

        Disbursement oldDisbursement = cloneDisbursement(disbursement);

        if (disbursement.getStatus() != DisbursementStatus.APPROVED &&
                disbursement.getStatus() != DisbursementStatus.PROCESSING &&
                disbursement.getStatus() != DisbursementStatus.FAILED) {
            throw new InvalidDisbursementStateException(
                    "Only APPROVED, PROCESSING or FAILED disbursements can be processed. Current status: " + disbursement.getStatus());
        }

        if (disbursement.getStatus() == DisbursementStatus.APPROVED ||
                disbursement.getStatus() == DisbursementStatus.FAILED) {
            disbursement.setStatus(DisbursementStatus.PROCESSING);
            disbursement.setFailureReason(null);
            disbursement.setUpdatedBy(processedBy);
            disbursementRepository.save(disbursement);
        }

        Loan loan = loanRepository.findById(disbursement.getLoanId())
                .orElseThrow(() -> new LoanNotFoundException(disbursement.getLoanId()));
        if (loan.getStatus() != LoanStatus.SANCTIONED) {
            throw new InvalidDisbursementStateException(
                    "Loan must be SANCTIONED before disbursement processing. Current loan status: " + loan.getStatus());
        }

        // No random failure simulation: process admin-approved requests as success.
        disbursement.setStatus(DisbursementStatus.DISBURSED);
        disbursement.setDisbursedDate(LocalDate.now());
        disbursement.setTransactionReference(generateTransactionReference());
        disbursement.setUtrNumber(generateUTR());
        disbursement.setUpdatedBy(processedBy);
        disbursement.setFailureReason(null);

        disbursementRepository.save(disbursement);

        LoanStatus oldLoanStatus = loan.getStatus();
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setDisbursementId(disbursement.getDisbursementId());
        loan.setDisbursementDate(LocalDate.now());
        loan.setUpdatedBy(processedBy);
        loanRepository.save(loan);

        try {
            repaymentScheduleService.generateSchedule(
                    loan.getLoanId(),
                    loan.getApprovedAmount(),
                    loan.getInterestRate(),
                    loan.getTenureMonths(),
                    LocalDate.now(),
                    processedBy
            );

            auditService.logUpdate("DISBURSEMENT", disbursement.getDisbursementId(), oldDisbursement, disbursement, processedBy, "SYSTEM");
            auditService.logDisbursement(
                    disbursement.getDisbursementId(),
                    "DISBURSED",
                    loan.getLoanId(),
                    loan.getCustomerId(),
                    processedBy,
                    "Disbursement successfully processed and funds transferred"
            );
            auditService.logLoanStatusChange(
                    loan.getLoanId(),
                    loan.getCustomerId(),
                    loan.getApplicationId(),
                    oldLoanStatus.name(),
                    "ACTIVE",
                    processedBy,
                    "Loan activated after successful disbursement"
            );

        } catch (Exception e) {
            loan.setStatus(LoanStatus.SANCTIONED);
            loan.setDisbursementId(null);
            loan.setDisbursementDate(null);
            loanRepository.save(loan);

            disbursement.setStatus(DisbursementStatus.FAILED);
            disbursement.setFailureReason("Schedule generation failed: " + e.getMessage());
            disbursementRepository.save(disbursement);

            auditService.logDisbursement(
                    disbursement.getDisbursementId(),
                    "FAILED",
                    loan.getLoanId(),
                    loan.getCustomerId(),
                    processedBy,
                    "Schedule generation failed - transaction reverted"
            );

            throw new InvalidDisbursementStateException("Schedule generation failed. Disbursement reverted.");
        }

        notificationService.createNotification(
                NotificationType.LOAN_DISBURSED,
                loan.getCustomerId(),
                Map.of(
                        "loanId", loan.getLoanId(),
                        "amount", disbursement.getAmount().toString()
                )
        );

        return mapToResponse(disbursement);
    }

    @Override
    @Transactional
    public DisbursementResponse retryDisbursement(String disbursementId, String retriedBy) {
        Disbursement disbursement = disbursementRepository.findById(disbursementId)
                .orElseThrow(() -> new DisbursementNotFoundException(disbursementId));

        if (disbursement.getStatus() == DisbursementStatus.DISBURSED ||
                disbursement.getStatus() == DisbursementStatus.CANCELLED ||
                disbursement.getStatus() == DisbursementStatus.REJECTED) {
            throw new InvalidDisbursementStateException(
                    "Cannot retry disbursement in final state: " + disbursement.getStatus());
        }

        disbursement.setStatus(DisbursementStatus.PROCESSING);
        disbursement.setFailureReason(null);
        disbursement.setRetryCount(disbursement.getRetryCount() + 1);
        disbursement.setUpdatedBy(retriedBy);
        disbursementRepository.save(disbursement);

        auditService.logDisbursement(
                disbursement.getDisbursementId(),
                "RETRY",
                disbursement.getLoanId(),
                disbursement.getCustomerId(),
                retriedBy,
                "Disbursement retry initiated - attempt " + disbursement.getRetryCount()
        );

        return processDisbursement(disbursementId, retriedBy);
    }

    @Override
    @Transactional
    public DisbursementResponse cancelDisbursement(String disbursementId, String cancelledBy, String reason) {
        Disbursement disbursement = disbursementRepository.findById(disbursementId)
                .orElseThrow(() -> new DisbursementNotFoundException(disbursementId));

        Disbursement oldDisbursement = cloneDisbursement(disbursement);

        if (disbursement.getStatus() != DisbursementStatus.PENDING &&
                disbursement.getStatus() != DisbursementStatus.APPROVED) {
            throw new InvalidDisbursementStateException(
                    "Only PENDING or APPROVED disbursements can be cancelled. Current status: " + disbursement.getStatus());
        }

        disbursement.setStatus(DisbursementStatus.CANCELLED);
        disbursement.setRejectionReason(reason);
        disbursement.setUpdatedBy(cancelledBy);

        Disbursement updated = disbursementRepository.save(disbursement);

        auditService.logUpdate("DISBURSEMENT", updated.getDisbursementId(), oldDisbursement, updated, cancelledBy, "ADMIN");
        auditService.logDisbursement(
                updated.getDisbursementId(),
                "CANCELLED",
                updated.getLoanId(),
                updated.getCustomerId(),
                cancelledBy,
                "Disbursement cancelled: " + reason
        );

        return mapToResponse(updated);
    }

    private String generateTransactionReference() {
        return "TXN" + System.currentTimeMillis();
    }

    private String generateUTR() {
        return "UTR" + System.currentTimeMillis();
    }

    private Disbursement cloneDisbursement(Disbursement d) {
        return Disbursement.builder()
                .disbursementId(d.getDisbursementId())
                .status(d.getStatus())
                .amount(d.getAmount())
                .build();
    }

    private DisbursementResponse mapToResponse(Disbursement disbursement) {
        return DisbursementResponse.builder()
                .disbursementId(disbursement.getDisbursementId())
                .loanId(disbursement.getLoanId())
                .customerId(disbursement.getCustomerId())
                .customerName(disbursement.getCustomerName())
                .applicationId(disbursement.getApplicationId())
                .amount(disbursement.getAmount())
                .mode(disbursement.getMode())
                .status(disbursement.getStatus())
                .requestedDate(disbursement.getRequestedDate())
                .disbursedDate(disbursement.getDisbursedDate())
                .accountHolderName(disbursement.getAccountHolderName())
                .accountNumber(disbursement.getAccountNumber())
                .ifscCode(disbursement.getIfscCode())
                .bankName(disbursement.getBankName())
                .branchName(disbursement.getBranchName())
                .transactionReference(disbursement.getTransactionReference())
                .utrNumber(disbursement.getUtrNumber())
                .chequeNumber(disbursement.getChequeNumber())
                .ddNumber(disbursement.getDdNumber())
                .failureReason(disbursement.getFailureReason())
                .retryCount(disbursement.getRetryCount())
                .approvedBy(disbursement.getApprovedBy())
                .approvedDate(disbursement.getApprovedDate())
                .rejectedBy(disbursement.getRejectedBy())
                .rejectedDate(disbursement.getRejectedDate())
                .rejectionReason(disbursement.getRejectionReason())
                .remarks(disbursement.getRemarks())
                .build();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
