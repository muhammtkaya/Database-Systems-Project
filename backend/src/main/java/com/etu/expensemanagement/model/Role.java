package com.etu.expensemanagement.model;

/** One row of expense_management.role. */
public record Role(
        Integer roleId,
        String name,
        String description) {

    public static final int EMPLOYEE = 1;
    public static final int MANAGER = 2;
    public static final int ADMIN = 3;
    public static final int FINANCE_ADMIN = 4;
}