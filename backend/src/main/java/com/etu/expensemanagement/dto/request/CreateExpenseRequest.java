package com.etu.expensemanagement.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Body of POST /api/expenses, matched to the CURRENT database schema
 * ({@code expense}: vendor_id, category_id, currency_id are NOT NULL; amount is stored as a single
 * INT in minor units / kurus). categoryId and currencyId are plain ids chosen from the reference lists
 * (see GET /api/categories, /api/currencies in a later phase). No employeeId and no departmentId:
 * both come from the server, derived from the X-Dev-Employee-Id identity.
 */
public record CreateExpenseRequest(

        @NotNull(message = "vendorId is required")
        Integer vendorId,

        @NotNull(message = "categoryId is required")
        Integer categoryId,

        @NotNull(message = "currencyId is required")
        Integer currencyId,

        @NotNull(message = "amount is required")
        @Positive(message = "amount must be greater than zero")
        @Digits(integer = 9, fraction = 2, message = "amount allows at most 9 integer digits and 2 decimals")
        BigDecimal amount,

        @NotNull(message = "expenseDate is required")
        @PastOrPresent(message = "expenseDate cannot be in the future")
        LocalDate expenseDate) {
}
