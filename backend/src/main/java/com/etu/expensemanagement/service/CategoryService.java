package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.request.CreateCategoryRequest;
import com.etu.expensemanagement.dto.response.CategoryResponse;
import com.etu.expensemanagement.exception.ConflictException;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.model.Role;
import com.etu.expensemanagement.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final EmployeeService employeeService;

    public CategoryService(CategoryRepository categories, EmployeeService employeeService) {
        this.categories = categories;
        this.employeeService = employeeService;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        return categories.findAllOrderByName().stream()
                .map(c -> new CategoryResponse(c.categoryId(), c.name()))
                .toList();
    }

    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        Employee me = employeeService.requireCurrentEmployee();
        employeeService.requireMinRole(me, Role.FINANCE_ADMIN, "Only finance admins can add categories");

        String trimmed = request.name().trim();
        if (categories.existsByNameIgnoreCase(trimmed)) {
            throw new ConflictException("Category already exists: " + trimmed);
        }

        int id = categories.save(trimmed);
        return new CategoryResponse(id, trimmed);
    }
}