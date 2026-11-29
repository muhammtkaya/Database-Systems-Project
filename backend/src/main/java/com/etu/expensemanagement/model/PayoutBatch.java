package com.etu.expensemanagement.model;

import java.time.OffsetDateTime;

/** One row of expense_management.payout_batch (groups approved expenses for a single payout). */
public record PayoutBatch(
        Integer batchId,
        String description,
        OffsetDateTime paymentDate,
        String status) {

    /** Statuses allowed by the schema CHECK constraint. */
    public static final String DRAFT = "DRAFT";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";
}
