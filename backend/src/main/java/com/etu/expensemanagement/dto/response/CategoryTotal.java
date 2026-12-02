package com.etu.expensemanagement.dto.response;

import java.math.BigDecimal;

public record CategoryTotal(
        Integer categoryId,
        String categoryName,
        Integer currencyId,
        String currencyName,
        BigDecimal total,
        long expenseCount) {
}