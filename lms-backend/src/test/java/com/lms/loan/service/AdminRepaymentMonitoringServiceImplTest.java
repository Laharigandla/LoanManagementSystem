package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.lms.loan.entity.Customer;
import com.lms.loan.entity.Loan;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.entity.Transaction;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.PaymentMode;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.enum_.TransactionStatus;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;
import com.lms.loan.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class AdminRepaymentMonitoringServiceImplTest {

    @Mock
    private LoanRepository loanRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private RepaymentScheduleRepository scheduleRepository;
    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private AdminRepaymentMonitoringServiceImpl service;

    @Test
    void getLoanRepaymentOverview_filtersBySearchAndStatus() {
        Loan loan = Loan.builder()
                .loanId("L1")
                .customerId("C1")
                .customerName("")
                .status(LoanStatus.ACTIVE)
                .approvedAmount(new BigDecimal("100000"))
                .outstandingPrincipal(new BigDecimal("50000"))
                .updatedAt(LocalDateTime.now())
                .build();
        when(loanRepository.findAll()).thenReturn(List.of(loan));
        when(customerRepository.findById("C1")).thenReturn(Optional.of(Customer.builder().customerId("C1").name("John").build()));
        when(scheduleRepository.findByLoanIdOrderByEmiNumberAsc("L1")).thenReturn(List.of(
                RepaymentSchedule.builder().loanId("L1").emiNumber(1).status(RepaymentStatus.PENDING).dueDate(LocalDate.now().minusDays(1)).build()));
        when(transactionRepository.findByLoanIdOrderByTransactionDateDesc("L1")).thenReturn(List.of());

        var page = service.getLoanRepaymentOverview("L1", "ACTIVE", PageRequest.of(0, 10));

        assertEquals(1, page.getTotalElements());
        assertEquals("L1", page.getContent().get(0).getLoanId());
        assertEquals("John", page.getContent().get(0).getCustomerName());
    }

    @Test
    void getFailedTransactions_mapsPage() {
        Transaction tx = Transaction.builder()
                .transactionId("T1")
                .loanId("L1")
                .scheduleId("S1")
                .amount(new BigDecimal("1000"))
                .mode(PaymentMode.UPI)
                .status(TransactionStatus.FAILED)
                .build();
        Loan loan = Loan.builder().loanId("L1").customerId("C1").customerName("John").build();

        when(transactionRepository.findByStatusIn(any(), any())).thenReturn(new PageImpl<>(List.of(tx)));
        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));

        var page = service.getFailedTransactions(PageRequest.of(0, 10));

        assertEquals(1, page.getTotalElements());
        assertEquals("T1", page.getContent().get(0).getTransactionId());
        assertEquals("C1", page.getContent().get(0).getCustomerId());
    }
}
