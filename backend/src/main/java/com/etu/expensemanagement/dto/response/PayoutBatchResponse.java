package com.etu.expensemanagement.dto.response;

import java.time.LocalDate;

/**
 * What the API shows about a payout batch: its description, status, payment date (null until
 * completed) and how many expenses it groups. Amounts are intentionally not summed into one number
 * because a batch may mix currencies; per-expense amounts are shown in the expense list instead.
 */
public record PayoutBatchResponse(
        Integer id,
        String description,
        String status,
        LocalDate paymentDate,
        int itemCount) {
}
