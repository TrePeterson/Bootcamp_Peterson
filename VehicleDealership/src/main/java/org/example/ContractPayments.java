package org.example;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** Shared fixed-rate payment calculation used by the two workshop contract types. */
final class ContractPayments {
    private static final MathContext PRECISION = MathContext.DECIMAL128;

    private ContractPayments() {
    }

    static BigDecimal monthlyPayment(BigDecimal principal, BigDecimal annualRate, int months) {
        if (principal.signum() == 0) {
            return new BigDecimal("0.00");
        }
        BigDecimal monthlyRate = annualRate.divide(BigDecimal.valueOf(12), PRECISION);
        BigDecimal growth = BigDecimal.ONE.add(monthlyRate, PRECISION).pow(months, PRECISION);
        // Payment = principal * r * (1 + r)^n / ((1 + r)^n - 1), with r = annual rate / 12.
        return principal.multiply(monthlyRate, PRECISION).multiply(growth, PRECISION)
                .divide(growth.subtract(BigDecimal.ONE), PRECISION)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
