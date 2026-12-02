package com.etu.expensemanagement.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/auth/login. */
public record LoginRequest(

        @NotBlank(message = "mail is required")
        @Email(message = "mail must be a valid email address")
        @Size(max = 255, message = "mail must be at most 255 characters")
        String mail,

        @NotBlank(message = "password is required")
        @Size(max = 100, message = "password must be at most 100 characters")
        String password) {
}