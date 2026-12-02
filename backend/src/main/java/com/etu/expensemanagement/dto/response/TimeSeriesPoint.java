package com.etu.expensemanagement.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Spending in one time bucket (periodStart = first day of the day/week/month/quarter/year). */
public record TimeSeriesPoint(
        LocalDate periodStart,
        Integer currencyId,
        String currencyName,
        BigDecimal total,
        long expenseCount) {
}