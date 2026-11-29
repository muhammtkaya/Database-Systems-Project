package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.model.Currency;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class CurrencyRepository {

    private final JdbcClient jdbc;

    public CurrencyRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static Currency map(ResultSet rs, int rowNum) throws SQLException {
        return new Currency(
                rs.getInt("currency_id"),
                rs.getString("name"),
                rs.getString("decimal_name"));
    }

    /** Used by: GET /api/currencies. */
    public List<Currency> findAllOrderById() {
        return jdbc.sql("""
                SELECT currency_id, name, decimal_name
                FROM expense_management.currency
                ORDER BY currency_id
                """)
                .query(CurrencyRepository::map)
                .list();
    }
}