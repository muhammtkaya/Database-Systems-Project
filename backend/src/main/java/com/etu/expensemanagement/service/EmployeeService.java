package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.request.CreateEmployeeRequest;
import com.etu.expensemanagement.dto.response.EmployeeResponse;
import com.etu.expensemanagement.exception.BadRequestException;
import com.etu.expensemanagement.exception.ConflictException;
import com.etu.expensemanagement.exception.ForbiddenException;
import com.etu.expensemanagement.exception.NotFoundException;
import com.etu.expensemanagement.exception.UnauthorizedException;
import com.etu.expensemanagement.model.Department;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.model.Role;
import com.etu.expensemanagement.repository.DepartmentRepository;
import com.etu.expensemanagement.repository.EmployeeRepository;
import com.etu.expensemanagement.repository.RoleRepository;
import com.etu.expensemanagement.security.CurrentUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class EmployeeService {

    private final CurrentUser currentUser;
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;

    public EmployeeService(CurrentUser currentUser, EmployeeRepository employees, DepartmentRepository departments,
            RoleRepository roles, PasswordEncoder passwordEncoder) {
        this.currentUser = currentUser;
        this.employees = employees;
        this.departments = departments;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * The employee behind the current request. The dev header only CLAIMS an id,
     * so we verify here that such an employee really exists.
     */
    @Transactional(readOnly = true)
    public Employee requireCurrentEmployee() {
        Long claimed = currentUser.employeeId();
        if (claimed > Integer.MAX_VALUE) {
            throw new UnauthorizedException("Unknown employee");
        }
        return employees.findById(claimed.intValue())
                .orElseThrow(() -> new UnauthorizedException("Unknown employee"));
    }

    public void requireMinRole(Employee employee, int minRoleId, String message) {
        if (employee.roleId() == null || employee.roleId() < minRoleId) {
            throw new ForbiddenException(message);
        }
    }

    public boolean isFinanceAdmin(Employee employee) {
        return employee.roleId() != null && employee.roleId() == Role.FINANCE_ADMIN;
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getCurrentEmployee() {
        Employee me = requireCurrentEmployee();
        return employees.findDirectoryById(me.employeeId())
                .orElseThrow(() -> new UnauthorizedException("Unknown employee"));
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> listTeamEmployees() {
        Employee me = requireCurrentEmployee();
        requireMinRole(me, Role.MANAGER, "Only managers can view team employees");

        return isFinanceAdmin(me)
                ? employees.findAllDirectoryOrderById()
                : employees.findDirectoryByDepartmentIds(departments.findSubtreeDepartmentIds(me.departmentId()));
    }

    /**
     * Creates a new employee.
     * - admin (role_id = 3): only inside own/sub-departments, cannot assign role
     * higher than admin.
     * - finance_admin (role_id = 4): any department and any valid role.
     */
    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        Employee me = requireCurrentEmployee();
        requireMinRole(me, Role.ADMIN, "Only admins can add new employees");

        Department targetDept = departments.findById(request.departmentId())
                .orElseThrow(() -> new NotFoundException("Department " + request.departmentId() + " not found"));

        if (!isFinanceAdmin(me)) {
            List<Integer> allowedDepts = departments.findSubtreeDepartmentIds(me.departmentId());
            if (!allowedDepts.contains(targetDept.departmentId())) {
                throw new ForbiddenException("You can only add employees to your own department or sub-departments");
            }
            if (request.roleId() > me.roleId()) {
                throw new ForbiddenException("You cannot assign a role higher than your own");
            }
        }

        Role targetRole = roles.findById(request.roleId())
                .orElseThrow(() -> new BadRequestException("Unknown roleId: " + request.roleId()));

        // A department has exactly one manager (department.manager_id). If it already has one, a new
        // manager cannot be added to it; the existing manager must first be moved or demoted.
        if (targetRole.roleId() == Role.MANAGER && targetDept.managerId() != null) {
            throw new ConflictException(
                    "Department " + targetDept.departmentId() + " already has a manager; a new manager cannot be added");
        }

        // The supervisor is not entered by hand: a new employee reports to their department's manager
        // (department.manager_id). A manager-less department's first employee simply has no supervisor.
        Integer superId = targetDept.managerId();

        String normalizedMail = request.mail().trim().toLowerCase(Locale.ROOT);
        if (employees.existsByMailIgnoreCase(normalizedMail)) {
            throw new ConflictException("An employee with this email already exists");
        }

        LocalDate startDate = request.startDate() != null ? request.startDate() : LocalDate.now();
        Employee toSave = new Employee(
                null,
                request.firstName().trim(),
                request.lastName().trim(),
                targetDept.departmentId(),
                superId,
                targetRole.roleId(),
                startDate,
                normalizedMail,
                passwordEncoder.encode(request.password()));

        int newId = employees.save(toSave);

        return employees.findDirectoryById(newId)
                .orElseThrow(() -> new IllegalStateException("Employee " + newId + " vanished right after insert"));
    }

    private EmployeeResponse toResponse(Employee e) {
        String departmentName = e.departmentId() == null ? null
                : departments.findById(e.departmentId()).map(Department::name).orElse(null);
        String roleName = e.roleId() == null ? null
                : roles.findById(e.roleId()).map(Role::name).orElse(null);
        boolean manager = e.roleId() != null && e.roleId() >= Role.MANAGER;
        return new EmployeeResponse(
                e.employeeId(),
                e.firstName(),
                e.lastName(),
                e.departmentId(),
                departmentName,
                e.superId(),
                e.roleId(),
                roleName,
                e.startDate(),
                e.mail(),
                manager);
    }
}