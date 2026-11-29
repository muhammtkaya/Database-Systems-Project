package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.response.DepartmentResponse;
import com.etu.expensemanagement.model.Department;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.repository.DepartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepartmentService {

    private static final int FINANCE_ADMIN_ROLE = 4;

    private final DepartmentRepository departments;
    private final EmployeeService employeeService;

    public DepartmentService(DepartmentRepository departments, EmployeeService employeeService) {
        this.departments = departments;
        this.employeeService = employeeService;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listDepartments() {
        return departments.findAllOrderByName().stream()
                .map(DepartmentService::toResponse)
                .toList();
    }

    /** finance_admin sees every department; other users see their own + sub-departments. */
    @Transactional(readOnly = true)
    public List<DepartmentResponse> listMyScopeDepartments() {
        Employee me = employeeService.requireCurrentEmployee();
        List<Department> rows = (me.roleId() != null && me.roleId() == FINANCE_ADMIN_ROLE)
                ? departments.findAllOrderByName()
                : departments.findSubtreeDepartments(me.departmentId());
        return rows.stream()
                .map(DepartmentService::toResponse)
                .toList();
    }

    private static DepartmentResponse toResponse(Department d) {
        return new DepartmentResponse(d.departmentId(), d.name(), d.managerId(), d.superDepartmentId());
    }
}