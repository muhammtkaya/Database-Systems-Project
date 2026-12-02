package com.etu.expensemanagement.dto.response;

import java.math.BigDecimal;

public record CurrencyTotal(Integer currencyId, String currencyName, BigDecimal total, long expenseCount) {
}