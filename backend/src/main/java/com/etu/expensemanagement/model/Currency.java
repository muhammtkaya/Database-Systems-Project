package com.etu.expensemanagement.model;

/** One row of expense_management.currency. */
public record Currency(
        Integer currencyId,
        String name,
        String decimalName) {
}