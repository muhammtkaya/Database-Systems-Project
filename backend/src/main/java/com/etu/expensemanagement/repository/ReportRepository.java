package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.dto.response.CategoryTotal;
import com.etu.expensemanagement.dto.response.CurrencyTotal;
import com.etu.expensemanagement.dto.response.DepartmentTotal;
import com.etu.expensemanagement.dto.response.EmployeeTotal;
import com.etu.expensemanagement.dto.response.TimeSeriesPoint;
import com.etu.expensemanagement.model.ReportFilter;
import com.etu.expensemanagement.model.ReportScope;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Spending reports. Every query shares the same scope + filters (scoped()) and differs only in
 * what it groups by. price is stored in minor units (kurus), so SUM(price) is converted to a
 * decimal with 2 places in the mappers.
 */
@Repository
public class ReportRepository {

    /** DATE_TRUNC units we accept. The unit is part of the SQL text (not a bind value), so it must be on this list. */
    private static final List<String> TRUNC_UNITS = List.of("day", "week", "month", "quarter", "year");

    /** Safety cap: a company-wide employee breakdown must never return the whole table. */
    private static final int EMPLOYEE_ROW_LIMIT = 500;

    /**
     * Walks down the department tree: the root department, then repeatedly every department whose
     * super_department_id points at one already found. UNION (not UNION ALL) removes duplicates and
     * also stops an accidental cycle in the data.
     */
    private static final String DEPT_TREE_CTE = """
            WITH RECURSIVE dept_tree AS (
                SELECT department_id
                FROM expense_management.department
                WHERE department_id = :rootDepartmentId
                UNION
                SELECT d.department_id
                FROM expense_management.department d
                JOIN dept_tree t ON d.super_department_id = t.department_id
            )
            """;

    private final JdbcClient jdbc;

    public ReportRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** The optional WITH RECURSIVE prefix, the WHERE conditions (on alias e = expense) and their parameters. */
    private record Scoped(String cte, String where, Map<String, Object> params) {
    }

    private static Scoped scoped(ReportFilter f) {
        String cte = "";
        StringBuilder where = new StringBuilder();
        Map<String, Object> params = new HashMap<>();

        if (f.scope() == ReportScope.ME) {
            where.append("e.employee_id = :employeeId");
            params.put("employeeId", f.employeeId());
        } else if (f.scope() == ReportScope.DEPARTMENT) {
            cte = DEPT_TREE_CTE;
            where.append("e.department_id IN (SELECT department_id FROM dept_tree)");
            params.put("rootDepartmentId", f.rootDepartmentId());
        } else {
            where.append("TRUE"); // COMPANY: no restriction
        }

        where.append(" AND e.status IN (:statuses)");
        params.put("statuses", f.statuses());
        where.append(" AND e.date >= :fromDate AND e.date < :toDate");
        params.put("fromDate", f.fromInclusive());
        params.put("toDate", f.toExclusive());
        if (f.currencyId() != null) {
            where.append(" AND e.currency_id = :currencyId");
            params.put("currencyId", f.currencyId());
        }
        return new Scoped(cte, where.toString(), params);
    }

    private static BigDecimal money(ResultSet rs, String column) throws SQLException {
        return BigDecimal.valueOf(rs.getLong(column), 2); // minor units -> 2 decimals
    }

    /** Grand totals, one row per currency. */
    public List<CurrencyTotal> totalsByCurrency(ReportFilter f) {
        Scoped s = scoped(f);
        String sql = s.cte() + """
                SELECT cur.currency_id, cur.name AS currency_name,
                       SUM(e.price) AS total, COUNT(*) AS expense_count
                FROM expense_management.expense e
                JOIN expense_management.currency cur ON cur.currency_id = e.currency_id
                WHERE %s
                GROUP BY cur.currency_id, cur.name
                ORDER BY cur.currency_id
                """.formatted(s.where());
        return jdbc.sql(sql).params(s.params())
                .query((rs, n) -> new CurrencyTotal(
                        rs.getInt("currency_id"), rs.getString("currency_name"),
                        money(rs, "total"), rs.getLong("expense_count")))
                .list();
    }

