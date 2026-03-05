package com.lms.loan.dto.response;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Monthly EMI breakup for amortization schedule
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmiMonthlyBreakupDto {

    /** Month number (1-based) */
    private Integer month;

    /** Outstanding principal at start of the month */
    private BigDecimal openingBalance;

    /** Principal component of EMI */
    private BigDecimal principalComponent;

    /** Interest component of EMI */
    private BigDecimal interestComponent;

    /** Total EMI paid for the month */
    private BigDecimal emiAmount;

    /** Outstanding principal after EMI payment */
    private BigDecimal closingBalance;
}
