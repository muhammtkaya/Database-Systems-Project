package com.etu.expensemanagement.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of POST /api/payout-batches: a description plus the approved expenses to group. */
public record CreatePayoutBatchRequest(

        @NotBlank(message = "description is required")
        @Size(max = 500, message = "description must be at most 500 characters")
        String description,

        @NotEmpty(message = "expenseIds must contain at least one expense")
        List<Integer> expenseIds) {
}
