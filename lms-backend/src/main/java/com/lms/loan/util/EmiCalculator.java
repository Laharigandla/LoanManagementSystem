package com.lms.loan.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

import lombok.extern.slf4j.Slf4j;

/**
 * Utility class for loan EMI calculations
 */
@Slf4j
public final class EmiCalculator {

    private EmiCalculator() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    /**
     * Calculate EMI using reducing balance method
     * Formula: EMI = [P × R × (1+R)^N] / [(1+R)^N - 1]
     * where:
     * P = Principal loan amount
     * R = Monthly interest rate (annual rate / 12 / 100)
     * N = Number of monthly installments
     *
     * @param principal     Loan amount
     * @param annualRate    Annual interest rate (e.g., 12.5 for 12.5%)
     * @param tenureMonths  Loan tenure in months
     * @return EMI amount rounded to 2 decimal places
     */
    public static BigDecimal calculateEmi(BigDecimal principal, BigDecimal annualRate, int tenureMonths) {
        log.debug("Calculating EMI: principal={}, annualRate={}, tenure={}", principal, annualRate, tenureMonths);

        double p = principal.doubleValue();
        double r = annualRate.doubleValue() / 12 / 100;
        int n = tenureMonths;

        double emi = (p * r * Math.pow(1 + r, n)) / (Math.pow(1 + r, n) - 1);

        BigDecimal result = BigDecimal.valueOf(emi).setScale(2, RoundingMode.HALF_UP);
        log.debug("Calculated EMI: {}", result);

        return result;
    }

    /**
     * Calculate interest component for a given EMI
     *
     * @param outstandingPrincipal Remaining principal
     * @param annualRate           Annual interest rate
     * @return Interest amount for this month
     */
    public static BigDecimal calculateInterest(BigDecimal outstandingPrincipal, BigDecimal annualRate) {
        double principal = outstandingPrincipal.doubleValue();
        double monthlyRate = annualRate.doubleValue() / 12 / 100;

        double interest = principal * monthlyRate;

        return BigDecimal.valueOf(interest).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate principal component for a given EMI
     *
     * @param emi      Total EMI amount
     * @param interest Interest component
     * @return Principal amount
     */
    public static BigDecimal calculatePrincipal(BigDecimal emi, BigDecimal interest) {
        return emi.subtract(interest).setScale(2, RoundingMode.HALF_UP);
    }
}