package com.lms.loan.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;

import com.lms.loan.dto.request.ForeclosureRequest;
import com.lms.loan.dto.response.ForeclosureResponse;
import com.lms.loan.entity.Application;
import com.lms.loan.entity.Foreclosure;
import com.lms.loan.entity.Loan;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.entity.Transaction;
import com.lms.loan.enum_.ForeclosureStatus;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.LoanPurpose;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.enum_.TransactionStatus;
import com.lms.loan.exception.InvalidLoanStateException;
import com.lms.loan.exception.LoanNotFoundException;
import com.lms.loan.repository.ApplicationRepository;
import com.lms.loan.repository.ForeclosureRepository;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;
import com.lms.loan.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ForeclosureServiceImpl implements ForeclosureService {
    private static final BigDecimal FORECLOSURE_AMOUNT_TOLERANCE = new BigDecimal("0.50");
    private static final int MIN_EMIS_FOR_FORECLOSURE = 3;

    private final ForeclosureRepository foreclosureRepository;
    private final LoanRepository loanRepository;
    private final ApplicationRepository applicationRepository;
    private final RepaymentScheduleRepository scheduleRepository;
    private final TransactionRepository transactionRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    @Value("${loan.foreclosure.charge-rate:0.03}")
    private BigDecimal configuredForeclosureChargeRate;
    @Value("${loan.foreclosure.charge-rate.home-loan:${loan.foreclosure.charge-rate:0.03}}")
    private BigDecimal homeLoanForeclosureChargeRate;
    @Value("${loan.foreclosure.charge-rate.personal-loan:${loan.foreclosure.charge-rate:0.03}}")
    private BigDecimal personalLoanForeclosureChargeRate;
    @Value("${loan.foreclosure.charge-rate.car-loan:${loan.foreclosure.charge-rate:0.03}}")
    private BigDecimal carLoanForeclosureChargeRate;
    @Value("${loan.foreclosure.charge-rate.education-loan:${loan.foreclosure.charge-rate:0.03}}")
    private BigDecimal educationLoanForeclosureChargeRate;
    @Value("${loan.foreclosure.charge-rate.business-loan:${loan.foreclosure.charge-rate:0.03}}")
    private BigDecimal businessLoanForeclosureChargeRate;
    @Value("${loan.foreclosure.charge-rate.medical-loan:${loan.foreclosure.charge-rate:0.03}}")
    private BigDecimal medicalLoanForeclosureChargeRate;

    @Override
    @Transactional
    public ForeclosureResponse forecloseLoan(ForeclosureRequest request, String actor) {
        Loan loan = loanRepository.findById(request.getLoanId())
                .orElseThrow(() -> new LoanNotFoundException(request.getLoanId()));

        String idempotencyKey = buildIdempotencyKey(request);
        Foreclosure existingByKey = foreclosureRepository
                .findByLoanIdAndIdempotencyKey(loan.getLoanId(), idempotencyKey)
                .orElse(null);
        if (existingByKey != null) {
            return mapToResponse(existingByKey);
        }

        Foreclosure latestForeclosure = foreclosureRepository
                .findTopByLoanIdOrderByCreatedAtDesc(loan.getLoanId())
                .orElse(null);
        if (latestForeclosure != null && latestForeclosure.getStatus() == ForeclosureStatus.COMPLETED) {
            return mapToResponse(latestForeclosure);
        }

        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new InvalidLoanStateException(
                    "Foreclosure is allowed only for ACTIVE loans. Current status: " + loan.getStatus());
        }

        List<RepaymentSchedule> allSchedules = scheduleRepository.findByLoanIdOrderByEmiNumberAsc(loan.getLoanId());
        long paidEmiCount = allSchedules.stream()
                .filter(s -> s.getStatus() == RepaymentStatus.PAID)
                .count();
        if (paidEmiCount < MIN_EMIS_FOR_FORECLOSURE) {
            throw new InvalidLoanStateException(
                    String.format("Foreclosure is allowed only after at least %d EMIs are paid. Paid EMIs: %d",
                            MIN_EMIS_FOR_FORECLOSURE, paidEmiCount));
        }

        List<RepaymentSchedule> pendingSchedules = allSchedules.stream()
                .filter(s -> s.getStatus() == RepaymentStatus.PENDING)
                .toList();
        if (pendingSchedules.isEmpty()) {
            throw new InvalidLoanStateException("No pending schedules found for foreclosure");
        }

        // Basic foreclosure: settle all pending EMI dues in one payment.
        BigDecimal pendingDues = pendingSchedules.stream()
                .map(s -> safe(s.getTotalDue() != null ? s.getTotalDue() : s.calculateTotalDue()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal penaltyDues = pendingSchedules.stream()
                .map(s -> safe(s.getPenaltyAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal foreclosureChargeRate = resolveForeclosureChargeRate(loan);
        BigDecimal foreclosureCharges = pendingDues
                .multiply(foreclosureChargeRate)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal foreclosureAmount = pendingDues
                .add(foreclosureCharges)
                .setScale(2, RoundingMode.HALF_UP);

        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidLoanStateException("Foreclosure amount must be greater than zero");
        }

        BigDecimal delta = request.getAmount().subtract(foreclosureAmount).abs();
        if (delta.compareTo(FORECLOSURE_AMOUNT_TOLERANCE) > 0) {
            throw new InvalidLoanStateException("Foreclosure amount mismatch. Expected: " + foreclosureAmount);
        }

        Foreclosure foreclosure = Foreclosure.builder()
                .loanId(loan.getLoanId())
                .customerId(loan.getCustomerId())
                .outstandingAmount(foreclosureAmount)
                .paidAmount(request.getAmount())
                .accruedInterest(BigDecimal.ZERO)
                .foreclosureCharges(foreclosureCharges)
                .pendingDues(pendingDues)
                .penaltyDues(penaltyDues)
                .foreclosureChargeRate(foreclosureChargeRate)
                .status(ForeclosureStatus.REQUESTED)
                .paymentMode(request.getPaymentMode())
                .requestedDate(LocalDate.now())
                .remarks(request.getRemarks())
                .idempotencyKey(idempotencyKey)
                .createdBy(actor)
                .createdAt(LocalDateTime.now())
                .build();
        foreclosure = foreclosureRepository.save(foreclosure);

        String txnRef = "FORECLOSE-" + loan.getLoanId() + "-" + System.currentTimeMillis();
        // Record one consolidated foreclosure payment transaction for full amount paid by customer.
        RepaymentSchedule anchorSchedule = pendingSchedules.get(0);
        Transaction foreclosureTxn = transactionRepository.save(Transaction.builder()
                .idempotencyKey("FORECLOSE-TXN-" + loan.getLoanId() + "-" + System.currentTimeMillis())
                .loanId(loan.getLoanId())
                .scheduleId(anchorSchedule.getScheduleId())
                .amount(request.getAmount())
                .mode(request.getPaymentMode())
                .status(TransactionStatus.SUCCESS)
                .paymentGatewayReference(txnRef)
                .bankReference(txnRef)
                .remarks(String.format(
                        "Foreclosure payment: pendingDues=%s, charges=%s (rate=%s)",
                        pendingDues, foreclosureCharges, foreclosureChargeRate))
                .createdBy(actor)
                .transactionDate(LocalDateTime.now())
                .build());

        for (RepaymentSchedule schedule : pendingSchedules) {
            BigDecimal due = schedule.getTotalDue() != null ? schedule.getTotalDue() : schedule.calculateTotalDue();
            schedule.markAsPaid(
                    due,
                    foreclosureTxn.getTransactionId(),
                    LocalDate.now(),
                    actor);
        }
        scheduleRepository.saveAll(pendingSchedules);

        BigDecimal currentTotalPaid = loan.getTotalPaid() != null ? loan.getTotalPaid() : BigDecimal.ZERO;
        BigDecimal currentPenalty = loan.getTotalPenalty() != null ? loan.getTotalPenalty() : BigDecimal.ZERO;
        loan.setTotalPaid(currentTotalPaid.add(request.getAmount()));
        loan.setTotalPenalty(currentPenalty.add(penaltyDues));
        loan.setOutstandingPrincipal(BigDecimal.ZERO);
        loan.setStatus(LoanStatus.CLOSED);
        loan.setUpdatedBy(actor);
        loan.setUpdatedAt(LocalDateTime.now());
        loanRepository.save(loan);

        foreclosure.setStatus(ForeclosureStatus.COMPLETED);
        foreclosure.setProcessedDate(LocalDate.now());
        foreclosure.setTransactionReference(txnRef);
        foreclosure.setUpdatedBy(actor);
        foreclosure.setUpdatedAt(LocalDateTime.now());
        Foreclosure saved = foreclosureRepository.save(foreclosure);

        auditService.logAction(
                "FORECLOSURE",
                saved.getForeclosureId(),
                "COMPLETED",
                "Loan foreclosed for loanId: " + loan.getLoanId(),
                actor,
                "SYSTEM");

        notificationService.createNotification(
                NotificationType.LOAN_CLOSED,
                loan.getCustomerId(),
                Map.of("loanId", loan.getLoanId()));

        return mapToResponse(saved);
    }

    @Override
    public ForeclosureResponse getById(String foreclosureId) {
        Foreclosure foreclosure = foreclosureRepository.findById(foreclosureId)
                .orElseThrow(() -> new IllegalArgumentException("Foreclosure not found with ID: " + foreclosureId));
        return mapToResponse(foreclosure);
    }

    @Override
    public List<ForeclosureResponse> getByLoanId(String loanId) {
        return foreclosureRepository.findByLoanIdOrderByCreatedAtDesc(loanId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private ForeclosureResponse mapToResponse(Foreclosure foreclosure) {
        return ForeclosureResponse.builder()
                .foreclosureId(foreclosure.getForeclosureId())
                .loanId(foreclosure.getLoanId())
                .customerId(foreclosure.getCustomerId())
                .outstandingAmount(foreclosure.getOutstandingAmount())
                .paidAmount(foreclosure.getPaidAmount())
                .accruedInterest(foreclosure.getAccruedInterest())
                .foreclosureCharges(foreclosure.getForeclosureCharges())
                .pendingDues(foreclosure.getPendingDues())
                .penaltyDues(foreclosure.getPenaltyDues())
                .foreclosureChargeRate(foreclosure.getForeclosureChargeRate())
                .status(foreclosure.getStatus())
                .paymentMode(foreclosure.getPaymentMode())
                .requestedDate(foreclosure.getRequestedDate())
                .processedDate(foreclosure.getProcessedDate())
                .transactionReference(foreclosure.getTransactionReference())
                .remarks(foreclosure.getRemarks())
                .createdAt(foreclosure.getCreatedAt())
                .build();
    }

    private String buildIdempotencyKey(ForeclosureRequest request) {
        return String.format("%s|%s|%s",
                request.getLoanId(),
                safe(request.getAmount()).setScale(2, java.math.RoundingMode.HALF_UP),
                request.getPaymentMode());
    }

    private BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal resolveForeclosureChargeRate(Loan loan) {
        BigDecimal rate = configuredForeclosureChargeRate;
        if (loan != null && loan.getApplicationId() != null && !loan.getApplicationId().isBlank()) {
            Application app = applicationRepository.findById(loan.getApplicationId()).orElse(null);
            if (app != null && app.getPurpose() != null) {
                rate = switch (app.getPurpose()) {
                    case HOME_LOAN -> homeLoanForeclosureChargeRate;
                    case PERSONAL_LOAN -> personalLoanForeclosureChargeRate;
                    case CAR_LOAN -> carLoanForeclosureChargeRate;
                    case EDUCATION_LOAN -> educationLoanForeclosureChargeRate;
                    case BUSINESS_LOAN -> businessLoanForeclosureChargeRate;
                    case MEDICAL_LOAN -> medicalLoanForeclosureChargeRate;
                };
            }
        }
        if (rate == null) {
            rate = BigDecimal.ZERO;
        }
        if (rate.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        if (rate.compareTo(BigDecimal.ONE) > 0) {
            return BigDecimal.ONE;
        }
        return rate;
    }

}
