package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.lms.loan.entity.Loan;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.enum_.LoanStatus;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;

@ExtendWith(MockitoExtension.class)
class RepaymentScheduleServiceImplTest {

    @Mock
    private RepaymentScheduleRepository scheduleRepository;
    @Mock
    private LoanRepository loanRepository;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private RepaymentScheduleServiceImpl service;

    @Test
    void generateSchedule_savesAllRows() {
        Loan loan = Loan.builder().loanId("L1").customerId("C1").status(LoanStatus.ACTIVE).build();
        when(scheduleRepository.saveAll(any(List.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));

        service.generateSchedule("L1", new BigDecimal("120000"), new BigDecimal("12"), 12, LocalDate.now(), "system");

        verify(scheduleRepository).saveAll(any(List.class));
        verify(auditService).logScheduleGeneration(eq("L1"), eq("C1"), eq(12), eq("system"));
    }

    @Test
    void getScheduleByLoanId_nonOwner_throwsAccessDenied() {
        Loan loan = Loan.builder().loanId("L1").customerId("C1").status(LoanStatus.ACTIVE).build();
        when(loanRepository.findById("L1")).thenReturn(Optional.of(loan));

        assertThrows(AccessDeniedException.class, () -> service.getScheduleByLoanId("L1", "C2", false));
    }

    @Test
    void getOverdueSchedules_returnsMappedList() {
        RepaymentSchedule schedule = RepaymentSchedule.builder()
                .scheduleId("S1")
                .loanId("L1")
                .emiNumber(1)
                .dueDate(LocalDate.now().minusDays(1))
                .emiAmount(new BigDecimal("10000"))
                .principalAmount(new BigDecimal("9000"))
                .interestAmount(new BigDecimal("1000"))
                .outstandingPrincipal(new BigDecimal("110000"))
                .status(RepaymentStatus.PENDING)
                .penaltyAmount(BigDecimal.ZERO)
                .totalDue(new BigDecimal("10000"))
                .build();
        when(scheduleRepository.findByStatusAndDueDateBefore(eq(RepaymentStatus.PENDING), any(LocalDate.class)))
                .thenReturn(List.of(schedule));

        var responses = service.getOverdueSchedules();

        assertEquals(1, responses.size());
        assertEquals("S1", responses.get(0).getScheduleId());
    }
}
