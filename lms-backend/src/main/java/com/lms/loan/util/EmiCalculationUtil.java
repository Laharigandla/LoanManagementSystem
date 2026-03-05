package com.lms.loan.util;

import com.lms.loan.dto.response.EmiMonthlyBreakupDto;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class EmiCalculationUtil {

    private static final MathContext MC = new MathContext(10, RoundingMode.HALF_UP);
    private static final int SCALE = 2;

    private EmiCalculationUtil() {
        // utility class
    }

    /**
     * Calculate EMI amount
     */
    public static BigDecimal calculateEmi(
            BigDecimal principal,
            BigDecimal annualInterestRate,
            int tenureMonths) {

        BigDecimal monthlyRate =
                annualInterestRate
                        .divide(BigDecimal.valueOf(12), MC)
                        .divide(BigDecimal.valueOf(100), MC);

        BigDecimal onePlusRPowerN =
                monthlyRate.add(BigDecimal.ONE).pow(tenureMonths, MC);

        BigDecimal numerator =
                principal.multiply(monthlyRate, MC)
                        .multiply(onePlusRPowerN, MC);

        BigDecimal denominator =
                onePlusRPowerN.subtract(BigDecimal.ONE, MC);

        return numerator
                .divide(denominator, SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Generate month-wise EMI breakup
     */
    public static List<EmiMonthlyBreakupDto> generateMonthlySchedule(
            BigDecimal principal,
            BigDecimal annualInterestRate,
            int tenureMonths,
            BigDecimal emiAmount) {

        List<EmiMonthlyBreakupDto> schedule = new ArrayList<>();

        BigDecimal monthlyRate =
                annualInterestRate
                        .divide(BigDecimal.valueOf(12), MC)
                        .divide(BigDecimal.valueOf(100), MC);

        BigDecimal remainingPrincipal = principal;

        for (int month = 1; month <= tenureMonths; month++) {

            BigDecimal interestComponent =
                    remainingPrincipal
                            .multiply(monthlyRate, MC)
                            .setScale(SCALE, RoundingMode.HALF_UP);

            BigDecimal principalComponent =
                    emiAmount.subtract(interestComponent)
                            .setScale(SCALE, RoundingMode.HALF_UP);

            BigDecimal openingBalance = remainingPrincipal;

            remainingPrincipal =
                    remainingPrincipal.subtract(principalComponent)
                            .max(BigDecimal.ZERO)
                            .setScale(SCALE, RoundingMode.HALF_UP);

            schedule.add(
                    EmiMonthlyBreakupDto.builder()
                            .month(month)
                            .openingBalance(openingBalance)
                            .principalComponent(principalComponent)
                            .interestComponent(interestComponent)
                            .emiAmount(emiAmount)
                            .closingBalance(remainingPrincipal)
                            .build()
            );
        }

        return schedule;
    }

    /**
     * Total amount payable
     */
    public static BigDecimal calculateTotalPayable(
            BigDecimal emiAmount,
            int tenureMonths) {

        return emiAmount
                .multiply(BigDecimal.valueOf(tenureMonths))
                .setScale(SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Total interest payable
     */
    public static BigDecimal calculateTotalInterest(
            BigDecimal totalPayable,
            BigDecimal principal) {

        return totalPayable
                .subtract(principal)
                .setScale(SCALE, RoundingMode.HALF_UP);
    }
}
