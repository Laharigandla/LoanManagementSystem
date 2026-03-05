package com.lms.loan.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.lms.loan.enum_.NotificationType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lms.loan.constant.ErrorConstants;
import com.lms.loan.config.LoanInterestConfig;
import com.lms.loan.dto.ApplicationStatistics;
import com.lms.loan.dto.request.ApplicationCreateRequest;
import com.lms.loan.dto.request.ApplicationReviewRequest;
import com.lms.loan.dto.request.LoanCreateRequest;
import com.lms.loan.dto.response.ApplicationResponse;
import com.lms.loan.dto.response.LoanResponse;
import com.lms.loan.entity.Application;
import com.lms.loan.entity.Customer;
import com.lms.loan.entity.Kyc;
import com.lms.loan.enum_.ApplicationStatus;
import com.lms.loan.enum_.KycStatus;
import com.lms.loan.enum_.LoanType;
import com.lms.loan.exception.*;
import com.lms.loan.repository.ApplicationRepository;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.KycRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
//resolved
@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final CustomerRepository customerRepository;
    private final KycRepository kycRepository;
    private final LoanService loanService;
    private final AuditService auditService; // ✅ ADDED
    private final NotificationService notificationService;
    private final LoanInterestConfig loanInterestConfig;

    @Value("${loan.approval.min-percentage:80}")
    private int minApprovalPercentage;

    @Value("${loan.approval.max-percentage:100}")
    private int maxApprovalPercentage;

    @Value("${loan.minimum-amount:10000}")
    private BigDecimal minimumLoanAmount;

    @Value("${loan.maximum-amount:10000000}")
    private BigDecimal maximumLoanAmount;

    @Override
    @Transactional
    public ApplicationResponse createApplication(ApplicationCreateRequest request, String user) {
        log.info("Creating application for customer: {}", request.getCustomerId());

        // STEP 1: Validate customer exists
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new CustomerNotFoundException(request.getCustomerId()));

        log.debug("Customer found: {}", customer.getName());

        // STEP 2: Validate KYC is in approved-equivalent state (APPROVED or legacy VERIFIED)
        Kyc kyc = kycRepository.findByCustomerId(customer.getCustomerId())
                .stream()
                .filter(existing -> existing.getStatus() != null && existing.getStatus().isApprovedEquivalent())
                .findFirst()
                .orElseThrow(() -> new InvalidApplicationStateException(ErrorConstants.MSG_KYC_NOT_VERIFIED));

        log.debug("Verified KYC found for customer: {}", customer.getCustomerId());

        // STEP 3: Check for duplicate pending application
        if (applicationRepository.existsByCustomerIdAndStatus(customer.getCustomerId(), ApplicationStatus.PENDING)) {
            throw new DuplicateApplicationException(ErrorConstants.MSG_APPLICATION_DUPLICATE);
        }

        // STEP 4: Validate requested amount
        validateLoanAmount(request.getRequestedAmount());

        // STEP 5: Create application
        Application application = Application.builder()
                .customerId(customer.getCustomerId())
                .customerName(request.getCustomerName())
                .customerEmail(request.getCustomerEmail())
                .customerPhone(request.getCustomerPhone())
                .requestedAmount(request.getRequestedAmount())
                .requestedTenure(request.getRequestedTenure())
                .purpose(request.getPurpose())
                .purposeDescription(request.getPurposeDescription())
                .monthlyIncome(request.getMonthlyIncome())
                .employmentType(request.getEmploymentType())
                .employerName(request.getEmployerName())
                .creditScore(request.getCreditScore())
                .accountHolderName(request.getAccountHolderName())
                .accountNumber(request.getAccountNumber())
                .ifscCode(request.getIfscCode())
                .bankName(request.getBankName())
                .branchName(request.getBranchName())
                .productDetails(request.getProductDetails())
                .status(ApplicationStatus.PENDING)
                .appliedDate(LocalDate.now())
                .createdBy(user)
                .createdAt(LocalDateTime.now())
                .build();

        Application saved = applicationRepository.save(application);
        log.info("Application created with ID: {}", saved.getId());

        // ✅ AUDIT LOG
        auditService.logCreation("APPLICATION", saved.getId(), saved, user, "CUSTOMER");

        // ✅ SEND NOTIFICATION
        notificationService.createNotification(
                NotificationType.APPLICATION_SUBMITTED,
                saved.getCustomerId(),
                Map.of(
                        "applicationId", saved.getId(),
                        "amount", saved.getRequestedAmount().toString()
                )
        );

        return mapToResponse(saved);

    }

    @Override
    public ApplicationResponse getById(String id) {
        log.debug("Fetching application by ID: {}", id);

        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new ApplicationNotFoundException(id));

        return mapToResponse(application);
    }

    @Override
    public List<ApplicationResponse> getAll() {
        log.debug("Fetching all applications");

        return applicationRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public Page<ApplicationResponse> getAllPaginated(Pageable pageable) {
        log.debug("Fetching applications with pagination: {}", pageable);

        return applicationRepository.findAll(pageable)
                .map(this::mapToResponse);
    }

    @Override
    public List<ApplicationResponse> getByCustomerId(String customerId) {
        log.debug("Fetching applications for customer: {}", customerId);

        if (!customerRepository.existsById(customerId)) {
            throw new CustomerNotFoundException(customerId);
        }

        return applicationRepository.findByCustomerId(customerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public ApplicationResponse review(String id, ApplicationReviewRequest request, String admin) {
        log.info("Reviewing application: {} with status: {}", id, request.getStatus());

        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new ApplicationNotFoundException(id));

        // Store old state for audit
        Application oldApplication = cloneApplication(application);

        // Validate application is not already finalized
        if (application.getStatus() == ApplicationStatus.APPROVED ||
                application.getStatus() == ApplicationStatus.REJECTED) {
            throw new InvalidApplicationStateException(
                    String.format(ErrorConstants.MSG_APPLICATION_ALREADY_FINALIZED, application.getStatus()));
        }

        String loanId = null;

        if (request.getStatus() == ApplicationStatus.APPROVED) {
            loanId = handleApproval(application, request, admin);
        } else if (request.getStatus() == ApplicationStatus.REJECTED) {
            handleRejection(application, request);
        } else if (request.getStatus() == ApplicationStatus.UNDER_REVIEW) {
            application.setStatus(ApplicationStatus.UNDER_REVIEW);
            log.debug("Application moved to under review");
        } else {
            throw new InvalidApplicationStateException("Invalid status: " + request.getStatus());
        }

        application.setRemarks(request.getRemarks());
        application.setReviewedBy(admin);
        application.setReviewedDate(LocalDate.now());
        application.setUpdatedBy(admin);
        application.setUpdatedAt(LocalDateTime.now());

        Application saved = applicationRepository.save(application);
        log.info("Application reviewed successfully: {}", id);

        // ✅ AUDIT LOG - Review action
        auditService.logApplicationReview(
                saved.getId(),
                saved.getStatus().name(),
                saved.getRemarks(),
                admin,
                saved.getCustomerId(),
                loanId
        );

        // ✅ SEND NOTIFICATION BASED ON STATUS
        if (request.getStatus() == ApplicationStatus.APPROVED) {
            notificationService.createNotification(
                    NotificationType.APPLICATION_APPROVED,
                    saved.getCustomerId(),
                    Map.of(
                            "applicationId", saved.getId(),
                            "amount", saved.getApprovedAmount().toString()
                    )
            );
        } else if (request.getStatus() == ApplicationStatus.REJECTED) {
            notificationService.createNotification(
                    NotificationType.APPLICATION_REJECTED,
                    saved.getCustomerId(),
                    Map.of("applicationId", saved.getId())
            );
        } else if (request.getStatus() == ApplicationStatus.UNDER_REVIEW) {
            notificationService.createNotification(
                    NotificationType.APPLICATION_UNDER_REVIEW,
                    saved.getCustomerId(),
                    Map.of("applicationId", saved.getId())
            );
        }

//        auditService.logApplicationReview(/* ... */);

        return mapToResponse(saved);

    }

    @Override
    public ApplicationStatistics getStatistics() {
        log.debug("Calculating application statistics");

        return ApplicationStatistics.builder()
                .totalApplications(applicationRepository.count())
                .pendingApplications(applicationRepository.countByStatus(ApplicationStatus.PENDING))
                .underReviewApplications(applicationRepository.countByStatus(ApplicationStatus.UNDER_REVIEW))
                .approvedApplications(applicationRepository.countByStatus(ApplicationStatus.APPROVED))
                .rejectedApplications(applicationRepository.countByStatus(ApplicationStatus.REJECTED))
                .build();
    }

    // ========================================
    // PRIVATE HELPER METHODS
    // ========================================

    private String handleApproval(Application application, ApplicationReviewRequest request, String admin) {
        log.debug("Processing application approval");

        // Validate required fields
        if (request.getApprovedAmount() == null || request.getApprovedTenure() == null) {
            throw new InvalidApplicationStateException(
                    "Approved amount and tenure are required for approval");
        }

        BigDecimal fixedInterestRate = resolveInterestRate(application);

        validateApprovalAmount(request.getApprovedAmount(), application.getRequestedAmount());
        validateLoanAmount(request.getApprovedAmount());
        validateInterestRate(fixedInterestRate);
        validateTenure(request.getApprovedTenure());

        log.debug("All approval validations passed. Creating loan...");

        // Create loan
        LoanCreateRequest loanRequest = LoanCreateRequest.builder()
                .applicationId(application.getId())
                .customerId(application.getCustomerId())
                .customerName(application.getCustomerName())
                .approvedAmount(request.getApprovedAmount())
                .tenureMonths(request.getApprovedTenure())
                .interestRate(fixedInterestRate)
                .startDate(LocalDate.now())
                .accountHolderName(application.getAccountHolderName())
                .accountNumber(application.getAccountNumber())
                .ifscCode(application.getIfscCode())
                .bankName(application.getBankName())
                .branchName(application.getBranchName())
                .build();

        LoanResponse loan = loanService.createLoan(loanRequest, admin);

        // Update application
        application.setStatus(ApplicationStatus.APPROVED);
        application.setApprovedAmount(request.getApprovedAmount());
        application.setApprovedTenure(request.getApprovedTenure());
        application.setApprovedInterestRate(fixedInterestRate);
        application.setApprovedDate(LocalDate.now());
        application.setLoanId(loan.getLoanId());

        log.info("Application approved. Loan ID: {}", loan.getLoanId());

        return loan.getLoanId();
    }

    private BigDecimal resolveInterestRate(Application application) {
        LoanType loanType = switch (application.getPurpose()) {
            case HOME_LOAN -> LoanType.HOME_LOAN;
            case PERSONAL_LOAN, MEDICAL_LOAN -> LoanType.PERSONAL_LOAN;
            case CAR_LOAN -> LoanType.AUTO_LOAN;
            case EDUCATION_LOAN -> LoanType.EDUCATION_LOAN;
            case BUSINESS_LOAN -> LoanType.BUSINESS_LOAN;
        };
        return loanInterestConfig.getInterestRate(loanType);
    }

    private void handleRejection(Application application, ApplicationReviewRequest request) {
        log.debug("Processing application rejection");

        if (request.getRejectionReason() == null || request.getRejectionReason().isBlank()) {
            throw new InvalidApplicationStateException("Rejection reason is required");
        }

        application.setStatus(ApplicationStatus.REJECTED);
        application.setRejectionReason(request.getRejectionReason());

        log.info("Application rejected. Reason: {}", request.getRejectionReason());
    }

    private void validateLoanAmount(BigDecimal amount) {
        if (amount.compareTo(minimumLoanAmount) < 0) {
            throw new InvalidApplicationStateException(
                    String.format("Amount %.2f is below minimum loan amount %.2f", amount, minimumLoanAmount));
        }

        if (amount.compareTo(maximumLoanAmount) > 0) {
            throw new InvalidApplicationStateException(
                    String.format("Amount %.2f exceeds maximum loan amount %.2f", amount, maximumLoanAmount));
        }
    }

    private void validateApprovalAmount(BigDecimal approvedAmount, BigDecimal requestedAmount) {
        BigDecimal minAllowed = requestedAmount.multiply(BigDecimal.valueOf(minApprovalPercentage / 100.0));
        BigDecimal maxAllowed = requestedAmount.multiply(BigDecimal.valueOf(maxApprovalPercentage / 100.0));

        if (approvedAmount.compareTo(maxAllowed) > 0) {
            throw new InvalidApplicationStateException(
                    String.format("Approved amount %.2f cannot exceed %d%% of requested amount %.2f",
                            approvedAmount, maxApprovalPercentage, requestedAmount));
        }

        if (approvedAmount.compareTo(minAllowed) < 0) {
            throw new InvalidApplicationStateException(
                    String.format("Approved amount %.2f is below %d%% of requested amount %.2f. Consider rejecting instead.",
                            approvedAmount, minApprovalPercentage, requestedAmount));
        }
    }

    private void validateInterestRate(BigDecimal interestRate) {
        if (interestRate.compareTo(BigDecimal.valueOf(5.0)) < 0 ||
                interestRate.compareTo(BigDecimal.valueOf(30.0)) > 0) {
            throw new InvalidApplicationStateException(
                    String.format("Interest rate %.2f%% must be between 5%% and 30%%", interestRate));
        }
    }

    private void validateTenure(Integer tenure) {
        if (tenure < 6 || tenure > 360) {
            throw new InvalidApplicationStateException(
                    String.format("Tenure %d months must be between 6 and 360 months", tenure));
        }
    }

    private Application cloneApplication(Application app) {
        return Application.builder()
                .id(app.getId())
                .status(app.getStatus())
                .build();
    }

    private ApplicationResponse mapToResponse(Application application) {
        return ApplicationResponse.builder()
                .id(application.getId())
                .customerId(application.getCustomerId())
                .customerName(application.getCustomerName())
                .customerEmail(application.getCustomerEmail())
                .customerPhone(application.getCustomerPhone())
                .requestedAmount(application.getRequestedAmount())
                .requestedTenure(application.getRequestedTenure())
                .purpose(application.getPurpose())
                .purposeDescription(application.getPurposeDescription())
                .monthlyIncome(application.getMonthlyIncome())
                .employmentType(application.getEmploymentType())
                .employerName(application.getEmployerName())
                .creditScore(application.getCreditScore())
                .accountHolderName(application.getAccountHolderName())
                .accountNumber(application.getAccountNumber())
                .ifscCode(application.getIfscCode())
                .bankName(application.getBankName())
                .branchName(application.getBranchName())
                .status(application.getStatus())
                .remarks(application.getRemarks())
                .rejectionReason(application.getRejectionReason())
                .appliedDate(application.getAppliedDate())
                .reviewedDate(application.getReviewedDate())
                .approvedDate(application.getApprovedDate())
                .approvedAmount(application.getApprovedAmount())
                .approvedTenure(application.getApprovedTenure())
                .approvedInterestRate(application.getApprovedInterestRate())
                .loanId(application.getLoanId())
                .createdBy(application.getCreatedBy())
                .reviewedBy(application.getReviewedBy())
                .createdAt(application.getCreatedAt())
                .updatedAt(application.getUpdatedAt())
                .productDetails(application.getProductDetails())
                .build();
    }
}

