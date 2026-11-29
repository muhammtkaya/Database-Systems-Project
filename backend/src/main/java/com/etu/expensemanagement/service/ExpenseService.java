package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.request.CreateExpenseRequest;
import com.etu.expensemanagement.dto.request.DecisionRequest;
import com.etu.expensemanagement.dto.request.ExpenseHistoryQuery;
import com.etu.expensemanagement.dto.response.CursorPage;
import com.etu.expensemanagement.dto.response.ExpenseResponse;
import com.etu.expensemanagement.dto.response.PageResponse;
import com.etu.expensemanagement.exception.BadRequestException;
import com.etu.expensemanagement.exception.ConflictException;
import com.etu.expensemanagement.exception.ForbiddenException;
import com.etu.expensemanagement.exception.NotFoundException;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.model.Expense;
import com.etu.expensemanagement.model.ExpenseApproval;
import com.etu.expensemanagement.model.Role;
import com.etu.expensemanagement.repository.DepartmentRepository;
import com.etu.expensemanagement.repository.ExpenseApprovalRepository;
import com.etu.expensemanagement.repository.ExpenseRepository;
import com.etu.expensemanagement.util.AmountConverter;
import com.etu.expensemanagement.util.KeysetCursor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

@Service
public class ExpenseService {

    /** Timestamps are captured in the server's local zone so stored times match the wall clock. */
    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final EmployeeService employeeService;
    private final ExpenseRepository expenses;
    private final ExpenseApprovalRepository approvals;
    private final DepartmentRepository departments;

    public ExpenseService(EmployeeService employeeService,
            ExpenseRepository expenses,
            ExpenseApprovalRepository approvals,
            DepartmentRepository departments) {
        this.employeeService = employeeService;
        this.expenses = expenses;
        this.approvals = approvals;
        this.departments = departments;
    }

    /** The current employee files an expense for themselves; it starts life as PENDING. */
    @Transactional
    public ExpenseResponse createExpense(CreateExpenseRequest request) {
        Employee me = employeeService.requireCurrentEmployee();
        int price = AmountConverter.toMinorUnits(request.amount());
        // Keep the user-chosen expense day, but stamp it with the current time (not midnight),
        // so the stored timestamp reflects when the expense was actually filed.
        OffsetDateTime now = OffsetDateTime.now(ZONE);
        OffsetDateTime date = request.expenseDate()
                .atTime(now.toLocalTime())
                .atZone(ZONE)
                .toOffsetDateTime();

        Expense toSave = new Expense(
                null,
                me.employeeId(),
                me.departmentId(),
                request.vendorId(),
                request.categoryId(),
                request.currencyId(),
                date,
                price,
                Expense.PENDING);

        int id = expenses.save(toSave);
        return expenses.findResponseById(id)
                .orElseThrow(() -> new IllegalStateException("Expense " + id + " vanished right after insert"));
    }

    /** Default page size when the client does not ask for one. */
    static final int DEFAULT_PAGE_SIZE = 20;
    /** Hard cap so a client can never pull the whole table in one request. */
    static final int MAX_PAGE_SIZE = 100;

    /** The current employee's own expenses, newest first, one page at a time. */
    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponse> listMyExpenses(int page, int size) {
        Employee me = employeeService.requireCurrentEmployee();
        return expenses.findByEmployeeId(me.employeeId(), normalizePage(page), normalizeSize(size));
    }

    /**
     * One page of expenses awaiting this reviewer's decision. finance_admin sees the whole company;
     * any other manager (role_id >= 2) sees their own department and all sub-departments.
     */
    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponse> listPendingExpenses(int page, int size) {
        Employee me = employeeService.requireCurrentEmployee();
        employeeService.requireMinRole(me, Role.MANAGER, "Only managers can review expenses");
        int p = normalizePage(page);
        int s = normalizeSize(size);
        if (employeeService.isFinanceAdmin(me)) {
            return expenses.findAllPending(p, s);
        }
        List<Integer> scope = departments.findSubtreeDepartmentIds(me.departmentId());
        return expenses.findPendingByDepartmentIds(scope, p, s);
    }

