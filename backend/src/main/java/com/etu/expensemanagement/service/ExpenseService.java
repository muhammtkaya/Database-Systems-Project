package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.request.CreateExpenseRequest;
import com.etu.expensemanagement.dto.request.DecisionRequest;
import com.etu.expensemanagement.dto.response.ExpenseResponse;
import com.etu.expensemanagement.exception.ConflictException;
import com.etu.expensemanagement.exception.ForbiddenException;
import com.etu.expensemanagement.exception.NotFoundException;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.model.Expense;
import com.etu.expensemanagement.model.ExpenseApproval;
import com.etu.expensemanagement.repository.DepartmentRepository;
import com.etu.expensemanagement.repository.ExpenseApprovalRepository;
import com.etu.expensemanagement.repository.ExpenseRepository;
import com.etu.expensemanagement.util.AmountConverter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class ExpenseService {

    /** role_id >= 2 (manager, admin, finance_admin) may review expenses. */
    private static final int MANAGER_ROLE = 2;
    /** role_id == 4 (finance_admin) sees and reviews the whole company. */
    private static final int FINANCE_ADMIN_ROLE = 4;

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
        OffsetDateTime date = request.expenseDate().atStartOfDay().atOffset(ZoneOffset.UTC);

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

    /** The current employee's own expenses, newest first. */
    @Transactional(readOnly = true)
    public List<ExpenseResponse> listMyExpenses() {
        Employee me = employeeService.requireCurrentEmployee();
        return expenses.findByEmployeeId(me.employeeId());
    }

    /**
     * Expenses awaiting this reviewer's decision. finance_admin sees the whole company;
     * any other manager (role_id >= 2) sees their own department and all sub-departments.
     */
    @Transactional(readOnly = true)
    public List<ExpenseResponse> listPendingExpenses() {
        Employee me = employeeService.requireCurrentEmployee();
        requireManager(me);
        if (isFinanceAdmin(me)) {
            return expenses.findAllPending();
        }
        List<Integer> scope = departments.findSubtreeDepartmentIds(me.departmentId());
        return expenses.findPendingByDepartmentIds(scope);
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
        requireManager(me);

        Expense expense = expenses.findById(expenseId)
                .orElseThrow(() -> new NotFoundException("Expense " + expenseId + " not found"));

        if (!Expense.PENDING.equals(expense.status())) {
            throw new ConflictException("Expense " + expenseId + " is already " + expense.status());
        }
        if (me.employeeId().equals(expense.employeeId())) {
            throw new ForbiddenException("You cannot review your own expense");
        }

        expenses.updateStatus(expenseId, newStatus);
        String note = decision == null ? null : decision.comment();
        approvals.save(new ExpenseApproval(expenseId, me.employeeId(), null, null, note));

        return expenses.findResponseById(expenseId)
                .orElseThrow(() -> new IllegalStateException("Expense " + expenseId + " vanished during review"));
    }

    private void requireManager(Employee employee) {
        if (employee.roleId() == null || employee.roleId() < MANAGER_ROLE) {
            throw new ForbiddenException("Only managers can review expenses");
        }
    }

    private boolean isFinanceAdmin(Employee employee) {
        return employee.roleId() != null && employee.roleId() == FINANCE_ADMIN_ROLE;
    }
}
