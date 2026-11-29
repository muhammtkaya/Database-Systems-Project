package com.etu.expensemanagement.model;

/** One row of expense_management.category. */
public record Category(
        Integer categoryId,
        String name) {
}