package com.etu.expensemanagement.controller;

import com.etu.expensemanagement.dto.request.CreateEmployeeRequest;
import com.etu.expensemanagement.dto.response.EmployeeResponse;
import com.etu.expensemanagement.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    /** "Who am I?" - the employee identified for this request */
    @GetMapping("/me")
    public EmployeeResponse me() {
        return employeeService.getCurrentEmployee();
    }

    /** Employees in the caller's recursive department scope (manager+). */
    @GetMapping("/team")
    public List<EmployeeResponse> team() {
        return employeeService.listTeamEmployees();
    }

    /** Adds a new employee (admin for own/sub-departments, finance_admin for any department). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse create(@Valid @RequestBody CreateEmployeeRequest request) {
        return employeeService.createEmployee(request);
    }
}