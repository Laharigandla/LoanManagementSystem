package com.lms.loan.service;

import java.math.BigDecimal;
import java.util.List;

import com.lms.loan.dto.request.LoanStatusUpdateRequest;
import com.lms.loan.dto.response.EmiCalculateResponse;
import com.lms.loan.dto.response.EmiMonthlyBreakupDto;
import org.springframework.stereotype.Service;

import com.lms.loan.config.LoanInterestConfig;
import com.lms.loan.exception.EmiCalculationException;
import com.lms.loan.exception.InvalidLoanTypeException;
import com.lms.loan.util.EmiCalculationUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmiCalculatorServiceImpl implements EmiCalculatorService {

    private final LoanInterestConfig loanInterestConfig;

    @Override
    public EmiCalculateResponse calculateEmi(
            LoanStatusUpdateRequest.EmiCalculateRequest request) {

        if (request.getLoanAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new EmiCalculationException("Loan amount must be greater than zero");
        }

        if (request.getTenureMonths() <= 0) {
            throw new EmiCalculationException("Tenure must be greater than zero");
        }

        // 1️⃣ Get interest rate
        BigDecimal annualInterestRate;
        try {
            annualInterestRate =
                    loanInterestConfig.getInterestRate(request.getLoanType());
        } catch (IllegalArgumentException ex) {
            throw new InvalidLoanTypeException(request.getLoanType());
        }

        // 2️⃣ Calculate EMI
        BigDecimal emiAmount =
                EmiCalculationUtil.calculateEmi(
                        request.getLoanAmount(),
                        annualInterestRate,
                        request.getTenureMonths()
                );

        // 3️⃣ Total payable & interest
        BigDecimal totalPayable =
                EmiCalculationUtil.calculateTotalPayable(
                        emiAmount,
                        request.getTenureMonths()
                );

        BigDecimal totalInterest =
                EmiCalculationUtil.calculateTotalInterest(
                        totalPayable,
                        request.getLoanAmount()
                );

        // 4️⃣ Monthly breakup
        List<EmiMonthlyBreakupDto> monthlySchedule =
                EmiCalculationUtil.generateMonthlySchedule(
                        request.getLoanAmount(),
                        annualInterestRate,
                        request.getTenureMonths(),
                        emiAmount
                );

        // 5️⃣ Build response
        return EmiCalculateResponse.builder()
                .loanAmount(request.getLoanAmount())
                .interestRate(annualInterestRate)
                .tenureMonths(request.getTenureMonths())
                .monthlyEmi(emiAmount)
                .totalInterestPayable(totalInterest)
                .totalAmountPayable(totalPayable)
                .monthlyBreakup(monthlySchedule)
                .build();
    }
}
