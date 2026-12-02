package com.etu.expensemanagement.dto.response;

/** Send the token back as "Authorization: Bearer <token>". Call GET /api/employees/me for the user's details. */
public record LoginResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        int employeeId) {
}