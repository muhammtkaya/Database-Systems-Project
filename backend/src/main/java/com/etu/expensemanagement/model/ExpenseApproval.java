package com.etu.expensemanagement.model;

import java.time.OffsetDateTime;

/** One row of expense_management.expense_approval (extra info for an approved/rejected expense). */
public record ExpenseApproval(
        Integer expenseId,
        Integer reviewedBy,
        OffsetDateTime reviewedAt,
        Integer batchId,
        String note) {
}
