package com.lms.loan.service;

import com.lms.loan.constant.ErrorConstants;
import com.lms.loan.dto.request.ManualSettlementRequest;
import com.lms.loan.dto.request.SuspiciousFlagRequest;
import com.lms.loan.dto.request.TransactionCreateRequest;
import com.lms.loan.dto.response.RepaymentScheduleResponse;
import com.lms.loan.dto.response.TransactionResponse;
import com.lms.loan.entity.Loan;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.entity.Transaction;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.enum_.TransactionStatus;
import com.lms.loan.event.NotificationEventPublisher;
import com.lms.loan.exception.InvalidTransactionException;
import com.lms.loan.exception.LoanNotFoundException;
import com.lms.loan.exception.RepaymentScheduleNotFoundException;
import com.lms.loan.exception.TransactionNotFoundException;
import com.lms.loan.integration.payment.PaymentGatewayRequest;
import com.lms.loan.integration.payment.PaymentGatewayResult;
import com.lms.loan.integration.payment.PaymentGatewayRouter;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;
import com.lms.loan.repository.TransactionRepository;
import com.lms.loan.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final RepaymentScheduleRepository scheduleRepository;
    private final LoanRepository loanRepository;
    private final CustomerRepository customerRepository;
    private final AuditService auditService;
    private final PaymentGatewayRouter paymentGatewayRouter;
    private final NotificationEventPublisher notificationEvents;

    @Override
    @Transactional
    public TransactionResponse processPayment(TransactionCreateRequest request, String createdBy, String idempotencyKey, boolean adminUser) {
        String effectiveKey = idempotencyKey != null && !idempotencyKey.isBlank()
                ? idempotencyKey
                : "PAY-" + UUID.randomUUID();

        Transaction existingByKey = transactionRepository.findByIdempotencyKey(effectiveKey).orElse(null);
        if (existingByKey != null) {
            return mapToResponse(existingByKey);
        }

        RepaymentSchedule schedule = scheduleRepository.findById(request.getScheduleId())
                .orElseThrow(() -> new RepaymentScheduleNotFoundException(
                        String.format(ErrorConstants.MSG_SCHEDULE_NOT_FOUND, request.getScheduleId())));

        if (schedule.getStatus() == RepaymentStatus.PAID) {
            throw new InvalidTransactionException(
                    String.format(ErrorConstants.MSG_SCHEDULE_ALREADY_PAID, request.getScheduleId()));
        }

        Loan loan = getLoanById(schedule.getLoanId());
        assertLoanOwnership(loan, createdBy, adminUser);

        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new InvalidTransactionException(
                    "Cannot process payment for loan with status: " + loan.getStatus());
        }

        BigDecimal totalDue = schedule.calculateTotalDue();
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException(ErrorConstants.MSG_INVALID_PAYMENT_AMOUNT);
        }
        if (request.getAmount().compareTo(totalDue) != 0) {
            throw new InvalidTransactionException("Payment amount must match schedule total due: " + totalDue);
        }

        Transaction transaction = Transaction.builder()
                .idempotencyKey(effectiveKey)
                .loanId(loan.getLoanId())
                .scheduleId(schedule.getScheduleId())
                .amount(request.getAmount())
                .mode(request.getMode())
                .status(TransactionStatus.INITIATED)
                .paymentGatewayReference(request.getPaymentGatewayReference())
                .bankReference(request.getBankReference())
                .remarks(request.getRemarks())
                .createdBy(createdBy)
                .transactionDate(LocalDateTime.now())
                .build();
        transaction = transactionRepository.save(transaction);

        PaymentGatewayResult gatewayResult = paymentGatewayRouter.resolve().process(
                PaymentGatewayRequest.builder()
                        .transactionId(transaction.getTransactionId())
                        .idempotencyKey(effectiveKey)
                        .loanId(loan.getLoanId())
                        .scheduleId(schedule.getScheduleId())
                        .amount(request.getAmount())
                        .mode(request.getMode())
                        .paymentGatewayReference(request.getPaymentGatewayReference())
                        .bankReference(request.getBankReference())
                        .build()
        );

        if (gatewayResult.getOutcome() == com.lms.loan.integration.payment.PaymentGatewayOutcome.SUCCESS) {
            return finalizeSuccess(transaction, schedule, loan, createdBy, gatewayResult);
        }

        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setFailureReason(gatewayResult.getFailureReason());
        transaction.setPaymentGatewayReference(gatewayResult.getGatewayReference());
        transaction.setBankReference(gatewayResult.getBankReference());
        transaction.setUpdatedBy(createdBy);
        transaction = transactionRepository.save(transaction);

        auditService.logTransaction(
                transaction.getTransactionId(),
                "FAILED",
                loan.getLoanId(),
                schedule.getScheduleId(),
                request.getAmount().toString(),
                createdBy
        );

        notificationEvents.publish(
                NotificationType.PAYMENT_FAILED,
                loan.getCustomerId(),
                Map.of(
                        "amount", request.getAmount().toString(),
                        "transactionId", transaction.getTransactionId(),
                        "loanId", loan.getLoanId()
                )
        );

        return mapToResponse(transaction);
    }

    @Override
    public TransactionResponse getTransactionById(String transactionId, String actor, boolean adminUser) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        String.format(ErrorConstants.MSG_TRANSACTION_NOT_FOUND, transactionId)));
        Loan loan = getLoanById(transaction.getLoanId());
        assertLoanOwnership(loan, actor, adminUser);
        return mapToResponse(transaction);
    }

    @Override
    public List<TransactionResponse> getTransactionsByLoanId(String loanId, String actor, boolean adminUser) {
        Loan loan = getLoanById(loanId);
        assertLoanOwnership(loan, actor, adminUser);
        return transactionRepository.findByLoanIdOrderByTransactionDateDesc(loanId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<TransactionResponse> getTransactionsByScheduleId(String scheduleId, String actor, boolean adminUser) {
        RepaymentSchedule schedule = getScheduleById(scheduleId);
        Loan loan = getLoanById(schedule.getLoanId());
        assertLoanOwnership(loan, actor, adminUser);
        return transactionRepository.findByScheduleIdOrderByTransactionDateDesc(scheduleId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public Page<TransactionResponse> getAllTransactions(Pageable pageable, String actor, boolean adminUser) {
        if (adminUser) {
            return transactionRepository.findAll(pageable).map(this::mapToResponse);
        }
        List<String> loanIds = loanRepository.findByCustomerId(actor).stream().map(Loan::getLoanId).toList();
        if (loanIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return transactionRepository.findByLoanIdInOrderByTransactionDateDesc(loanIds, pageable).map(this::mapToResponse);
    }

    @Override
    @Transactional
    public TransactionResponse retryTransaction(String transactionId, String retriedBy, boolean adminUser) {
        Transaction original = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        String.format(ErrorConstants.MSG_TRANSACTION_NOT_FOUND, transactionId)));
        Loan loan = getLoanById(original.getLoanId());
        assertLoanOwnership(loan, retriedBy, adminUser);

        if (original.getStatus() != TransactionStatus.FAILED) {
            throw new InvalidTransactionException("Can retry only FAILED transactions.");
        }

        original.setStatus(TransactionStatus.RETRY_PENDING);
        original.setUpdatedBy(retriedBy);
        transactionRepository.save(original);

        auditService.logAction(
                "TRANSACTION",
                original.getTransactionId(),
                "RETRY_PENDING",
                "Transaction marked retry pending",
                retriedBy,
                "CUSTOMER"
        );

        TransactionCreateRequest retryRequest = TransactionCreateRequest.builder()
                .scheduleId(original.getScheduleId())
                .amount(original.getAmount())
                .mode(original.getMode())
                .paymentGatewayReference(original.getPaymentGatewayReference())
                .bankReference(original.getBankReference())
                .remarks("Retry for " + original.getTransactionId())
                .build();

        return processPayment(
                retryRequest,
                retriedBy,
                "RETRY-" + original.getTransactionId() + "-" + System.currentTimeMillis(),
                adminUser);
    }

    @Override
    @Transactional
    public RepaymentScheduleResponse markManualSettlement(String scheduleId, ManualSettlementRequest request, String admin) {
        RepaymentSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new RepaymentScheduleNotFoundException(
                        String.format(ErrorConstants.MSG_SCHEDULE_NOT_FOUND, scheduleId)));

        if (schedule.getStatus() == RepaymentStatus.PAID) {
            throw new InvalidTransactionException("Schedule is already settled.");
        }

        Loan loan = loanRepository.findById(schedule.getLoanId())
                .orElseThrow(() -> new LoanNotFoundException(String.format(ErrorConstants.MSG_LOAN_NOT_FOUND, schedule.getLoanId())));

        Transaction manualTxn = Transaction.builder()
                .idempotencyKey("MANUAL-" + scheduleId + "-" + System.currentTimeMillis())
                .loanId(loan.getLoanId())
                .scheduleId(scheduleId)
                .amount(request.getAmount())
                .mode(request.getMode())
                .status(TransactionStatus.SUCCESS)
                .bankReference(request.getBankReference())
                .remarks(request.getRemarks() != null ? request.getRemarks() : "Manual settlement by admin")
                .createdBy(admin)
                .transactionDate(LocalDateTime.now())
                .build();
        manualTxn = transactionRepository.save(manualTxn);

        schedule.markAsPaid(request.getAmount(), manualTxn.getTransactionId(), LocalDate.now(), admin);
        scheduleRepository.save(schedule);

        loan.recordPayment(schedule.getPrincipalAmount(), schedule.getPenaltyAmount());
        reconcileLoanClosureState(loan, admin);
        loanRepository.save(loan);

        auditService.logAction(
                "REPAYMENT_SCHEDULE",
                scheduleId,
                "MANUAL_SETTLEMENT",
                "Manual settlement by admin",
                admin,
                "ADMIN"
        );

        return RepaymentScheduleResponse.builder()
                .scheduleId(schedule.getScheduleId())
                .loanId(schedule.getLoanId())
                .emiNumber(schedule.getEmiNumber())
                .dueDate(schedule.getDueDate())
                .emiAmount(schedule.getEmiAmount())
                .principalAmount(schedule.getPrincipalAmount())
                .interestAmount(schedule.getInterestAmount())
                .outstandingPrincipal(schedule.getOutstandingPrincipal())
                .status(schedule.getStatus())
                .paidDate(schedule.getPaidDate())
                .paidAmount(schedule.getPaidAmount())
                .lastTransactionId(schedule.getLastTransactionId())
                .penaltyAmount(schedule.getPenaltyAmount())
                .totalDue(schedule.getTotalDue())
                .build();
    }

    @Override
    @Transactional
    public TransactionResponse flagSuspiciousActivity(String transactionId, SuspiciousFlagRequest request, String admin) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        String.format(ErrorConstants.MSG_TRANSACTION_NOT_FOUND, transactionId)));
        transaction.setSuspicious(true);
        transaction.setSuspiciousReason(request.getReason());
        transaction.setUpdatedBy(admin);
        transaction = transactionRepository.save(transaction);

        auditService.logAction(
                "TRANSACTION",
                transactionId,
                "FLAG_SUSPICIOUS",
                request.getReason(),
                admin,
                "ADMIN"
        );

        return mapToResponse(transaction);
    }

    private TransactionResponse finalizeSuccess(Transaction transaction,
                                                RepaymentSchedule schedule,
                                                Loan loan,
                                                String actor,
                                                PaymentGatewayResult gatewayResult) {
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setPaymentGatewayReference(gatewayResult.getGatewayReference());
        transaction.setBankReference(gatewayResult.getBankReference());
        transaction.setUpdatedBy(actor);
        transaction = transactionRepository.save(transaction);

        schedule.markAsPaid(transaction.getAmount(), transaction.getTransactionId(), LocalDate.now(), actor);
        scheduleRepository.save(schedule);

        LoanStatus previousStatus = loan.getStatus();
        loan.recordPayment(schedule.getPrincipalAmount(), schedule.getPenaltyAmount());
        reconcileLoanClosureState(loan, actor);
        loanRepository.save(loan);

        auditService.logTransaction(
                transaction.getTransactionId(),
                "SUCCESS",
                loan.getLoanId(),
                schedule.getScheduleId(),
                transaction.getAmount().toString(),
                actor
        );

        notificationEvents.publish(
                NotificationType.PAYMENT_SUCCESS,
                loan.getCustomerId(),
                Map.of(
                        "amount", transaction.getAmount().toString(),
                        "transactionId", transaction.getTransactionId(),
                        "loanId", loan.getLoanId()
                )
        );

        if (previousStatus != LoanStatus.CLOSED && loan.getStatus() == LoanStatus.CLOSED) {
            notificationEvents.publish(
                    NotificationType.LOAN_CLOSED,
                    loan.getCustomerId(),
                    Map.of("loanId", loan.getLoanId())
            );
        }

        return mapToResponse(transaction);
    }

    private TransactionResponse mapToResponse(Transaction transaction) {
        Loan loan = loanRepository.findById(transaction.getLoanId()).orElse(null);
        return TransactionResponse.builder()
                .transactionId(transaction.getTransactionId())
                .loanId(transaction.getLoanId())
                .customerId(loan != null ? loan.getCustomerId() : null)
                .customerName(loan != null ? resolveCustomerName(loan.getCustomerId(), loan.getCustomerName()) : null)
                .scheduleId(transaction.getScheduleId())
                .amount(transaction.getAmount())
                .mode(transaction.getMode())
                .status(transaction.getStatus())
                .transactionDate(transaction.getTransactionDate())
                .paymentGatewayReference(transaction.getPaymentGatewayReference())
                .bankReference(transaction.getBankReference())
                .failureReason(transaction.getFailureReason())
                .remarks(transaction.getRemarks())
                .suspicious(transaction.isSuspicious())
                .suspiciousReason(transaction.getSuspiciousReason())
                .build();
    }

    private String resolveCustomerName(String customerId, String candidateName) {
        if (candidateName != null && !candidateName.isBlank()) {
            return candidateName;
        }
        if (customerId == null || customerId.isBlank()) {
            return null;
        }
        return customerRepository.findById(customerId).map(c -> c.getName()).orElse(null);
    }

    private RepaymentSchedule getScheduleById(String scheduleId) {
        return scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new RepaymentScheduleNotFoundException(
                        String.format(ErrorConstants.MSG_SCHEDULE_NOT_FOUND, scheduleId)));
    }

    private Loan getLoanById(String loanId) {
        return loanRepository.findById(loanId)
                .orElseThrow(() -> new LoanNotFoundException(
                        String.format(ErrorConstants.MSG_LOAN_NOT_FOUND, loanId)));
    }

    private void assertLoanOwnership(Loan loan, String actor, boolean adminUser) {
        if (adminUser) {
            return;
        }
        if (actor == null || actor.isBlank() || !loan.getCustomerId().equals(actor)) {
            throw new AccessDeniedException("You are not authorized to access this loan transaction data.");
        }
    }

    private void reconcileLoanClosureState(Loan loan, String actor) {
        long pendingCount = scheduleRepository.countByLoanIdAndStatus(loan.getLoanId(), RepaymentStatus.PENDING);
        if (pendingCount == 0) {
            loan.setStatus(LoanStatus.CLOSED);
            if (loan.getOutstandingPrincipal() == null
                    || loan.getOutstandingPrincipal().compareTo(BigDecimal.ZERO) < 0) {
                loan.setOutstandingPrincipal(BigDecimal.ZERO);
            }
        }
        loan.setUpdatedBy(actor);
    }
}
