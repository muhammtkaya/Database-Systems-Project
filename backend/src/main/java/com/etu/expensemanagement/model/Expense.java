package com.etu.expensemanagement.model;

import java.time.OffsetDateTime;

/** One row of expense_management.expense. price is stored in minor units (kurus). */
public record Expense(
        Integer expenseId,
        Integer employeeId,
        Integer departmentId,
        Integer vendorId,
        Integer categoryId,
        Integer currencyId,
        OffsetDateTime date,
        int price,
        String status) {

    /** Statuses allowed by the schema CHECK constraint. */
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";
    public static final String PAID = "PAID";
}
