package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.request.CreatePayoutBatchRequest;
import com.etu.expensemanagement.dto.response.ExpenseResponse;
import com.etu.expensemanagement.dto.response.PayoutBatchResponse;
import com.etu.expensemanagement.exception.ConflictException;
import com.etu.expensemanagement.exception.NotFoundException;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.model.PayoutBatch;
import com.etu.expensemanagement.model.Role;
import com.etu.expensemanagement.repository.ExpenseApprovalRepository;
import com.etu.expensemanagement.repository.ExpenseRepository;
import com.etu.expensemanagement.repository.PayoutBatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Payout batches (requirement 6): group APPROVED expenses, then pay them all at once. Only
 * finance_admin may use these endpoints. Every state change runs in one transaction so the batch
 * status, the expense_approval links and the expense statuses can never disagree.
 */
@Service
public class PayoutBatchService {

    private final EmployeeService employeeService;
    private final PayoutBatchRepository batches;
    private final ExpenseRepository expenses;
    private final ExpenseApprovalRepository approvals;

    public PayoutBatchService(EmployeeService employeeService,
            PayoutBatchRepository batches,
            ExpenseRepository expenses,
            ExpenseApprovalRepository approvals) {
        this.employeeService = employeeService;
        this.batches = batches;
        this.expenses = expenses;
        this.approvals = approvals;
    }

    private void requireFinanceAdmin() {
        Employee me = employeeService.requireCurrentEmployee();
        employeeService.requireMinRole(me, Role.FINANCE_ADMIN, "Only finance admins can manage payout batches");
    }

    /** Approved, not-yet-batched expenses that may be put into a new batch. */
    @Transactional(readOnly = true)
    public List<ExpenseResponse> listEligibleExpenses() {
        requireFinanceAdmin();
        return expenses.findApprovedUnbatched();
    }

    @Transactional(readOnly = true)
    public List<PayoutBatchResponse> listBatches() {
        requireFinanceAdmin();
        return batches.findAll();
    }

    /**
     * Creates a DRAFT batch and attaches the chosen expenses. If any id is not currently an
     * approved, unbatched expense, the whole operation rolls back (409) so a batch is never created
     * with a partial or invalid selection.
     */
    @Transactional
    public PayoutBatchResponse createBatch(CreatePayoutBatchRequest request) {
        requireFinanceAdmin();
        List<Integer> ids = request.expenseIds().stream().distinct().toList();

        int batchId = batches.save(request.description());
        int assigned = approvals.assignBatchId(ids, batchId);
        if (assigned != ids.size()) {
            throw new ConflictException(
                    "Some expenses are not approved or already belong to a batch; nothing was created");
        }
        return batches.findResponseById(batchId)
                .orElseThrow(() -> new IllegalStateException("Batch " + batchId + " vanished right after insert"));
    }

    /** Completes a DRAFT batch: its expenses become PAID and the batch is stamped COMPLETED. */
    @Transactional
    public PayoutBatchResponse completeBatch(int batchId) {
        requireFinanceAdmin();
        PayoutBatch batch = requireDraft(batchId);

        List<Integer> ids = approvals.findExpenseIdsByBatchId(batch.batchId());
        expenses.markAsPaidByIds(ids);
        batches.updateStatus(batch.batchId(), PayoutBatch.COMPLETED, OffsetDateTime.now(ZoneOffset.UTC));

        return batches.findResponseById(batchId)
                .orElseThrow(() -> new IllegalStateException("Batch " + batchId + " vanished during complete"));
    }

    /** Cancels a DRAFT batch: its expenses are detached (become eligible again) and it is CANCELLED. */
    @Transactional
    public PayoutBatchResponse cancelBatch(int batchId) {
        requireFinanceAdmin();
        PayoutBatch batch = requireDraft(batchId);

        approvals.clearBatchId(batch.batchId());
        batches.updateStatus(batch.batchId(), PayoutBatch.CANCELLED, null);

        return batches.findResponseById(batchId)
                .orElseThrow(() -> new IllegalStateException("Batch " + batchId + " vanished during cancel"));
    }

    private PayoutBatch requireDraft(int batchId) {
        PayoutBatch batch = batches.findById(batchId)
                .orElseThrow(() -> new NotFoundException("Payout batch " + batchId + " not found"));
        if (!PayoutBatch.DRAFT.equals(batch.status())) {
            throw new ConflictException("Payout batch " + batchId + " is already " + batch.status());
        }
        return batch;
    }
}
