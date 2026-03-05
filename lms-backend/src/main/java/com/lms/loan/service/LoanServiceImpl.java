package com.lms.loan.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.lms.loan.dto.response.LoanResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lms.loan.constant.ErrorConstants;
import com.lms.loan.dto.request.LoanCreateRequest;
import com.lms.loan.dto.request.LoanStatusUpdateRequest;
import com.lms.loan.entity.Loan;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.exception.CustomerNotFoundException;
import com.lms.loan.exception.InvalidLoanStateException;
import com.lms.loan.exception.LoanNotFoundException;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanServiceImpl implements LoanService {

    private final LoanRepository loanRepository;
    private final CustomerRepository customerRepository;
    private final RepaymentScheduleRepository scheduleRepository;
    private final AuditService auditService;

    @Override
    @Transactional
    public LoanResponse createLoan(LoanCreateRequest request, String createdBy) {
        log.info("Creating loan for application: {}", request.getApplicationId());

        // STEP 1: Validate customer exists
        if (!customerRepository.existsById(request.getCustomerId())) {
            throw new CustomerNotFoundException(request.getCustomerId());
        }

        // STEP 2: Check if loan already exists for this application
        loanRepository.findByApplicationId(request.getApplicationId())
                .ifPresent(existingLoan -> {
                    throw new InvalidLoanStateException(
                            String.format(ErrorConstants.MSG_LOAN_ALREADY_EXISTS, request.getApplicationId()));
                });

        // STEP 3: Create loan with SANCTIONED status (NOT ACTIVE!)
        Loan loan = Loan.builder()
                .applicationId(request.getApplicationId())
                .customerId(request.getCustomerId())
                .customerName(request.getCustomerName())
                .approvedAmount(request.getApprovedAmount())
                .interestRate(request.getInterestRate())
                .tenureMonths(request.getTenureMonths())
                .status(LoanStatus.SANCTIONED)  // ✅ Loan starts as SANCTIONED
                .startDate(request.getStartDate())
                .endDate(request.getStartDate().plusMonths(request.getTenureMonths()))
                .accountHolderName(request.getAccountHolderName())
                .accountNumber(request.getAccountNumber())
                .ifscCode(request.getIfscCode())
                .bankName(request.getBankName())
                .branchName(request.getBranchName())
                .outstandingPrincipal(request.getApprovedAmount())
                .totalPaid(BigDecimal.ZERO)
                .totalPenalty(BigDecimal.ZERO)
                .createdBy(createdBy)
                .createdAt(LocalDateTime.now())
                .build();

        // STEP 4: Save loan
        Loan savedLoan = loanRepository.save(loan);
        log.info("✅ Loan created with ID: {} and status: SANCTIONED", savedLoan.getLoanId());

        // ✅ AUDIT LOG - Creation
        auditService.logCreation(
                "LOAN",
                savedLoan.getLoanId(),
                savedLoan,
                createdBy,
                "SYSTEM"
        );

        // ✅ AUDIT LOG - Status specific
        auditService.logLoanStatusChange(
                savedLoan.getLoanId(),
                savedLoan.getCustomerId(),
                savedLoan.getApplicationId(),
                null,
                "SANCTIONED",
                createdBy,
                "Loan sanctioned and awaiting disbursement"
        );

        return mapToResponse(savedLoan);
    }

    @Override
    public List<LoanResponse> getAllLoans() {
        log.debug("Fetching all loans");

        return loanRepository.findAll()
                .stream()
                .map(this::reconcileLoanIfFullyPaid)
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public Page<LoanResponse> getAllLoansPaginated(Pageable pageable) {
        log.debug("Fetching loans with pagination: {}", pageable);

        return loanRepository.findAll(pageable)
                .map(this::reconcileLoanIfFullyPaid)
                .map(this::mapToResponse);
    }

    @Override
    public LoanResponse getLoanById(String loanId) {
        log.debug("Fetching loan by ID: {}", loanId);

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new LoanNotFoundException(loanId));

        return mapToResponse(reconcileLoanIfFullyPaid(loan));
    }

    @Override
    public List<LoanResponse> getLoansByCustomerId(String customerId) {
        log.debug("Fetching loans for customer: {}", customerId);

        if (!customerRepository.existsById(customerId)) {
            throw new CustomerNotFoundException(customerId);
        }

        return loanRepository.findByCustomerId(customerId)
                .stream()
                .map(this::reconcileLoanIfFullyPaid)
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public LoanResponse updateLoanStatus(String loanId, LoanStatusUpdateRequest request, String updatedBy) {
        log.info("Updating loan status for: {} to {}", loanId, request.getStatus());

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new LoanNotFoundException(loanId));

        // Store old state for audit
        LoanStatus oldStatus = loan.getStatus();

        // Validate state transition
        if (LoanStatus.CLOSED.equals(loan.getStatus()) || LoanStatus.FORECLOSED.equals(loan.getStatus())) {
            throw new InvalidLoanStateException(
                    String.format(ErrorConstants.MSG_LOAN_ALREADY_CLOSED, loan.getStatus()));
        }

        loan.setStatus(request.getStatus());
        loan.setUpdatedBy(updatedBy);
        loan.setUpdatedAt(LocalDateTime.now());

        Loan saved = loanRepository.save(loan);
        log.info("✅ Loan status updated successfully");

        // ✅ AUDIT LOG - Update
        auditService.logUpdate(
                "LOAN",
                saved.getLoanId(),
                Loan.builder().status(oldStatus).build(),
                saved,
                updatedBy,
                "ADMIN"
        );

        // ✅ AUDIT LOG - Status change specific
        auditService.logLoanStatusChange(
                saved.getLoanId(),
                saved.getCustomerId(),
                saved.getApplicationId(),
                oldStatus.name(),
                saved.getStatus().name(),
                updatedBy,
                "Loan status manually updated"
        );

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public void deleteLoan(String loanId, String deletedBy) {
        log.info("Soft-deleting loan: {}", loanId);

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new LoanNotFoundException(loanId));

        // Store old state for audit
        Loan oldLoan = cloneLoan(loan);

        // Soft delete: Mark as CLOSED
        loan.setStatus(LoanStatus.CLOSED);
        loan.setUpdatedBy(deletedBy);
        loan.setUpdatedAt(LocalDateTime.now());

        Loan saved = loanRepository.save(loan);
        log.info("✅ Loan soft-deleted successfully");

        // ✅ AUDIT LOG - Deletion
        auditService.logDeletion(
                "LOAN",
                saved.getLoanId(),
                oldLoan,
                deletedBy,
                "ADMIN",
                "Loan soft-deleted (marked as CLOSED)"
        );

        // ✅ AUDIT LOG - Status change
        auditService.logLoanStatusChange(
                saved.getLoanId(),
                saved.getCustomerId(),
                saved.getApplicationId(),
                oldLoan.getStatus().name(),
                "CLOSED",
                deletedBy,
                "Loan soft-deleted"
        );
    }

    // ============================================
    // HELPER METHODS
    // ============================================

    private Loan cloneLoan(Loan loan) {
        return Loan.builder()
                .loanId(loan.getLoanId())
                .applicationId(loan.getApplicationId())
                .customerId(loan.getCustomerId())
                .customerName(loan.getCustomerName())
                .approvedAmount(loan.getApprovedAmount())
                .interestRate(loan.getInterestRate())
                .tenureMonths(loan.getTenureMonths())
                .status(loan.getStatus())
                .startDate(loan.getStartDate())
                .endDate(loan.getEndDate())
                .disbursementId(loan.getDisbursementId())
                .disbursementDate(loan.getDisbursementDate())
                .accountHolderName(loan.getAccountHolderName())
                .accountNumber(loan.getAccountNumber())
                .ifscCode(loan.getIfscCode())
                .bankName(loan.getBankName())
                .branchName(loan.getBranchName())
                .outstandingPrincipal(loan.getOutstandingPrincipal())
                .totalPaid(loan.getTotalPaid())
                .totalPenalty(loan.getTotalPenalty())
                .build();
    }

    private LoanResponse mapToResponse(Loan loan) {
        return LoanResponse.builder()
                .loanId(loan.getLoanId())
                .applicationId(loan.getApplicationId())
                .customerId(loan.getCustomerId())
                .customerName(loan.getCustomerName())
                .approvedAmount(loan.getApprovedAmount())
                .interestRate(loan.getInterestRate())
                .tenureMonths(loan.getTenureMonths())
                .status(loan.getStatus())
                .startDate(loan.getStartDate())
                .endDate(loan.getEndDate())
                .disbursementId(loan.getDisbursementId())
                .disbursementDate(loan.getDisbursementDate())
                .accountHolderName(loan.getAccountHolderName())
                .accountNumber(loan.getAccountNumber())
                .ifscCode(loan.getIfscCode())
                .bankName(loan.getBankName())
                .branchName(loan.getBranchName())
                .outstandingPrincipal(loan.getOutstandingPrincipal())
                .totalPaid(loan.getTotalPaid())
                .totalPenalty(loan.getTotalPenalty())
                .build();
    }

    private Loan reconcileLoanIfFullyPaid(Loan loan) {
        if (loan == null || loan.getLoanId() == null) {
            return loan;
        }

        if (loan.getStatus() == LoanStatus.CLOSED || loan.getStatus() == LoanStatus.FORECLOSED) {
            return loan;
        }

        // Reconciliation only applies to repayment-active loans.
        // SANCTIONED loans have no schedule yet and must not be auto-transitioned.
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            return loan;
        }

        boolean shouldCloseByOutstanding = loan.getOutstandingPrincipal() != null
                && loan.getOutstandingPrincipal().compareTo(BigDecimal.ZERO) <= 0;
        boolean shouldCloseBySchedules = scheduleRepository.countByLoanIdAndStatus(
                loan.getLoanId(), RepaymentStatus.PENDING) == 0;

        if (shouldCloseByOutstanding || shouldCloseBySchedules) {
            loan.setStatus(LoanStatus.CLOSED);
            loan.setOutstandingPrincipal(BigDecimal.ZERO);
            return loanRepository.save(loan);
        }

        return loan;
    }
}
