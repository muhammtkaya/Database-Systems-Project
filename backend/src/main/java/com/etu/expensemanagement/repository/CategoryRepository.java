package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.model.Category;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class CategoryRepository {

    private final JdbcClient jdbc;

    public CategoryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static Category map(ResultSet rs, int rowNum) throws SQLException {
        return new Category(
                rs.getInt("category_id"),
                rs.getString("name"));
    }

    /** Used by: GET /api/categories. */
    public List<Category> findAllOrderByName() {
        return jdbc.sql("""
                SELECT category_id, name
                FROM expense_management.category
                ORDER BY name
                """)
                .query(CategoryRepository::map)
                .list();
    }

    public boolean existsByNameIgnoreCase(String name) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM expense_management.category WHERE LOWER(name) = LOWER(:name)
                )
                """)
                .param("name", name)
                .query(Boolean.class)
                .single();
    }

    /** Inserts a new category and returns its generated category_id. */
    public int save(String name) {
        return jdbc.sql("""
                INSERT INTO expense_management.category (name)
                VALUES (:name)
                RETURNING category_id
                """)
                .param("name", name)
                .query(Integer.class)
                .single();
    }
}