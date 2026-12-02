package com.etu.expensemanagement.dto.response;

import java.math.BigDecimal;

public record DepartmentTotal(
        Integer departmentId,
        String departmentName,
        Integer currencyId,
        String currencyName,
        BigDecimal total,
        long expenseCount) {
}