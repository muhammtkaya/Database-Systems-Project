package com.etu.expensemanagement.model;

import java.time.LocalDate;

/** One row of expense_management.employee. */
public record Employee(
        Integer employeeId,
        String firstName,
        String lastName,
        Integer departmentId,
        Integer superId,
        Integer roleId,
        LocalDate startDate,
        String mail,
        String passwordHash) {
}