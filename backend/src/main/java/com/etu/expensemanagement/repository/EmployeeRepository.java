package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.model.Employee;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class EmployeeRepository {

    private final JdbcClient jdbc;

    public EmployeeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Turns one result row into an Employee. getObject(..., Integer.class) returns null for SQL NULL. */
    private static Employee map(ResultSet rs, int rowNum) throws SQLException {
        return new Employee(
                rs.getInt("employee_id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getObject("department_id", Integer.class),
                rs.getObject("super_id", Integer.class),
                rs.getInt("role_id"),
                rs.getObject("start_date", LocalDate.class),
                rs.getString("mail"),
                rs.getString("password_hash"));
    }

    /** Used by: GET /api/employees/me (and every endpoint that must verify the caller exists). */
    public Optional<Employee> findById(int employeeId) {
        return jdbc.sql("""
                SELECT employee_id, first_name, last_name, department_id, super_id,
                       role_id, start_date, mail, password_hash
                FROM expense_management.employee
                WHERE employee_id = :id
                """)
                .param("id", employeeId)
                .query(EmployeeRepository::map)
                .optional();
    }

    /** All employees in the company. Used by finance_admin on GET /api/employees/team. */
    public List<Employee> findAllOrderById() {
        return jdbc.sql("""
                SELECT employee_id, first_name, last_name, department_id, super_id,
                       role_id, start_date, mail, password_hash
                FROM expense_management.employee
                ORDER BY employee_id
                """)
                .query(EmployeeRepository::map)
                .list();
    }

    /** Employees belonging to any of the given departments (manager's recursive subtree). */
    public List<Employee> findByDepartmentIds(List<Integer> departmentIds) {
        if (departmentIds == null || departmentIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                SELECT employee_id, first_name, last_name, department_id, super_id,
                       role_id, start_date, mail, password_hash
                FROM expense_management.employee
                WHERE department_id IN (:departmentIds)
                ORDER BY employee_id
                """)
                .param("departmentIds", departmentIds)
                .query(EmployeeRepository::map)
                .list();
    }

    /** Direct reports of a supervisor. */
    public List<Employee> findBySuperId(int superId) {
        return jdbc.sql("""
                SELECT employee_id, first_name, last_name, department_id, super_id,
                       role_id, start_date, mail, password_hash
                FROM expense_management.employee
                WHERE super_id = :superId
                ORDER BY employee_id
                """)
                .param("superId", superId)
                .query(EmployeeRepository::map)
                .list();
    }

    /** Checks whether an employee has at least one direct report. */
    public boolean existsBySuperId(int superId) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM expense_management.employee WHERE super_id = :id
                )
                """)
                .param("id", superId)
                .query(Boolean.class)
                .single();
    }

    public boolean existsByMailIgnoreCase(String mail) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM expense_management.employee WHERE LOWER(mail) = LOWER(:mail)
                )
                """)
                .param("mail", mail)
                .query(Boolean.class)
                .single();
    }

    /** Inserts a new employee and returns the generated employee_id. */
    public int save(Employee employee) {
        return jdbc.sql("""
                INSERT INTO expense_management.employee
                    (first_name, last_name, department_id, super_id, role_id, start_date, mail, password_hash)
                VALUES (:firstName, :lastName, :departmentId, :superId, :roleId, :startDate, :mail, :passwordHash)
                RETURNING employee_id
                """)
                .param("firstName", employee.firstName())
                .param("lastName", employee.lastName())
                .param("departmentId", employee.departmentId())
                .param("superId", employee.superId())
                .param("roleId", employee.roleId())
                .param("startDate", employee.startDate())
                .param("mail", employee.mail())
                .param("passwordHash", employee.passwordHash())
                .query(Integer.class)
                .single();
    }
}