package com.etu.expensemanagement.model;

import java.time.OffsetDateTime;
import java.util.List;

/** Everything a report query needs. Built by ReportService after validating the request. */
public record ReportFilter(
        ReportScope scope,
        Integer employeeId,          // used when scope = ME
        Integer rootDepartmentId,    // used when scope = DEPARTMENT (that department + all sub-departments)
        List<String> statuses,
        OffsetDateTime fromInclusive,
        OffsetDateTime toExclusive,
        Integer currencyId,          // optional (null = all currencies)
        Integer vendorId,            // optional (null = all vendors)
        String truncUnit) {          // day | week | month | quarter | year
}