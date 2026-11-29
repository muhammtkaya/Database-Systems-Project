package com.etu.expensemanagement.dto.response;

public record DepartmentResponse(
        Integer id,
        String name,
        Integer managerId,
        Integer superDepartmentId) {
}