    /** Statuses the history view shows when the caller does not pick one: the "paid or on its way" set. */
    private static final List<String> DEFAULT_HISTORY_STATUSES = List.of(Expense.APPROVED, Expense.PAID);

    /**
     * One keyset page of decided-expense history. finance_admin sees the whole company; any other
     * manager (role_id >= 2) is restricted to their own department subtree. Filters (status, date
     * range, department, employee) narrow the result so the working set stays small no matter how
     * large the table grows.
     */
    @Transactional(readOnly = true)
    public CursorPage<ExpenseResponse> listExpenseHistory(ExpenseHistoryQuery query) {
        Employee me = employeeService.requireCurrentEmployee();
        employeeService.requireMinRole(me, Role.MANAGER, "Only managers can view expense history");

        List<String> statuses = resolveStatuses(query.status());

        List<Integer> scope = null; // null => whole company (finance_admin)
        if (!employeeService.isFinanceAdmin(me)) {
            scope = departments.findSubtreeDepartmentIds(me.departmentId());
            if (query.departmentId() != null && !scope.contains(query.departmentId())) {
                throw new ForbiddenException("You can only view history within your department scope");
            }
        }

        OffsetDateTime from = query.from() == null ? null
                : query.from().atStartOfDay(ZONE).toOffsetDateTime();
        // 'to' is an inclusive day, so the exclusive upper bound is the start of the next day.
        OffsetDateTime to = query.to() == null ? null
                : query.to().plusDays(1).atStartOfDay(ZONE).toOffsetDateTime();
        KeysetCursor cursor = (query.cursor() == null || query.cursor().isBlank()) ? null
                : KeysetCursor.decode(query.cursor());

        return expenses.findHistory(
                statuses, scope, query.departmentId(), query.employeeId(),
                from, to, cursor, normalizeSize(query.size()));
    }

    private static List<String> resolveStatuses(String status) {
        if (status == null || status.isBlank()) {
            return DEFAULT_HISTORY_STATUSES;
        }
        String s = status.trim().toUpperCase(Locale.ROOT);
        return switch (s) {
            case Expense.APPROVED, Expense.PAID, Expense.REJECTED, Expense.PENDING -> List.of(s);
            default -> throw new BadRequestException("Unknown status: " + status);
        };
    }

    private static int normalizePage(int page) {
        return Math.max(page, 0);
    }

    private static int normalizeSize(int size) {
        if (size < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }

    @Transactional
    public ExpenseResponse approveExpense(int expenseId, DecisionRequest decision) {
        return decide(expenseId, decision, Expense.APPROVED);
    }

    @Transactional
    public ExpenseResponse rejectExpense(int expenseId, DecisionRequest decision) {
        return decide(expenseId, decision, Expense.REJECTED);
    }

    /**
     * Shared approve/reject path. Within one transaction it flips the expense status and records the
     * expense_approval row, so the two tables can never disagree.
     */
    private ExpenseResponse decide(int expenseId, DecisionRequest decision, String newStatus) {
        Employee me = employeeService.requireCurrentEmployee();
        employeeService.requireMinRole(me, Role.MANAGER, "Only managers can review expenses");

        Expense expense = expenses.findById(expenseId)
                .orElseThrow(() -> new NotFoundException("Expense " + expenseId + " not found"));

        if (!Expense.PENDING.equals(expense.status())) {
            throw new ConflictException("Expense " + expenseId + " is already " + expense.status());
        }
        if (me.employeeId().equals(expense.employeeId())) {
            throw new ForbiddenException("You cannot review your own expense");
        }
        if (!employeeService.isFinanceAdmin(me)) {
            List<Integer> scope = departments.findSubtreeDepartmentIds(me.departmentId());
            if (!scope.contains(expense.departmentId())) {
                throw new ForbiddenException("You can only review expenses within your department scope");
            }
        }

        expenses.updateStatus(expenseId, newStatus);
        String note = decision == null ? null : decision.comment();
        approvals.save(new ExpenseApproval(expenseId, me.employeeId(), null, null, note));

        return expenses.findResponseById(expenseId)
                .orElseThrow(() -> new IllegalStateException("Expense " + expenseId + " vanished during review"));
    }
}