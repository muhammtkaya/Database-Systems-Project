package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.dto.response.CursorPage;
import com.etu.expensemanagement.dto.response.ExpenseResponse;
import com.etu.expensemanagement.dto.response.PageResponse;
import com.etu.expensemanagement.model.Expense;
import com.etu.expensemanagement.util.AmountConverter;
import com.etu.expensemanagement.util.KeysetCursor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class ExpenseRepository {

    /**
     * Display zone: a TIMESTAMPTZ comes back as UTC, so convert to local before
     * taking its date.
     */
    private static final ZoneId ZONE = ZoneId.systemDefault();

    /**
     * Join used by every read that returns a full ExpenseResponse (names + decision
     * note).
     */
    private static final String RESPONSE_SELECT = """
            SELECT expense_id, employee_id, first_name, last_name,
                   department_id, department_name,
                   vendor_id, vendor_name,
                   category_id, category_name,
                   currency_id, currency_name,
                   date, price, status, decision_note
            FROM expense_management.v_expense_detail e
            """;

    private final JdbcClient jdbc;

    public ExpenseRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Raw expense row - used by the approve/reject flow to check ownership and
     * current status.
     */
    private static Expense mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Expense(
                rs.getInt("expense_id"),
                rs.getObject("employee_id", Integer.class),
                rs.getObject("department_id", Integer.class),
                rs.getObject("vendor_id", Integer.class),
                rs.getObject("category_id", Integer.class),
                rs.getObject("currency_id", Integer.class),
                rs.getObject("date", OffsetDateTime.class),
                rs.getInt("price"),
                rs.getString("status"));
    }

    private static ExpenseResponse mapResponse(ResultSet rs, int rowNum) throws SQLException {
        OffsetDateTime date = rs.getObject("date", OffsetDateTime.class);
        return new ExpenseResponse(
                rs.getInt("expense_id"),
                rs.getObject("employee_id", Integer.class),
                rs.getString("first_name") + " " + rs.getString("last_name"),
                rs.getObject("department_id", Integer.class),
                rs.getString("department_name"),
                rs.getObject("vendor_id", Integer.class),
                rs.getString("vendor_name"),
                rs.getObject("category_id", Integer.class),
                rs.getString("category_name"),
                rs.getObject("currency_id", Integer.class),
                rs.getString("currency_name"),
                date == null ? null : date.atZoneSameInstant(ZONE).toLocalDate(),
                AmountConverter.toAmount(rs.getInt("price")),
                rs.getString("status"),
                rs.getString("decision_note"));
    }

    /**
     * Inserts a new expense (status defaults to PENDING in the schema) and returns
     * its generated id.
     */
    public int save(Expense expense) {
        return jdbc.sql("""
                INSERT INTO expense_management.expense
                    (employee_id, department_id, vendor_id, category_id, currency_id, date, price, status)
                VALUES (:employeeId, :departmentId, :vendorId, :categoryId, :currencyId, :date, :price, :status)
                RETURNING expense_id
                """)
                .param("employeeId", expense.employeeId())
                .param("departmentId", expense.departmentId())
                .param("vendorId", expense.vendorId())
                .param("categoryId", expense.categoryId())
                .param("currencyId", expense.currencyId())
                .param("date", expense.date())
                .param("price", expense.price())
                .param("status", expense.status())
                .query(Integer.class)
                .single();
    }

    /** Raw row by id (for authorization and status checks). */
    public Optional<Expense> findById(int expenseId) {
        return jdbc.sql("""
                SELECT expense_id, employee_id, department_id, vendor_id, category_id,
                       currency_id, date, price, status
                FROM expense_management.expense
                WHERE expense_id = :id
                """)
                .param("id", expenseId)
                .query(ExpenseRepository::mapRow)
                .optional();
    }

    /**
     * Full response (names + note) by id - used to echo a freshly created or
     * just-decided expense.
     */
    public Optional<ExpenseResponse> findResponseById(int expenseId) {
        return jdbc.sql(RESPONSE_SELECT + " WHERE e.expense_id = :id")
                .param("id", expenseId)
                .query(ExpenseRepository::mapResponse)
                .optional();
    }

    /**
     * One page of a single employee's expenses, newest first. Used by: GET
     * /api/expenses/my.
     * Runs a COUNT for the total and a LIMIT/OFFSET slice for the page, so only
     * {@code size}
     * rows ever leave the database.
     */
    public PageResponse<ExpenseResponse> findByEmployeeId(int employeeId, int page, int size) {
        long total = jdbc.sql("""
                SELECT COUNT(*) FROM expense_management.expense WHERE employee_id = :employeeId
                """)
                .param("employeeId", employeeId)
                .query(Long.class)
                .single();

        List<ExpenseResponse> content = total == 0 ? List.of()
                : jdbc.sql(RESPONSE_SELECT + """
                         WHERE e.employee_id = :employeeId
                         ORDER BY e.date DESC, e.expense_id DESC
                         LIMIT :size OFFSET :offset
                        """)
                        .param("employeeId", employeeId)
                        .param("size", size)
                        .param("offset", (long) page * size)
                        .query(ExpenseRepository::mapResponse)
                        .list();

        return PageResponse.of(content, page, size, total);
    }

    /**
     * One page of pending expenses whose department is in the given set (a
     * manager's own + sub-departments).
     */
    public PageResponse<ExpenseResponse> findPendingByDepartmentIds(List<Integer> departmentIds, int page, int size) {
        if (departmentIds == null || departmentIds.isEmpty()) {
            return PageResponse.of(List.of(), page, size, 0);
        }

        long total = jdbc.sql("""
                SELECT COUNT(*) FROM expense_management.expense
                WHERE status = 'PENDING' AND department_id IN (:departmentIds)
                """)
                .param("departmentIds", departmentIds)
                .query(Long.class)
                .single();

        List<ExpenseResponse> content = total == 0 ? List.of()
                : jdbc.sql(RESPONSE_SELECT + """
                         WHERE e.status = 'PENDING' AND e.department_id IN (:departmentIds)
                         ORDER BY e.date ASC, e.expense_id ASC
                         LIMIT :size OFFSET :offset
                        """)
                        .param("departmentIds", departmentIds)
                        .param("size", size)
                        .param("offset", (long) page * size)
                        .query(ExpenseRepository::mapResponse)
                        .list();

        return PageResponse.of(content, page, size, total);
    }

    /** One page of every pending expense in the company. Used by finance_admin. */
    public PageResponse<ExpenseResponse> findAllPending(int page, int size) {
        long total = jdbc.sql("""
                SELECT COUNT(*) FROM expense_management.expense WHERE status = 'PENDING'
                """)
                .query(Long.class)
                .single();

        List<ExpenseResponse> content = total == 0 ? List.of()
                : jdbc.sql(RESPONSE_SELECT + """
                         WHERE e.status = 'PENDING'
                         ORDER BY e.date ASC, e.expense_id ASC
                         LIMIT :size OFFSET :offset
                        """)
                        .param("size", size)
                        .param("offset", (long) page * size)
                        .query(ExpenseRepository::mapResponse)
                        .list();

        return PageResponse.of(content, page, size, total);
    }

    /**
     * A history row carries the full response plus the raw timestamp, needed to
     * build the next cursor.
     */
    private record HistoryRow(ExpenseResponse response, OffsetDateTime date) {
    }

    private static HistoryRow mapHistoryRow(ResultSet rs, int rowNum) throws SQLException {
        return new HistoryRow(mapResponse(rs, rowNum), rs.getObject("date", OffsetDateTime.class));
    }

    /**
     * One keyset page of decided expenses, newest first, for the manager/finance
     * history view.
     * All filters are optional and applied with AND. Pagination is keyset, not
     * offset: it continues
     * strictly before the {@code after} position, so deep pages cost the same as
     * the first and no
     * COUNT is run. The slice fetches {@code size + 1} rows to tell whether another
     * page exists.
     *
     * @param statuses        statuses to include (e.g. APPROVED, PAID); never empty
     * @param departmentScope null = whole company (finance_admin); otherwise
     *                        restrict to these departments
     * @param departmentId    optional single-department filter (caller checks it is
     *                        within scope)
     * @param employeeId      optional single-employee filter
     * @param fromInclusive   optional lower bound on date (inclusive)
     * @param toExclusive     optional upper bound on date (exclusive)
     * @param after           optional keyset cursor to continue from
     * @param size            page size (rows actually returned)
     */
    public CursorPage<ExpenseResponse> findHistory(
            List<String> statuses,
            List<Integer> departmentScope,
            Integer departmentId,
            Integer employeeId,
            OffsetDateTime fromInclusive,
            OffsetDateTime toExclusive,
            KeysetCursor after,
            int size) {

        // An empty scope list means "no departments visible" -> no rows (avoids an
        // invalid IN ()).
        if (departmentScope != null && departmentScope.isEmpty()) {
            return new CursorPage<>(List.of(), null, false);
        }

        StringBuilder sql = new StringBuilder(RESPONSE_SELECT).append(" WHERE e.status IN (:statuses)");
        Map<String, Object> params = new HashMap<>();
        params.put("statuses", statuses);

        if (departmentScope != null) {
            sql.append(" AND e.department_id IN (:scope)");
            params.put("scope", departmentScope);
        }
        if (departmentId != null) {
            sql.append(" AND e.department_id = :departmentId");
            params.put("departmentId", departmentId);
        }
        if (employeeId != null) {
            sql.append(" AND e.employee_id = :employeeId");
            params.put("employeeId", employeeId);
        }
        if (fromInclusive != null) {
            sql.append(" AND e.date >= :fromDate");
            params.put("fromDate", fromInclusive);
        }
        if (toExclusive != null) {
            sql.append(" AND e.date < :toDate");
            params.put("toDate", toExclusive);
        }
        if (after != null) {
            sql.append(" AND (e.date, e.expense_id) < (:cursorDate, :cursorId)");
            params.put("cursorDate", after.date());
            params.put("cursorId", after.expenseId());
        }
        sql.append(" ORDER BY e.date DESC, e.expense_id DESC LIMIT :limit");
        params.put("limit", size + 1); // one extra row tells us whether a next page exists

        List<HistoryRow> rows = jdbc.sql(sql.toString())
                .params(params)
                .query(ExpenseRepository::mapHistoryRow)
                .list();

        boolean hasNext = rows.size() > size;
        List<HistoryRow> pageRows = hasNext ? rows.subList(0, size) : rows;

        List<ExpenseResponse> content = pageRows.stream().map(HistoryRow::response).toList();
        String nextCursor = null;
        if (hasNext && !pageRows.isEmpty()) {
            HistoryRow last = pageRows.get(pageRows.size() - 1);
            nextCursor = new KeysetCursor(last.date(), last.response().id()).encode();
        }
        return new CursorPage<>(content, nextCursor, hasNext);
    }

    /**
     * Approved expenses not yet attached to any payout batch (eligible for a new
     * batch).
     */
    /**
     * Oldest eligible expenses first, capped so the payout screen stays fast. On a large data set
     * there can be tens of thousands of APPROVED, unbatched expenses; sending them all forces an
     * on-disk sort in the database and a huge payload in the browser. A finance admin builds one
     * batch from the oldest items, so the newest ones below the cap can wait for the next batch.
     */
    private static final int ELIGIBLE_PAYOUT_LIMIT = 500;

    public List<ExpenseResponse> findApprovedUnbatched() {
        return jdbc.sql("""
                SELECT expense_id, employee_id, first_name, last_name,
                       department_id, department_name,
                       vendor_id, vendor_name,
                       category_id, category_name,
                       currency_id, currency_name,
                       date, price, status, decision_note
                FROM expense_management.v_eligible_payout_expense
                ORDER BY date ASC, expense_id ASC
                LIMIT :limit
                """)
                .param("limit", ELIGIBLE_PAYOUT_LIMIT)
                .query(ExpenseRepository::mapResponse)
                .list();
    }

    /**
     * Marks the given expenses PAID, but only those still APPROVED. Returns how
     * many were changed.
     */
    public int markAsPaidByIds(List<Integer> expenseIds) {
        if (expenseIds == null || expenseIds.isEmpty()) {
            return 0;
        }
        return jdbc.sql("""
                UPDATE expense_management.expense
                SET status = 'PAID'
                WHERE expense_id IN (:expenseIds) AND status = 'APPROVED'
                """)
                .param("expenseIds", expenseIds)
                .update();
    }

    /**
     * Moves an expense to a new status. Returns the number of rows changed (0 = not
     * found).
     */
    public int updateStatus(int expenseId, String status) {
        return jdbc.sql("""
                UPDATE expense_management.expense
                SET status = :status
                WHERE expense_id = :id
                """)
                .param("status", status)
                .param("id", expenseId)
                .update();
    }
}
