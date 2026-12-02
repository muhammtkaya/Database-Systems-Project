package com.etu.expensemanagement.dto.response;

import java.math.BigDecimal;

public record EmployeeTotal(
        Integer employeeId,
        String employeeName,
        Integer currencyId,
        String currencyName,
        BigDecimal total,
        long expenseCount) {
}