package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.lms.loan.dto.request.ForeclosureRequest;
import com.lms.loan.dto.response.ForeclosureResponse;
import com.lms.loan.entity.Foreclosure;
import com.lms.loan.entity.Loan;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.entity.Transaction;
import com.lms.loan.enum_.ForeclosureStatus;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.enum_.PaymentMode;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.exception.InvalidLoanStateException;
import com.lms.loan.repository.ForeclosureRepository;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;
import com.lms.loan.repository.TransactionRepository;
import com.lms.loan.repository.ApplicationRepository;

@ExtendWith(MockitoExtension.class)
class ForeclosureServiceImplTest {

    @Mock
    private ForeclosureRepository foreclosureRepository;
    @Mock
    private LoanRepository loanRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private RepaymentScheduleRepository scheduleRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private ForeclosureServiceImpl service;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "configuredForeclosureChargeRate", new BigDecimal("0.03"));
    }

    @Test
    void forecloseLoan_nonActiveLoan_throwsException() {
        ForeclosureRequest request = new ForeclosureRequest();
        request.setLoanId("L1");
        request.setAmount(new BigDecimal("1000"));
        request.setPaymentMode(PaymentMode.UPI);

        Loan loan = Loan.builder().loanId("L1").status(LoanStatus.SANCTIONED).build();
        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));
        when(foreclosureRepository.findByLoanIdAndIdempotencyKey(any(), any())).thenReturn(Optional.empty());
        when(foreclosureRepository.findTopByLoanIdOrderByCreatedAtDesc("L1")).thenReturn(Optional.empty());

        assertThrows(InvalidLoanStateException.class, () -> service.forecloseLoan(request, "admin"));
    }

    @Test
    void forecloseLoan_success() {
        ForeclosureRequest request = new ForeclosureRequest();
        request.setLoanId("L1");
        request.setAmount(new BigDecimal("1030.00"));
        request.setPaymentMode(PaymentMode.UPI);

        Loan loan = Loan.builder()
                .loanId("L1")
                .customerId("C1")
                .status(LoanStatus.ACTIVE)
                .totalPaid(BigDecimal.ZERO)
                .totalPenalty(BigDecimal.ZERO)
                .build();

        RepaymentSchedule paid1 = schedule(1, RepaymentStatus.PAID, new BigDecimal("1000"));
        RepaymentSchedule paid2 = schedule(2, RepaymentStatus.PAID, new BigDecimal("1000"));
        RepaymentSchedule paid3 = schedule(3, RepaymentStatus.PAID, new BigDecimal("1000"));
        RepaymentSchedule pending = schedule(4, RepaymentStatus.PENDING, new BigDecimal("1000"));

        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));
        when(foreclosureRepository.findByLoanIdAndIdempotencyKey(any(), any())).thenReturn(Optional.empty());
        when(foreclosureRepository.findTopByLoanIdOrderByCreatedAtDesc("L1")).thenReturn(Optional.empty());
        when(scheduleRepository.findByLoanIdOrderByEmiNumberAsc("L1")).thenReturn(List.of(paid1, paid2, paid3, pending));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction t = inv.getArgument(0);
            t.setTransactionId("TXN-F1");
            return t;
        });
        when(foreclosureRepository.save(any(Foreclosure.class))).thenAnswer(inv -> {
            Foreclosure f = inv.getArgument(0);
            if (f.getForeclosureId() == null) {
                f.setForeclosureId("F1");
            }
            return f;
        });

        ForeclosureResponse response = service.forecloseLoan(request, "admin");

        assertEquals("F1", response.getForeclosureId());
        assertEquals(ForeclosureStatus.COMPLETED, response.getStatus());
        assertEquals(new BigDecimal("30.00"), response.getForeclosureCharges());
        verify(notificationService).createNotification(NotificationType.LOAN_CLOSED, "C1", Map.of("loanId", "L1"));
    }

    private RepaymentSchedule schedule(int emiNumber, RepaymentStatus status, BigDecimal due) {
        return RepaymentSchedule.builder()
                .loanId("L1")
                .emiNumber(emiNumber)
                .status(status)
                .dueDate(LocalDate.now().plusMonths(emiNumber))
                .emiAmount(due)
                .penaltyAmount(BigDecimal.ZERO)
                .totalDue(due)
                .build();
    }
}
