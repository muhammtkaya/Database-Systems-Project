package com.etu.expensemanagement.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Body of POST /api/employees. startDate defaults to today if omitted. */
public record CreateEmployeeRequest(

        @NotBlank(message = "firstName is required") @Size(max = 100, message = "firstName must be at most 100 characters") String firstName,

        @NotBlank(message = "lastName is required") @Size(max = 100, message = "lastName must be at most 100 characters") String lastName,

        @NotNull(message = "departmentId is required") Integer departmentId,

        Integer supervisorId,

        @NotNull(message = "roleId is required") Integer roleId,

        LocalDate startDate,

        @NotBlank(message = "mail is required") @Email(message = "mail must be a valid email address") @Size(max = 255, message = "mail must be at most 255 characters") String mail,

        @NotBlank(message = "password is required") @Size(min = 6, max = 100, message = "password must be between 6 and 100 characters") String password) {
}