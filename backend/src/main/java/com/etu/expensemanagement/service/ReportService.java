package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.request.ReportQuery;
import com.etu.expensemanagement.dto.response.SpendingReportResponse;
import com.etu.expensemanagement.exception.BadRequestException;
import com.etu.expensemanagement.exception.ForbiddenException;
import com.etu.expensemanagement.exception.NotFoundException;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.model.Expense;
import com.etu.expensemanagement.model.ReportFilter;
import com.etu.expensemanagement.model.ReportScope;
import com.etu.expensemanagement.model.Role;
import com.etu.expensemanagement.repository.DepartmentRepository;
import com.etu.expensemanagement.repository.ReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

@Service
public class ReportService {

    private static final ZoneId ZONE = ZoneId.systemDefault();
    private static final List<String> GRANULARITIES = List.of("day", "week", "month", "quarter", "year");
    private static final String DEFAULT_GRANULARITY = "month";
    /** "Spending" = money that was approved (and possibly already paid out). */
    private static final List<String> DEFAULT_STATUSES = List.of(Expense.APPROVED, Expense.PAID);

    private final EmployeeService employeeService;
    private final ReportRepository reports;
    private final DepartmentRepository departments;

    public ReportService(EmployeeService employeeService, ReportRepository reports, DepartmentRepository departments) {
        this.employeeService = employeeService;
        this.reports = reports;
        this.departments = departments;
    }

    /** The caller's own spending. Any employee. */
    @Transactional(readOnly = true)
    public SpendingReportResponse getMyReport(ReportQuery q) {
        Employee me = employeeService.requireCurrentEmployee();
        Window w = window(q);
        ReportFilter f = filter(ReportScope.ME, me.employeeId(), null, q, w);
        return build(ReportScope.ME, null, f, w, false, false);
    }

    /**
     * Spending of a department and all its sub-departments (manager or higher). A manager can only
     * look inside their own department subtree; finance_admin may pick any department.
     * Without departmentId the caller's own department is used.
     */
    @Transactional(readOnly = true)
    public SpendingReportResponse getDepartmentReport(ReportQuery q) {
        Employee me = employeeService.requireCurrentEmployee();
        employeeService.requireMinRole(me, Role.MANAGER, "Only managers can view department reports");
        Window w = window(q);

        Integer root = q.departmentId() != null ? q.departmentId() : me.departmentId();
        if (root == null) {
            throw new BadRequestException("You have no department; pass departmentId");
        }
        if (employeeService.isFinanceAdmin(me)) {
            if (departments.findById(root).isEmpty()) {
                throw new NotFoundException("Department " + root + " not found");
            }
        } else {
            if (me.departmentId() == null) {
                throw new ForbiddenException("You can only view reports within your department scope");
            }
            List<Integer> scope = departments.findSubtreeDepartmentIds(me.departmentId());
            if (!scope.contains(root)) {
                throw new ForbiddenException("You can only view reports within your department scope");
            }
        }

        ReportFilter f = filter(ReportScope.DEPARTMENT, null, root, q, w);
        return build(ReportScope.DEPARTMENT, root, f, w, true, true);
    }

    /** The whole company (finance_admin only). */
    @Transactional(readOnly = true)
    public SpendingReportResponse getCompanyReport(ReportQuery q) {
        Employee me = employeeService.requireCurrentEmployee();
        employeeService.requireMinRole(me, Role.FINANCE_ADMIN, "Only finance admins can view the company report");
        Window w = window(q);
        ReportFilter f = filter(ReportScope.COMPANY, null, null, q, w);
        return build(ReportScope.COMPANY, null, f, w, true, true);
    }

    private SpendingReportResponse build(ReportScope scope, Integer departmentId, ReportFilter f, Window w,
            boolean withDepartments, boolean withEmployees) {
        return new SpendingReportResponse(
                scope.name(), departmentId, w.from(), w.to(), w.unit(), w.statuses(),
                reports.totalsByCurrency(f),
                reports.timeSeries(f),
                reports.byCategory(f),
                withDepartments ? reports.byDepartment(f) : List.of(),
                withEmployees ? reports.byEmployee(f) : List.of());
    }

    private static ReportFilter filter(ReportScope scope, Integer employeeId, Integer rootDepartmentId,
            ReportQuery q, Window w) {
        return new ReportFilter(
                scope, employeeId, rootDepartmentId, w.statuses(),
                w.from().atStartOfDay(ZONE).toOffsetDateTime(),
                // 'to' is an inclusive day, so the exclusive upper bound is the start of the next day
                w.to().plusDays(1).atStartOfDay(ZONE).toOffsetDateTime(),
                q.currencyId(), q.vendorId(), w.unit());
    }

    /** The validated, defaulted request parameters. */
    private record Window(LocalDate from, LocalDate to, String unit, List<String> statuses) {
    }

    private static Window window(ReportQuery q) {
        LocalDate to = q.to() != null ? q.to() : LocalDate.now(ZONE);
        LocalDate from = q.from() != null ? q.from() : to.minusMonths(12);
        if (from.isAfter(to)) {
            throw new BadRequestException("from must not be after to");
        }
        String unit = (q.granularity() == null || q.granularity().isBlank())
                ? DEFAULT_GRANULARITY
                : q.granularity().trim().toLowerCase(Locale.ROOT);
        if (!GRANULARITIES.contains(unit)) {
            throw new BadRequestException("granularity must be one of " + GRANULARITIES);
        }
        return new Window(from, to, unit, resolveStatuses(q.status()));
    }

    private static List<String> resolveStatuses(String status) {
        if (status == null || status.isBlank()) {
            return DEFAULT_STATUSES;
        }
        String s = status.trim().toUpperCase(Locale.ROOT);
        return switch (s) {
            case Expense.APPROVED, Expense.PAID, Expense.REJECTED, Expense.PENDING -> List.of(s);
            default -> throw new BadRequestException("Unknown status: " + status);
        };
    }
}