    /**
     * Time series: DATE_TRUNC cuts each timestamp down to the start of its day/week/month/...,
     * GROUP BY then adds up each bucket. "GROUP BY 1, 2, 3" means "group by the first three selected columns".
     */
    public List<TimeSeriesPoint> timeSeries(ReportFilter f) {
        if (!TRUNC_UNITS.contains(f.truncUnit())) {
            throw new IllegalArgumentException("Unsupported time unit: " + f.truncUnit());
        }
        Scoped s = scoped(f);
        String sql = s.cte() + """
                SELECT DATE_TRUNC('%s', e.date)::date AS bucket,
                       cur.currency_id, cur.name AS currency_name,
                       SUM(e.price) AS total, COUNT(*) AS expense_count
                FROM expense_management.expense e
                JOIN expense_management.currency cur ON cur.currency_id = e.currency_id
                WHERE %s
                GROUP BY 1, 2, 3
                ORDER BY 1, 2
                """.formatted(f.truncUnit(), s.where());
        return jdbc.sql(sql).params(s.params())
                .query((rs, n) -> new TimeSeriesPoint(
                        rs.getObject("bucket", LocalDate.class),
                        rs.getInt("currency_id"), rs.getString("currency_name"),
                        money(rs, "total"), rs.getLong("expense_count")))
                .list();
    }

    /** Spending per category, biggest first within each currency. */
    public List<CategoryTotal> byCategory(ReportFilter f) {
        Scoped s = scoped(f);
        String sql = s.cte() + """
                SELECT c.category_id, c.name AS category_name,
                       cur.currency_id, cur.name AS currency_name,
                       SUM(e.price) AS total, COUNT(*) AS expense_count
                FROM expense_management.expense e
                JOIN expense_management.category c ON c.category_id = e.category_id
                JOIN expense_management.currency cur ON cur.currency_id = e.currency_id
                WHERE %s
                GROUP BY c.category_id, c.name, cur.currency_id, cur.name
                ORDER BY cur.currency_id, total DESC, c.category_id
                """.formatted(s.where());
        return jdbc.sql(sql).params(s.params())
                .query((rs, n) -> new CategoryTotal(
                        rs.getInt("category_id"), rs.getString("category_name"),
                        rs.getInt("currency_id"), rs.getString("currency_name"),
                        money(rs, "total"), rs.getLong("expense_count")))
                .list();
    }

    /** Spending per department (the department the expense was filed under). */
    public List<DepartmentTotal> byDepartment(ReportFilter f) {
        Scoped s = scoped(f);
        String sql = s.cte() + """
                SELECT d.department_id, d.name AS department_name,
                       cur.currency_id, cur.name AS currency_name,
                       SUM(e.price) AS total, COUNT(*) AS expense_count
                FROM expense_management.expense e
                JOIN expense_management.department d ON d.department_id = e.department_id
                JOIN expense_management.currency cur ON cur.currency_id = e.currency_id
                WHERE %s
                GROUP BY d.department_id, d.name, cur.currency_id, cur.name
                ORDER BY cur.currency_id, total DESC, d.department_id
                """.formatted(s.where());
        return jdbc.sql(sql).params(s.params())
                .query((rs, n) -> new DepartmentTotal(
                        rs.getInt("department_id"), rs.getString("department_name"),
                        rs.getInt("currency_id"), rs.getString("currency_name"),
                        money(rs, "total"), rs.getLong("expense_count")))
                .list();
    }

    /** Spending per employee, biggest first within each currency (capped at EMPLOYEE_ROW_LIMIT rows). */
    public List<EmployeeTotal> byEmployee(ReportFilter f) {
        Scoped s = scoped(f);
        Map<String, Object> params = new HashMap<>(s.params());
        params.put("limit", EMPLOYEE_ROW_LIMIT);
        String sql = s.cte() + """
                SELECT emp.employee_id, emp.first_name || ' ' || emp.last_name AS employee_name,
                       cur.currency_id, cur.name AS currency_name,
                       SUM(e.price) AS total, COUNT(*) AS expense_count
                FROM expense_management.expense e
                JOIN expense_management.employee emp ON emp.employee_id = e.employee_id
                JOIN expense_management.currency cur ON cur.currency_id = e.currency_id
                WHERE %s
                GROUP BY emp.employee_id, emp.first_name, emp.last_name, cur.currency_id, cur.name
                ORDER BY cur.currency_id, total DESC, emp.employee_id
                LIMIT :limit
                """.formatted(s.where());
        return jdbc.sql(sql).params(params)
                .query((rs, n) -> new EmployeeTotal(
                        rs.getInt("employee_id"), rs.getString("employee_name"),
                        rs.getInt("currency_id"), rs.getString("currency_name"),
                        money(rs, "total"), rs.getLong("expense_count")))
                .list();
    }
}