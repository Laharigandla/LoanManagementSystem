package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lms.loan.config.LoanInterestConfig;
import com.lms.loan.dto.request.LoanStatusUpdateRequest;
import com.lms.loan.dto.response.EmiCalculateResponse;
import com.lms.loan.enum_.LoanType;
import com.lms.loan.exception.EmiCalculationException;
import com.lms.loan.exception.InvalidLoanTypeException;

@ExtendWith(MockitoExtension.class)
class EmiCalculatorServiceImplTest {

    @Mock
    private LoanInterestConfig loanInterestConfig;

    @InjectMocks
    private EmiCalculatorServiceImpl service;

    @Test
    void calculateEmi_success_returnsResponse() {
        LoanStatusUpdateRequest.EmiCalculateRequest request = new LoanStatusUpdateRequest.EmiCalculateRequest();
        request.setLoanType(LoanType.HOME_LOAN);
        request.setLoanAmount(new BigDecimal("500000"));
        request.setTenureMonths(24);

        when(loanInterestConfig.getInterestRate(LoanType.HOME_LOAN)).thenReturn(new BigDecimal("9.5"));

        EmiCalculateResponse response = service.calculateEmi(request);

        assertNotNull(response);
        assertEquals(new BigDecimal("500000"), response.getLoanAmount());
        assertEquals(24, response.getTenureMonths());
        assertNotNull(response.getMonthlyEmi());
    }

    @Test
    void calculateEmi_invalidAmount_throwsException() {
        LoanStatusUpdateRequest.EmiCalculateRequest request = new LoanStatusUpdateRequest.EmiCalculateRequest();
        request.setLoanType(LoanType.HOME_LOAN);
        request.setLoanAmount(BigDecimal.ZERO);
        request.setTenureMonths(24);

        assertThrows(EmiCalculationException.class, () -> service.calculateEmi(request));
    }

    @Test
    void calculateEmi_invalidLoanType_throwsException() {
        LoanStatusUpdateRequest.EmiCalculateRequest request = new LoanStatusUpdateRequest.EmiCalculateRequest();
        request.setLoanType(LoanType.GOLD_LOAN);
        request.setLoanAmount(new BigDecimal("100000"));
        request.setTenureMonths(12);

        when(loanInterestConfig.getInterestRate(LoanType.GOLD_LOAN)).thenThrow(new IllegalArgumentException("invalid"));

        assertThrows(InvalidLoanTypeException.class, () -> service.calculateEmi(request));
    }
}
