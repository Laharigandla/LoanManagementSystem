package com.lms.loan.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.lms.loan.constant.ErrorConstants;
import com.lms.loan.dto.response.RepaymentScheduleResponse;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.exception.LoanNotFoundException;
import com.lms.loan.exception.RepaymentScheduleNotFoundException;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;
import com.lms.loan.util.EmiCalculator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class RepaymentScheduleServiceImpl implements RepaymentScheduleService {

    private final RepaymentScheduleRepository scheduleRepository;
    private final LoanRepository loanRepository;
    private final AuditService auditService;

    @Override
    @Transactional
    public void generateSchedule(String loanId, BigDecimal approvedAmount,
                                 BigDecimal annualInterestRate, int tenureMonths,
                                 LocalDate disbursementDate, String createdBy) {
        log.info("Generating repayment schedule for loan: {}, amount: {}, rate: {}, tenure: {}, disbursementDate: {}",
                loanId, approvedAmount, annualInterestRate, tenureMonths, disbursementDate);

        // Calculate EMI using utility
        BigDecimal emiAmount = EmiCalculator.calculateEmi(approvedAmount, annualInterestRate, tenureMonths);
        log.debug("Calculated EMI: {}", emiAmount);

        List<RepaymentSchedule> schedules = new ArrayList<>();
        BigDecimal outstandingPrincipal = approvedAmount;

        for (int i = 1; i <= tenureMonths; i++) {
            // Calculate interest and principal components
            BigDecimal interestAmount = EmiCalculator.calculateInterest(outstandingPrincipal, annualInterestRate);
            BigDecimal principalAmount = EmiCalculator.calculatePrincipal(emiAmount, interestAmount);

            // Reduce outstanding principal
            outstandingPrincipal = outstandingPrincipal.subtract(principalAmount);

            // For last EMI, adjust for rounding differences
            if (i == tenureMonths) {
                principalAmount = principalAmount.add(outstandingPrincipal);
                outstandingPrincipal = BigDecimal.ZERO;
            }

            // Due date calculated from disbursementDate
            LocalDate dueDate = disbursementDate.plusMonths(i);

            RepaymentSchedule schedule = RepaymentSchedule.builder()
                    .loanId(loanId)
                    .emiNumber(i)
                    .dueDate(dueDate)
                    .emiAmount(emiAmount)
                    .principalAmount(principalAmount)
                    .interestAmount(interestAmount)
                    .outstandingPrincipal(outstandingPrincipal)
                    .status(RepaymentStatus.PENDING)
                    .penaltyAmount(BigDecimal.ZERO)
                    .paidAmount(BigDecimal.ZERO)
                    .createdBy(createdBy)
                    .createdAt(LocalDateTime.now())
                    .build();

            schedule.setTotalDue(schedule.calculateTotalDue());
            schedules.add(schedule);

            log.trace("EMI {}: DueDate={}, Principal={}, Interest={}, Outstanding={}",
                    i, dueDate, principalAmount, interestAmount, outstandingPrincipal);
        }

        // Save all schedules
        List<RepaymentSchedule> savedSchedules = scheduleRepository.saveAll(schedules);
        log.info("✅ Generated {} EMI schedules for loan: {}", savedSchedules.size(), loanId);

        // ✅ AUDIT LOG - Schedule generation
        // Get customer ID from loan
        loanRepository.findById(loanId).ifPresent(loan -> {
            auditService.logScheduleGeneration(
                    loanId,
                    loan.getCustomerId(),
                    savedSchedules.size(),
                    createdBy
            );

            // Log creation of each schedule
            savedSchedules.forEach(schedule -> {
                auditService.logCreation(
                        "REPAYMENT_SCHEDULE",
                        schedule.getScheduleId(),
                        schedule,
                        createdBy,
                        "SYSTEM"
                );
            });
        });
    }

    @Override
    public List<RepaymentScheduleResponse> getScheduleByLoanId(String loanId, String actor, boolean adminUser) {
        log.debug("Fetching repayment schedule for loan: {}", loanId);

        com.lms.loan.entity.Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new LoanNotFoundException(String.format(ErrorConstants.MSG_LOAN_NOT_FOUND, loanId)));
        assertLoanOwnership(loan, actor, adminUser);

        return scheduleRepository.findByLoanIdOrderByEmiNumberAsc(loanId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public RepaymentScheduleResponse getScheduleById(String scheduleId, String actor, boolean adminUser) {
        log.debug("Fetching schedule by ID: {}", scheduleId);

        RepaymentSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new RepaymentScheduleNotFoundException(
                        String.format(ErrorConstants.MSG_SCHEDULE_NOT_FOUND, scheduleId)));
        com.lms.loan.entity.Loan loan = loanRepository.findById(schedule.getLoanId())
                .orElseThrow(() -> new LoanNotFoundException(
                        String.format(ErrorConstants.MSG_LOAN_NOT_FOUND, schedule.getLoanId())));
        assertLoanOwnership(loan, actor, adminUser);

        return mapToResponse(schedule);
    }

    @Override
    public List<RepaymentScheduleResponse> getPendingSchedules(String loanId, String actor, boolean adminUser) {
        log.debug("Fetching pending schedules for loan: {}", loanId);
        com.lms.loan.entity.Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new LoanNotFoundException(String.format(ErrorConstants.MSG_LOAN_NOT_FOUND, loanId)));
        assertLoanOwnership(loan, actor, adminUser);

        return scheduleRepository.findByLoanIdAndStatusOrderByEmiNumberAsc(loanId, RepaymentStatus.PENDING)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<RepaymentScheduleResponse> getOverdueSchedules() {
        log.debug("Fetching overdue schedules");

        LocalDate today = LocalDate.now();
        return scheduleRepository.findByStatusAndDueDateBefore(RepaymentStatus.PENDING, today)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ============================================
    // HELPER METHODS
    // ============================================

    private RepaymentScheduleResponse mapToResponse(RepaymentSchedule schedule) {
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

    private void assertLoanOwnership(com.lms.loan.entity.Loan loan, String actor, boolean adminUser) {
        if (adminUser) {
            return;
        }
        if (actor == null || actor.isBlank() || !loan.getCustomerId().equals(actor)) {
            throw new AccessDeniedException("You are not authorized to access this repayment schedule.");
        }
    }
}
