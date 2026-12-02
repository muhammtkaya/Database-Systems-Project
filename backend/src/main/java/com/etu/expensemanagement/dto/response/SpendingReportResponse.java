package com.etu.expensemanagement.dto.response;

import java.time.LocalDate;
import java.util.List;

/**
 * One spending report. Amounts are never added across currencies: every list has one row per
 * currency. byDepartment and byEmployee are empty for the personal (ME) report.
 */
public record SpendingReportResponse(
        String scope,                 // ME | DEPARTMENT | COMPANY
        Integer departmentId,         // the root department for DEPARTMENT reports, otherwise null
        LocalDate from,
        LocalDate to,
        String granularity,
        List<String> statuses,
        List<CurrencyTotal> totalsByCurrency,
        List<TimeSeriesPoint> timeSeries,
        List<CategoryTotal> byCategory,
        List<DepartmentTotal> byDepartment,
        List<EmployeeTotal> byEmployee) {
}