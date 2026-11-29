package com.etu.expensemanagement.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/categories (finance_admin only). */
public record CreateCategoryRequest(

        @NotBlank(message = "name is required") @Size(max = 100, message = "name must be at most 100 characters") String name) {
}