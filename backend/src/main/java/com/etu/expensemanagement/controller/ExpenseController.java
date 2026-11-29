package com.etu.expensemanagement.controller;

import com.etu.expensemanagement.dto.request.CreateExpenseRequest;
import com.etu.expensemanagement.dto.request.DecisionRequest;
import com.etu.expensemanagement.dto.response.ExpenseResponse;
import com.etu.expensemanagement.dto.response.PageResponse;
import com.etu.expensemanagement.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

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

    /** One page of the current employee's own expenses (page is 0-based; size defaults to 20). */
    @GetMapping("/my")
    public PageResponse<ExpenseResponse> my(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return expenseService.listMyExpenses(page, size);
    }

    /** One page of expenses awaiting the current manager's decision (page is 0-based; size defaults to 20). */
    @GetMapping("/pending")
    public PageResponse<ExpenseResponse> pending(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return expenseService.listPendingExpenses(page, size);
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
