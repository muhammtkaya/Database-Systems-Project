package com.etu.expensemanagement.controller;

import com.etu.expensemanagement.dto.request.CreatePayoutBatchRequest;
import com.etu.expensemanagement.dto.response.ExpenseResponse;
import com.etu.expensemanagement.dto.response.PayoutBatchResponse;
import com.etu.expensemanagement.service.PayoutBatchService;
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
@RequestMapping("/api/payout-batches")
public class PayoutBatchController {

    private final PayoutBatchService payoutBatchService;

    public PayoutBatchController(PayoutBatchService payoutBatchService) {
        this.payoutBatchService = payoutBatchService;
    }

    /** All payout batches, newest first. */
    @GetMapping
    public List<PayoutBatchResponse> list() {
        return payoutBatchService.listBatches();
    }

    /** Approved expenses eligible to be put into a new batch. */
    @GetMapping("/eligible-expenses")
    public List<ExpenseResponse> eligibleExpenses() {
        return payoutBatchService.listEligibleExpenses();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PayoutBatchResponse create(@Valid @RequestBody CreatePayoutBatchRequest request) {
        return payoutBatchService.createBatch(request);
    }

    @PostMapping("/{id}/complete")
    public PayoutBatchResponse complete(@PathVariable int id) {
        return payoutBatchService.completeBatch(id);
    }

    @PostMapping("/{id}/cancel")
    public PayoutBatchResponse cancel(@PathVariable int id) {
        return payoutBatchService.cancelBatch(id);
    }
}
