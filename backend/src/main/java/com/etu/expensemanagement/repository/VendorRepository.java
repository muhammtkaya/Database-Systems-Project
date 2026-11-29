package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.model.Vendor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class VendorRepository {

    private final JdbcClient jdbc;

    public VendorRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static Vendor map(ResultSet rs, int rowNum) throws SQLException {
        return new Vendor(
                rs.getInt("vendor_id"),
                rs.getString("name"));
    }

    /**
     * Vendors for the expense-form picker, capped at {@code limit} so this master list can never
     * dump the whole table into one response. {@code q} (optional) filters by name (case-insensitive,
     * substring) so a large vendor list stays usable via type-to-search instead of an unbounded dropdown.
     */
    public List<Vendor> search(String q, int limit) {
        boolean hasQuery = q != null && !q.isBlank();
        String sql = "SELECT vendor_id, name FROM expense_management.vendor"
                + (hasQuery ? " WHERE name ILIKE :q" : "")
                + " ORDER BY name LIMIT :limit";

        var spec = jdbc.sql(sql).param("limit", limit);
        if (hasQuery) {
            spec = spec.param("q", "%" + q.trim() + "%");
        }
        return spec.query(VendorRepository::map).list();
    }
}