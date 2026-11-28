package com.etu.expensemanagement.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * What the API shows about a single expense: the employee, department, vendor, category and currency
 * (ids + display names), the amount as a decimal, the current status, and the approve/reject note
 * when the expense has already been decided (null while PENDING).
 */
public record ExpenseResponse(
        Integer id,
        Integer employeeId,
        String employeeName,
        Integer departmentId,
        String departmentName,
        Integer vendorId,
        String vendorName,
        Integer categoryId,
        String categoryName,
        Integer currencyId,
        String currencyName,
        LocalDate expenseDate,
        BigDecimal amount,
        String status,
        String decisionNote) {
}
