package com.etu.expensemanagement.model;

/** One row of expense_management.department. */
public record Department(
        Integer departmentId,
        String name,
        Integer managerId,
        Integer superDepartmentId) {
}