package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.response.CategoryResponse;
import com.etu.expensemanagement.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categories;

    public CategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        return categories.findAllOrderByName().stream()
                .map(c -> new CategoryResponse(c.categoryId(), c.name()))
                .toList();
    }
}