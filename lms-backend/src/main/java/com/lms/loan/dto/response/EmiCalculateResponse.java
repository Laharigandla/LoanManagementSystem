package com.lms.loan.dto.response;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmiCalculateResponse {

    private BigDecimal loanAmount;
    private BigDecimal interestRate;
    private Integer tenureMonths;

    private BigDecimal monthlyEmi;
    private BigDecimal totalInterestPayable;
    private BigDecimal totalAmountPayable;

    private List<EmiMonthlyBreakupDto> monthlyBreakup;   // ✅ FIXED TYPE
}
