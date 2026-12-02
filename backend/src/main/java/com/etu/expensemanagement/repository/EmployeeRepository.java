package com.etu.expensemanagement.repository;

import com.etu.expensemanagement.dto.response.EmployeeResponse;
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

    /**
     * Safety cap on a team/scope employee listing so one request can never return
     * the whole table.
     */
    private static final int TEAM_LIMIT = 500;

    private final JdbcClient jdbc;

    public EmployeeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Turns one result row into an Employee. getObject(..., Integer.class) returns
     * null for SQL NULL.
     */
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

    private static EmployeeResponse mapDirectory(ResultSet rs, int rowNum) throws SQLException {
        return new EmployeeResponse(
                rs.getInt("employee_id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getObject("department_id", Integer.class),
                rs.getString("department_name"),
                rs.getObject("super_id", Integer.class),
                rs.getInt("role_id"),
                rs.getString("role_name"),
                rs.getObject("start_date", LocalDate.class),
                rs.getString("mail"),
                rs.getBoolean("is_manager"));
    }

    /**
     * Used by: GET /api/employees/me (and every endpoint that must verify the
     * caller exists).
     */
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

    /**
     * All employees in the company. Used by finance_admin on GET
     * /api/employees/team.
     */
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

    /**
     * Employees belonging to any of the given departments (manager's recursive
     * subtree).
     */
    public List<Employee> findByDepartmentIds(List<Integer> departmentIds) {
        if (departmentIds == null || departmentIds.isEmpty()) {
            return List.of();
        }
        // Safety cap: a team list for a big department (or a finance_admin's
        // whole-company scope)
        // could be large, so bound the response instead of dumping every row.
        return jdbc.sql("""
                SELECT employee_id, first_name, last_name, department_id, super_id,
                       role_id, start_date, mail, password_hash
                FROM expense_management.employee
                WHERE department_id IN (:departmentIds)
                ORDER BY employee_id
                LIMIT :limit
                """)
                .param("departmentIds", departmentIds)
                .param("limit", TEAM_LIMIT)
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

    /** Used by: POST /api/auth/login. */
    public Optional<Employee> findByMailIgnoreCase(String mail) {
        return jdbc.sql("""
                SELECT employee_id, first_name, last_name, department_id, super_id,
                       role_id, start_date, mail, password_hash
                FROM expense_management.employee
                WHERE LOWER(mail) = LOWER(:mail)
                ORDER BY employee_id
                LIMIT 1
                """)
                .param("mail", mail)
                .query(EmployeeRepository::map)
                .optional();
    }

    public Optional<EmployeeResponse> findDirectoryById(int employeeId) {
        return jdbc.sql("""
                SELECT employee_id, first_name, last_name, department_id, department_name,
                       super_id, role_id, role_name, is_manager, start_date, mail
                FROM expense_management.v_employee_directory
                WHERE employee_id = :id
                """)
                .param("id", employeeId)
                .query(EmployeeRepository::mapDirectory)
                .optional();
    }

    public List<EmployeeResponse> findAllDirectoryOrderById() {
        return jdbc.sql("""
                SELECT employee_id, first_name, last_name, department_id, department_name,
                       super_id, role_id, role_name, is_manager, start_date, mail
                FROM expense_management.v_employee_directory
                ORDER BY employee_id
                LIMIT :limit
                """)
                .param("limit", TEAM_LIMIT)
                .query(EmployeeRepository::mapDirectory)
                .list();
    }

    public List<EmployeeResponse> findDirectoryByDepartmentIds(List<Integer> departmentIds) {
        if (departmentIds == null || departmentIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                SELECT employee_id, first_name, last_name, department_id, department_name,
                       super_id, role_id, role_name, is_manager, start_date, mail
                FROM expense_management.v_employee_directory
                WHERE department_id IN (:departmentIds)
                ORDER BY employee_id
                LIMIT :limit
                """)
                .param("departmentIds", departmentIds)
                .param("limit", TEAM_LIMIT)
                .query(EmployeeRepository::mapDirectory)
                .list();
    }
}