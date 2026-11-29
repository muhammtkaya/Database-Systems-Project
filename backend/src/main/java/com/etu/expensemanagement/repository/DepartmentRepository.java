package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.model.Department;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class DepartmentRepository {

    private final JdbcClient jdbc;

    public DepartmentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static Department map(ResultSet rs, int rowNum) throws SQLException {
        return new Department(
                rs.getInt("department_id"),
                rs.getString("name"),
                rs.getObject("manager_id", Integer.class),
                rs.getObject("super_department_id", Integer.class));
    }

    /** Used by: GET /api/employees/me (to show the department name). */
    public Optional<Department> findById(int departmentId) {
        return jdbc.sql("""
                SELECT department_id, name, manager_id, super_department_id
                FROM expense_management.department
                WHERE department_id = :id
                """)
                .param("id", departmentId)
                .query(DepartmentRepository::map)
                .optional();
    }

    /** Used by: GET /api/departments. */
    public List<Department> findAllOrderByName() {
        return jdbc.sql("""
                SELECT department_id, name, manager_id, super_department_id
                FROM expense_management.department
                ORDER BY name
                """)
                .query(DepartmentRepository::map)
                .list();
    }

    /** Returns the given department and all of its descendant departments recursively. */
    public List<Integer> findSubtreeDepartmentIds(int rootDepartmentId) {
        return jdbc.sql("""
                WITH RECURSIVE dept_tree AS (
                    SELECT department_id
                    FROM expense_management.department
                    WHERE department_id = :rootId
                    UNION ALL
                    SELECT d.department_id
                    FROM expense_management.department d
                    JOIN dept_tree dt ON d.super_department_id = dt.department_id
                )
                SELECT department_id
                FROM dept_tree
                ORDER BY department_id
                """)
                .param("rootId", rootDepartmentId)
                .query(Integer.class)
                .list();
    }

    /** Returns full Department rows for the given department and all of its sub-departments. */
    public List<Department> findSubtreeDepartments(int rootDepartmentId) {
        return jdbc.sql("""
                WITH RECURSIVE dept_tree AS (
                    SELECT department_id, name, manager_id, super_department_id
                    FROM expense_management.department
                    WHERE department_id = :rootId
                    UNION ALL
                    SELECT d.department_id, d.name, d.manager_id, d.super_department_id
                    FROM expense_management.department d
                    JOIN dept_tree dt ON d.super_department_id = dt.department_id
                )
                SELECT department_id, name, manager_id, super_department_id
                FROM dept_tree
                ORDER BY name
                """)
                .param("rootId", rootDepartmentId)
                .query(DepartmentRepository::map)
                .list();
    }
}