package com.etu.expensemanagement.util;

import com.etu.expensemanagement.exception.BadRequestException;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/**
 * The database stores an amount as a single INT in minor units (e.g. 10000 kurus = 100.00 TL).
 * The rest of the application uses BigDecimal.
 */
public final class AmountConverter {

    private AmountConverter() {
    }

    /** Database minor units (e.g. 12505) -> BigDecimal with exactly 2 decimals (125.05). */
    public static BigDecimal toAmount(int minorUnits) {
        if (minorUnits < 0) {
            throw new IllegalArgumentException("Invalid stored amount: " + minorUnits);
        }
        return BigDecimal.valueOf(minorUnits, 2);
    }

    /** Client amount -> database minor units. Rejects zero, negatives, more than 2 decimals, and INT overflow. */
    public static int toMinorUnits(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new BadRequestException("amount must be greater than zero");
        }
        BigDecimal scaled;
        try {
            scaled = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new BadRequestException("amount allows at most 2 decimal places");
        }
        BigInteger unscaled = scaled.unscaledValue();
        if (unscaled.compareTo(BigInteger.valueOf(Integer.MAX_VALUE)) > 0) {
            throw new BadRequestException("amount is too large");
        }
        return unscaled.intValueExact();
    }
}