package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

import com.lms.loan.dto.request.TransactionCreateRequest;
import com.lms.loan.dto.response.TransactionResponse;
import com.lms.loan.entity.Loan;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.entity.Transaction;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.enum_.PaymentMode;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.enum_.TransactionStatus;
import com.lms.loan.event.NotificationEventPublisher;
import com.lms.loan.exception.InvalidTransactionException;
import com.lms.loan.integration.payment.PaymentGatewayOutcome;
import com.lms.loan.integration.payment.PaymentGatewayRequest;
import com.lms.loan.integration.payment.PaymentGatewayResult;
import com.lms.loan.integration.payment.PaymentGatewayRouter;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;
import com.lms.loan.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private RepaymentScheduleRepository scheduleRepository;
    @Mock
    private LoanRepository loanRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private AuditService auditService;
    @Mock
    private PaymentGatewayRouter paymentGatewayRouter;
    @Mock
    private com.lms.loan.integration.payment.PaymentGateway paymentGateway;
    @Mock
    private NotificationEventPublisher notificationEvents;

    @InjectMocks
    private TransactionServiceImpl service;

    @Test
    void processPayment_success() {
        TransactionCreateRequest request = TransactionCreateRequest.builder()
                .scheduleId("S1")
                .amount(new BigDecimal("1000"))
                .mode(PaymentMode.UPI)
                .build();
        RepaymentSchedule schedule = RepaymentSchedule.builder()
                .scheduleId("S1")
                .loanId("L1")
                .status(RepaymentStatus.PENDING)
                .emiAmount(new BigDecimal("1000"))
                .penaltyAmount(BigDecimal.ZERO)
                .principalAmount(new BigDecimal("900"))
                .build();
        Loan loan = Loan.builder()
                .loanId("L1")
                .customerId("C1")
                .customerName("John")
                .status(LoanStatus.ACTIVE)
                .outstandingPrincipal(new BigDecimal("10000"))
                .build();

        when(transactionRepository.findByIdempotencyKey("KEY1")).thenReturn(Optional.empty());
        when(scheduleRepository.findById("S1")).thenReturn(Optional.of(schedule));
        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction t = inv.getArgument(0);
            if (t.getTransactionId() == null) {
                t.setTransactionId("T1");
            }
            return t;
        });
        when(paymentGatewayRouter.resolve()).thenReturn(paymentGateway);
        when(paymentGateway.process(any(PaymentGatewayRequest.class)))
                .thenReturn(PaymentGatewayResult.builder()
                        .outcome(PaymentGatewayOutcome.SUCCESS)
                        .gatewayReference("GW1")
                        .bankReference("BK1")
                        .build());
        when(scheduleRepository.countByLoanIdAndStatus("L1", RepaymentStatus.PENDING)).thenReturn(1L);
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = service.processPayment(request, "C1", "KEY1", false);

        assertNotNull(response);
        assertEquals(TransactionStatus.SUCCESS, response.getStatus());
        verify(notificationEvents).publish(eq(NotificationType.PAYMENT_SUCCESS), eq("C1"), any(Map.class));
    }

    @Test
    void processPayment_gatewayFailure_marksFailed() {
        TransactionCreateRequest request = TransactionCreateRequest.builder()
                .scheduleId("S1")
                .amount(new BigDecimal("1000"))
                .mode(PaymentMode.UPI)
                .build();
        RepaymentSchedule schedule = RepaymentSchedule.builder()
                .scheduleId("S1")
                .loanId("L1")
                .status(RepaymentStatus.PENDING)
                .emiAmount(new BigDecimal("1000"))
                .penaltyAmount(BigDecimal.ZERO)
                .build();
        Loan loan = Loan.builder().loanId("L1").customerId("C1").status(LoanStatus.ACTIVE).build();

        when(transactionRepository.findByIdempotencyKey("KEY1")).thenReturn(Optional.empty());
        when(scheduleRepository.findById("S1")).thenReturn(Optional.of(schedule));
        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> {
            Transaction t = inv.getArgument(0);
            if (t.getTransactionId() == null) {
                t.setTransactionId("T1");
            }
            return t;
        });
        when(paymentGatewayRouter.resolve()).thenReturn(paymentGateway);
        when(paymentGateway.process(any(PaymentGatewayRequest.class)))
                .thenReturn(PaymentGatewayResult.builder()
                        .outcome(PaymentGatewayOutcome.FAILED)
                        .failureReason("declined")
                        .gatewayReference("GW1")
                        .bankReference("BK1")
                        .build());

        TransactionResponse response = service.processPayment(request, "C1", "KEY1", false);

        assertEquals(TransactionStatus.FAILED, response.getStatus());
        verify(notificationEvents).publish(eq(NotificationType.PAYMENT_FAILED), eq("C1"), any(Map.class));
    }

    @Test
    void processPayment_invalidAmount_throwsException() {
        TransactionCreateRequest request = TransactionCreateRequest.builder()
                .scheduleId("S1")
                .amount(new BigDecimal("999"))
                .mode(PaymentMode.UPI)
                .build();
        RepaymentSchedule schedule = RepaymentSchedule.builder()
                .scheduleId("S1")
                .loanId("L1")
                .status(RepaymentStatus.PENDING)
                .emiAmount(new BigDecimal("1000"))
                .penaltyAmount(BigDecimal.ZERO)
                .build();
        Loan loan = Loan.builder().loanId("L1").customerId("C1").status(LoanStatus.ACTIVE).build();

        when(transactionRepository.findByIdempotencyKey("KEY1")).thenReturn(Optional.empty());
        when(scheduleRepository.findById("S1")).thenReturn(Optional.of(schedule));
        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));

        assertThrows(InvalidTransactionException.class, () -> service.processPayment(request, "C1", "KEY1", false));
    }

    @Test
    void getAllTransactions_nonAdmin_noLoans_returnsEmptyPage() {
        when(loanRepository.findByCustomerId("C1")).thenReturn(List.of());

        var result = service.getAllTransactions(org.springframework.data.domain.PageRequest.of(0, 10), "C1", false);

        assertEquals(0, result.getTotalElements());
    }
}
