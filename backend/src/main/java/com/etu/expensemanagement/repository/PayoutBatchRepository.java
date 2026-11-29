package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.dto.response.PayoutBatchResponse;
import com.etu.expensemanagement.model.PayoutBatch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class PayoutBatchRepository {

    private final JdbcClient jdbc;

    public PayoutBatchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static PayoutBatch mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new PayoutBatch(
                rs.getInt("batch_id"),
                rs.getString("description"),
                rs.getObject("payment_date", OffsetDateTime.class),
                rs.getString("status"));
    }

    /** A batch plus how many expenses it currently groups (via expense_approval.batch_id). */
    private static PayoutBatchResponse mapResponse(ResultSet rs, int rowNum) throws SQLException {
        OffsetDateTime paid = rs.getObject("payment_date", OffsetDateTime.class);
        return new PayoutBatchResponse(
                rs.getInt("batch_id"),
                rs.getString("description"),
                rs.getString("status"),
                paid == null ? null : paid.toLocalDate(),
                rs.getInt("item_count"));
    }

    private static final String RESPONSE_SELECT = """
            SELECT b.batch_id, b.description, b.payment_date, b.status,
                   (SELECT COUNT(*) FROM expense_management.expense_approval a
                    WHERE a.batch_id = b.batch_id) AS item_count
            FROM expense_management.payout_batch b
            """;

    /** Inserts a new DRAFT batch and returns its generated id. */
    public int save(String description) {
        return jdbc.sql("""
                INSERT INTO expense_management.payout_batch (description, status)
                VALUES (:description, 'DRAFT')
                RETURNING batch_id
                """)
                .param("description", description)
                .query(Integer.class)
                .single();
    }

    /** All batches, newest first, each with its item count. */
    public List<PayoutBatchResponse> findAll() {
        return jdbc.sql(RESPONSE_SELECT + " ORDER BY b.batch_id DESC")
                .query(PayoutBatchRepository::mapResponse)
                .list();
    }

    /** One batch with its item count (for echoing after create/complete/cancel). */
    public Optional<PayoutBatchResponse> findResponseById(int batchId) {
        return jdbc.sql(RESPONSE_SELECT + " WHERE b.batch_id = :id")
                .param("id", batchId)
                .query(PayoutBatchRepository::mapResponse)
                .optional();
    }

    /** Raw batch row (for status checks). */
    public Optional<PayoutBatch> findById(int batchId) {
        return jdbc.sql("""
                SELECT batch_id, description, payment_date, status
                FROM expense_management.payout_batch
                WHERE batch_id = :id
                """)
                .param("id", batchId)
                .query(PayoutBatchRepository::mapRow)
                .optional();
    }

    /** Sets a batch's status; passing a non-null paymentDate stamps it (used when completing). */
    public int updateStatus(int batchId, String status, OffsetDateTime paymentDate) {
        return jdbc.sql("""
                UPDATE expense_management.payout_batch
                SET status = :status, payment_date = :paymentDate
                WHERE batch_id = :id
                """)
                .param("status", status)
                .param("paymentDate", paymentDate)
                .param("id", batchId)
                .update();
    }
}
