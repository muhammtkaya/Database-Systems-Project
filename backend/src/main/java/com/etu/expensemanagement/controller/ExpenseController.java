package com.etu.expensemanagement.controller;

import com.etu.expensemanagement.dto.request.CreateExpenseRequest;
import com.etu.expensemanagement.dto.request.DecisionRequest;
import com.etu.expensemanagement.dto.response.ExpenseResponse;
import com.etu.expensemanagement.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    /** The current employee files a new expense (starts PENDING). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(@Valid @RequestBody CreateExpenseRequest request) {
        return expenseService.createExpense(request);
    }

    /** The current employee's own expenses. */
    @GetMapping("/my")
    public List<ExpenseResponse> my() {
        return expenseService.listMyExpenses();
    }

    /** Expenses awaiting the current manager's decision. */
    @GetMapping("/pending")
    public List<ExpenseResponse> pending() {
        return expenseService.listPendingExpenses();
    }

    @PostMapping("/{id}/approve")
    public ExpenseResponse approve(@PathVariable int id, @Valid @RequestBody(required = false) DecisionRequest decision) {
        return expenseService.approveExpense(id, decision);
    }

    @PostMapping("/{id}/reject")
    public ExpenseResponse reject(@PathVariable int id, @Valid @RequestBody(required = false) DecisionRequest decision) {
        return expenseService.rejectExpense(id, decision);
    }
}
