package com.lms.loan.config;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

import org.springframework.context.annotation.Configuration;

import com.lms.loan.enum_.LoanType;

@Configuration
public class LoanInterestConfig {

    private static final Map<LoanType, BigDecimal> INTEREST_RATE_MAP =
            new EnumMap<>(LoanType.class);

    static {
        // ðŸ”¥ Realistic banking interest rates (India-based examples)

        INTEREST_RATE_MAP.put(LoanType.HOME_LOAN, BigDecimal.valueOf(8.50));
        INTEREST_RATE_MAP.put(LoanType.PERSONAL_LOAN, BigDecimal.valueOf(13.75));
        INTEREST_RATE_MAP.put(LoanType.AUTO_LOAN, BigDecimal.valueOf(9.25));
        INTEREST_RATE_MAP.put(LoanType.EDUCATION_LOAN, BigDecimal.valueOf(7.90));
        INTEREST_RATE_MAP.put(LoanType.BUSINESS_LOAN, BigDecimal.valueOf(14.50));
        INTEREST_RATE_MAP.put(LoanType.GOLD_LOAN, BigDecimal.valueOf(11.25));
    }

    /**
     * Get annual interest rate (%) for given loan type
     */
    public BigDecimal getInterestRate(LoanType loanType) {

        BigDecimal rate = INTEREST_RATE_MAP.get(loanType);

        if (rate == null) {
            throw new IllegalArgumentException(
                    "Interest rate not configured for loan type: " + loanType
            );
        }

        return rate;
    }
}
