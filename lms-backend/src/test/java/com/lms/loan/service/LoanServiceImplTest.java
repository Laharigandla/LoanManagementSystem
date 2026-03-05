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
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lms.loan.dto.request.LoanCreateRequest;
import com.lms.loan.dto.request.LoanStatusUpdateRequest;
import com.lms.loan.dto.response.LoanResponse;
import com.lms.loan.entity.Loan;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.exception.CustomerNotFoundException;
import com.lms.loan.exception.InvalidLoanStateException;
import com.lms.loan.repository.CustomerRepository;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;

@ExtendWith(MockitoExtension.class)
class LoanServiceImplTest {

    @Mock
    private LoanRepository loanRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private RepaymentScheduleRepository scheduleRepository;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private LoanServiceImpl service;

    @Test
    void createLoan_success() {
        LoanCreateRequest request = LoanCreateRequest.builder()
                .applicationId("APP1")
                .customerId("C1")
                .customerName("John")
                .approvedAmount(new BigDecimal("100000"))
                .interestRate(new BigDecimal("10"))
                .tenureMonths(12)
                .startDate(LocalDate.now())
                .accountHolderName("John")
                .accountNumber("123456789012")
                .ifscCode("HDFC0001234")
                .bankName("HDFC")
                .branchName("Pune")
                .build();

        when(customerRepository.existsById("C1")).thenReturn(true);
        when(loanRepository.findByApplicationId("APP1")).thenReturn(Optional.empty());
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> {
            Loan loan = inv.getArgument(0);
            loan.setLoanId("L1");
            return loan;
        });

        LoanResponse response = service.createLoan(request, "system");

        assertNotNull(response);
        assertEquals("L1", response.getLoanId());
        assertEquals(LoanStatus.SANCTIONED, response.getStatus());
        verify(auditService).logCreation(eq("LOAN"), eq("L1"), any(Loan.class), eq("system"), eq("SYSTEM"));
    }

    @Test
    void createLoan_customerMissing_throwsException() {
        LoanCreateRequest request = LoanCreateRequest.builder()
                .applicationId("APP1")
                .customerId("C1")
                .approvedAmount(new BigDecimal("100000"))
                .interestRate(new BigDecimal("10"))
                .tenureMonths(12)
                .startDate(LocalDate.now())
                .build();
        when(customerRepository.existsById("C1")).thenReturn(false);

        assertThrows(CustomerNotFoundException.class, () -> service.createLoan(request, "system"));
    }

    @Test
    void updateLoanStatus_closedLoan_throwsException() {
        Loan loan = Loan.builder()
                .loanId("L1")
                .customerId("C1")
                .applicationId("APP1")
                .status(LoanStatus.CLOSED)
                .build();
        LoanStatusUpdateRequest request = new LoanStatusUpdateRequest();
        request.setStatus(LoanStatus.ACTIVE);

        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));

        assertThrows(InvalidLoanStateException.class, () -> service.updateLoanStatus("L1", request, "admin"));
    }
}
