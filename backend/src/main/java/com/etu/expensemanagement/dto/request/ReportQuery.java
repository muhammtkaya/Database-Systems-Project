package com.etu.expensemanagement.dto.request;

import java.time.LocalDate;

/**
 * Query parameters of the report endpoints. All optional.
 * from/to: inclusive days (default: the last 12 months). granularity: day|week|month|quarter|year
 * (default month). status: default APPROVED+PAID. departmentId: only used by /api/reports/department.
 */
public record ReportQuery(
        LocalDate from,
        LocalDate to,
        String granularity,
        String status,
        Integer currencyId,
        Integer departmentId,
        Integer vendorId) {
}