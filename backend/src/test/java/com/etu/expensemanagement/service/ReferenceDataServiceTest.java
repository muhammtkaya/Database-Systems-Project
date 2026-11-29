package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.response.CategoryResponse;
import com.etu.expensemanagement.dto.response.CurrencyResponse;
import com.etu.expensemanagement.dto.response.DepartmentResponse;
import com.etu.expensemanagement.model.Category;
import com.etu.expensemanagement.model.Currency;
import com.etu.expensemanagement.model.Department;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.repository.CategoryRepository;
import com.etu.expensemanagement.repository.CurrencyRepository;
import com.etu.expensemanagement.repository.DepartmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReferenceDataServiceTest {

    @Mock
    CategoryRepository categoryRepository;
    @Mock
    CurrencyRepository currencyRepository;
    @Mock
    DepartmentRepository departmentRepository;
    @Mock
    EmployeeService employeeService;

    CategoryService categoryService;
    CurrencyService currencyService;
    DepartmentService departmentService;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(categoryRepository, employeeService);
        currencyService = new CurrencyService(currencyRepository);
        departmentService = new DepartmentService(departmentRepository, employeeService);
    }

    @Test
    void listCategories_mapsAllRows() {
        when(categoryRepository.findAllOrderByName()).thenReturn(List.of(
                new Category(2, "Ulaşım"),
                new Category(1, "Yiyecek & İçecek")));

        List<CategoryResponse> result = categoryService.listCategories();

        assertThat(result).containsExactly(
                new CategoryResponse(2, "Ulaşım"),
                new CategoryResponse(1, "Yiyecek & İçecek"));
    }

    @Test
    void listCurrencies_mapsAllRows() {
        when(currencyRepository.findAllOrderById()).thenReturn(List.of(
                new Currency(1, "Türk Lirası", "Kuruş"),
                new Currency(2, "Amerikan Doları", "Sent")));

        List<CurrencyResponse> result = currencyService.listCurrencies();

        assertThat(result).containsExactly(
                new CurrencyResponse(1, "Türk Lirası", "Kuruş"),
                new CurrencyResponse(2, "Amerikan Doları", "Sent"));
    }

    @Test
    void listDepartments_mapsAllRows() {
        when(departmentRepository.findAllOrderByName()).thenReturn(List.of(
                new Department(2, "Bilgi Teknolojileri", 102, 1),
                new Department(1, "Genel Müdürlük", 101, null)));

        List<DepartmentResponse> result = departmentService.listDepartments();

        assertThat(result).containsExactly(
                new DepartmentResponse(2, "Bilgi Teknolojileri", 102, 1),
                new DepartmentResponse(1, "Genel Müdürlük", 101, null));
    }

    @Test
    void listMyScopeDepartments_forFinanceAdmin_returnsAllDepartments() {
        Employee financeAdmin = new Employee(101, "Ahmet", "Yılmaz", 1, null, 4,
                LocalDate.of(2020, 1, 15), "ahmet@sirket.com", "hash");
        when(employeeService.requireCurrentEmployee()).thenReturn(financeAdmin);
        when(departmentRepository.findAllOrderByName()).thenReturn(List.of(
                new Department(1, "Genel Müdürlük", 101, null),
                new Department(2, "Bilgi Teknolojileri", 102, 1)));

        List<DepartmentResponse> result = departmentService.listMyScopeDepartments();

        assertThat(result).hasSize(2);
        verify(departmentRepository).findAllOrderByName();
        verify(departmentRepository, never()).findSubtreeDepartments(1);
    }

    @Test
    void listMyScopeDepartments_forDepartmentAdmin_returnsOnlySubtree() {
        Employee deptAdmin = new Employee(102, "Ayşe", "Kaya", 2, 101, 3,
                LocalDate.of(2020, 6, 10), "ayse@sirket.com", "hash");
        when(employeeService.requireCurrentEmployee()).thenReturn(deptAdmin);
        when(departmentRepository.findSubtreeDepartments(2)).thenReturn(List.of(
                new Department(2, "Bilgi Teknolojileri", 102, 1),
                new Department(5, "Yazılım Geliştirme", 105, 2)));

        List<DepartmentResponse> result = departmentService.listMyScopeDepartments();

        assertThat(result).extracting(DepartmentResponse::id).containsExactly(2, 5);
        verify(departmentRepository).findSubtreeDepartments(2);
        verify(departmentRepository, never()).findAllOrderByName();
    }
}