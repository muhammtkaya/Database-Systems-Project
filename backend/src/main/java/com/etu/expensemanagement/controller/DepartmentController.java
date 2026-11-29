package com.etu.expensemanagement.controller;

import com.etu.expensemanagement.dto.response.DepartmentResponse;
import com.etu.expensemanagement.service.DepartmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    public List<DepartmentResponse> list() {
        return departmentService.listDepartments();
    }

    /** Departments within the caller's recursive scope (useful for manager/admin dropdowns). */
    @GetMapping("/my-scope")
    public List<DepartmentResponse> myScope() {
        return departmentService.listMyScopeDepartments();
    }
}