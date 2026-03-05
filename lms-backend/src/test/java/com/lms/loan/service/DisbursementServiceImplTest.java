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
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lms.loan.dto.request.DisbursementCreateRequest;
import com.lms.loan.dto.response.DisbursementResponse;
import com.lms.loan.entity.Disbursement;
import com.lms.loan.entity.Loan;
import com.lms.loan.enum_.DisbursementMode;
import com.lms.loan.enum_.DisbursementStatus;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.exception.InvalidDisbursementStateException;
import com.lms.loan.repository.DisbursementRepository;
import com.lms.loan.repository.LoanRepository;

@ExtendWith(MockitoExtension.class)
class DisbursementServiceImplTest {

    @Mock
    private DisbursementRepository disbursementRepository;
    @Mock
    private LoanRepository loanRepository;
    @Mock
    private RepaymentScheduleService repaymentScheduleService;
    @Mock
    private AuditService auditService;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private DisbursementServiceImpl service;

    @Test
    void createDisbursement_success() {
        DisbursementCreateRequest request = DisbursementCreateRequest.builder()
                .loanId("L1")
                .amount(new BigDecimal("100000"))
                .mode(DisbursementMode.NEFT)
                .remarks("ok")
                .build();

        Loan loan = Loan.builder()
                .loanId("L1")
                .customerId("C1")
                .customerName("John")
                .applicationId("APP1")
                .approvedAmount(new BigDecimal("100000"))
                .status(LoanStatus.SANCTIONED)
                .accountHolderName("John")
                .accountNumber("123456789012")
                .ifscCode("HDFC0001234")
                .bankName("HDFC")
                .branchName("Pune")
                .build();

        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));
        when(disbursementRepository.existsByLoanId("L1")).thenReturn(false);
        when(disbursementRepository.save(any(Disbursement.class))).thenAnswer(inv -> {
            Disbursement d = inv.getArgument(0);
            d.setDisbursementId("D1");
            return d;
        });

        DisbursementResponse response = service.createDisbursement(request, "admin");

        assertNotNull(response);
        assertEquals("D1", response.getDisbursementId());
        assertEquals(DisbursementStatus.PENDING, response.getStatus());
    }

    @Test
    void getDisbursementsByStatus_invalidStatus_throwsException() {
        assertThrows(InvalidDisbursementStateException.class, () -> service.getDisbursementsByStatus("wrong"));
    }

    @Test
    void processDisbursement_success() {
        Disbursement d = Disbursement.builder()
                .disbursementId("D1")
                .loanId("L1")
                .customerId("C1")
                .amount(new BigDecimal("100000"))
                .status(DisbursementStatus.APPROVED)
                .build();
        Loan loan = Loan.builder()
                .loanId("L1")
                .customerId("C1")
                .applicationId("APP1")
                .approvedAmount(new BigDecimal("100000"))
                .interestRate(new BigDecimal("10"))
                .tenureMonths(12)
                .status(LoanStatus.SANCTIONED)
                .build();

        when(disbursementRepository.findById("D1")).thenReturn(Optional.of(d));
        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));
        when(disbursementRepository.save(any(Disbursement.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        DisbursementResponse response = service.processDisbursement("D1", "system");

        assertEquals(DisbursementStatus.DISBURSED, response.getStatus());
        assertEquals(LocalDate.now(), response.getDisbursedDate());
        verify(repaymentScheduleService).generateSchedule(eq("L1"), eq(new BigDecimal("100000")), eq(new BigDecimal("10")), eq(12), any(LocalDate.class), eq("system"));
        verify(notificationService).createNotification(eq(NotificationType.LOAN_DISBURSED), eq("C1"), any(Map.class));
    }
}
