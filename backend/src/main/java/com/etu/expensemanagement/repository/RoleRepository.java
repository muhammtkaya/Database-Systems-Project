package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.model.Role;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class RoleRepository {

    private final JdbcClient jdbc;

    public RoleRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static Role map(ResultSet rs, int rowNum) throws SQLException {
        return new Role(
                rs.getInt("role_id"),
                rs.getString("name"),
                rs.getString("description"));
    }

    public Optional<Role> findById(int roleId) {
        return jdbc.sql("""
                SELECT role_id, name, description
                FROM expense_management.role
                WHERE role_id = :id
                """)
                .param("id", roleId)
                .query(RoleRepository::map)
                .optional();
    }

    public List<Role> findAllOrderById() {
        return jdbc.sql("""
                SELECT role_id, name, description
                FROM expense_management.role
                ORDER BY role_id
                """)
                .query(RoleRepository::map)
                .list();
    }
}