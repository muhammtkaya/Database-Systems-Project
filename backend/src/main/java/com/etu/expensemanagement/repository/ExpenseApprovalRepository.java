package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.model.ExpenseApproval;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class ExpenseApprovalRepository {

    private final JdbcClient jdbc;

    public ExpenseApprovalRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static ExpenseApproval map(ResultSet rs, int rowNum) throws SQLException {
        return new ExpenseApproval(
                rs.getInt("expense_id"),
                rs.getObject("reviewed_by", Integer.class),
                rs.getObject("reviewed_at", OffsetDateTime.class),
                rs.getObject("batch_id", Integer.class),
                rs.getString("note"));
    }

    /**
     * Records who reviewed an expense and their note. reviewed_at defaults to NOW() and batch_id stays
     * NULL until the expense is added to a payout batch (a later phase).
     */
    public void save(ExpenseApproval approval) {
        jdbc.sql("""
                INSERT INTO expense_management.expense_approval (expense_id, reviewed_by, note)
                VALUES (:expenseId, :reviewedBy, :note)
                """)
                .param("expenseId", approval.expenseId())
                .param("reviewedBy", approval.reviewedBy())
                .param("note", approval.note())
                .update();
    }

    public Optional<ExpenseApproval> findByExpenseId(int expenseId) {
        return jdbc.sql("""
                SELECT expense_id, reviewed_by, reviewed_at, batch_id, note
                FROM expense_management.expense_approval
                WHERE expense_id = :id
                """)
                .param("id", expenseId)
                .query(ExpenseApprovalRepository::map)
                .optional();
    }

    /**
     * Attaches the given expenses to a payout batch. Only rows that are currently unbatched AND whose
     * expense is APPROVED are touched, so a rejected or already-batched expense can never slip in.
     * Returns how many rows were actually assigned (caller compares to the requested count).
     */
    public int assignBatchId(List<Integer> expenseIds, int batchId) {
        if (expenseIds == null || expenseIds.isEmpty()) {
            return 0;
        }
        return jdbc.sql("""
                UPDATE expense_management.expense_approval a
                SET batch_id = :batchId
                FROM expense_management.expense e
                WHERE a.expense_id = e.expense_id
                  AND a.expense_id IN (:expenseIds)
                  AND a.batch_id IS NULL
                  AND e.status = 'APPROVED'
                """)
                .param("batchId", batchId)
                .param("expenseIds", expenseIds)
                .update();
    }

    /** Detaches every expense from a batch (used when a DRAFT batch is cancelled). */
    public int clearBatchId(int batchId) {
        return jdbc.sql("""
                UPDATE expense_management.expense_approval
                SET batch_id = NULL
                WHERE batch_id = :batchId
                """)
                .param("batchId", batchId)
                .update();
    }

    /** Ids of the expenses grouped by a batch. */
    public List<Integer> findExpenseIdsByBatchId(int batchId) {
        return jdbc.sql("""
                SELECT expense_id FROM expense_management.expense_approval
                WHERE batch_id = :batchId
                """)
                .param("batchId", batchId)
                .query(Integer.class)
                .list();
    }
}
