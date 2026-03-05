package com.lms.loan.service;

import com.lms.loan.dto.response.LoanRepaymentMonitoringResponse;
import com.lms.loan.dto.response.RepaymentScheduleResponse;
import com.lms.loan.dto.response.TransactionResponse;
import com.lms.loan.entity.Loan;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.entity.Transaction;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.enum_.TransactionStatus;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;
import com.lms.loan.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AdminRepaymentMonitoringServiceImpl implements AdminRepaymentMonitoringService {

    private final LoanRepository loanRepository;
    private final CustomerRepository customerRepository;
    private final RepaymentScheduleRepository scheduleRepository;
    private final TransactionRepository transactionRepository;

    @Override
    public Page<LoanRepaymentMonitoringResponse> getLoanRepaymentOverview(String search, String loanStatus, Pageable pageable) {
        // Apply filtering first, then paginate the mapped result to avoid empty pages when
        // records exist outside the current DB page slice.
        List<LoanRepaymentMonitoringResponse> mapped = loanRepository.findAll().stream()
                .filter(loan -> filterLoan(loan, search, loanStatus))
                .map(this::mapLoanMonitoring)
                .toList();
        return toPage(mapped, pageable);
    }

    @Override
    public Page<RepaymentScheduleResponse> getOverdueSchedules(Pageable pageable) {
        List<RepaymentScheduleResponse> overdue = scheduleRepository
                .findByStatusAndDueDateBefore(RepaymentStatus.PENDING, LocalDate.now())
                .stream()
                .map(this::mapSchedule)
                .toList();
        return toPage(overdue, pageable);
    }

    @Override
    public Page<TransactionResponse> getFailedTransactions(Pageable pageable) {
        Page<Transaction> page = transactionRepository.findByStatusIn(
                List.of(TransactionStatus.FAILED, TransactionStatus.RETRY_PENDING), pageable);
        return page.map(this::mapTransaction);
    }

    @Override
    public Page<TransactionResponse> getSuspiciousTransactions(Pageable pageable) {
        return transactionRepository.findBySuspiciousTrue(pageable).map(this::mapTransaction);
    }

    private boolean filterLoan(Loan loan, String search, String loanStatus) {
        boolean statusOk = true;
        if (loanStatus != null && !loanStatus.isBlank()) {
            statusOk = loan.getStatus().name().equalsIgnoreCase(loanStatus);
        }

        boolean searchOk = true;
        if (search != null && !search.isBlank()) {
            String needle = search.toLowerCase(Locale.ROOT);
            searchOk = loan.getLoanId().toLowerCase(Locale.ROOT).contains(needle)
                    || loan.getCustomerId().toLowerCase(Locale.ROOT).contains(needle)
                    || String.valueOf(loan.getCustomerName()).toLowerCase(Locale.ROOT).contains(needle);
        }
        return statusOk && searchOk;
    }

    private LoanRepaymentMonitoringResponse mapLoanMonitoring(Loan loan) {
        List<RepaymentSchedule> schedules = scheduleRepository.findByLoanIdOrderByEmiNumberAsc(loan.getLoanId());
        long overdueCount = schedules.stream()
                .filter(s -> s.getStatus() == RepaymentStatus.PENDING && s.getDueDate().isBefore(LocalDate.now()))
                .count();
        long pendingCount = schedules.stream()
                .filter(s -> s.getStatus() == RepaymentStatus.PENDING)
                .count();
        List<Transaction> transactions = transactionRepository.findByLoanIdOrderByTransactionDateDesc(loan.getLoanId());
        long failedCount = transactions.stream()
                .filter(t -> t.getStatus() == TransactionStatus.FAILED || t.getStatus() == TransactionStatus.RETRY_PENDING)
                .count();
        long suspiciousCount = transactions.stream().filter(Transaction::isSuspicious).count();

        return LoanRepaymentMonitoringResponse.builder()
                .loanId(loan.getLoanId())
                .customerId(loan.getCustomerId())
                .customerName(resolveCustomerName(loan.getCustomerId(), loan.getCustomerName()))
                .status(loan.getStatus())
                .approvedAmount(loan.getApprovedAmount())
                .outstandingPrincipal(loan.getOutstandingPrincipal())
                .totalSchedules(schedules.size())
                .overdueCount(overdueCount)
                .pendingCount(pendingCount)
                .failedTransactionCount(failedCount)
                .suspiciousTransactionCount(suspiciousCount)
                .updatedAt(loan.getUpdatedAt())
                .build();
    }

    private RepaymentScheduleResponse mapSchedule(RepaymentSchedule schedule) {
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

    private TransactionResponse mapTransaction(Transaction transaction) {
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

    private <T> Page<T> toPage(List<T> items, Pageable pageable) {
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), items.size());
        if (start >= items.size()) {
            return new PageImpl<>(List.of(), pageable, items.size());
        }
        return new PageImpl<>(items.subList(start, end), pageable, items.size());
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
}
