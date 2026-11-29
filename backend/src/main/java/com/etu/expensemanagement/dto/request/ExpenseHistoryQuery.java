package com.etu.expensemanagement.dto.request;

import java.time.LocalDate;

/**
 * Filters for the decided-expense history ({@code GET /api/expenses/history}).
 * All fields are optional. {@code status} defaults to APPROVED+PAID when null.
 * {@code from}/{@code to} are an inclusive day range. {@code cursor} continues a
 * previous page (keyset); {@code size} is the page size.
 */
public record ExpenseHistoryQuery(
        String status,
        LocalDate from,
        LocalDate to,
        Integer departmentId,
        Integer employeeId,
        String cursor,
        int size) {
}
