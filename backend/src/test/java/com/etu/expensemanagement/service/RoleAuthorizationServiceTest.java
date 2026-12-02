package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.request.CreateCategoryRequest;
import com.etu.expensemanagement.dto.request.CreateEmployeeRequest;
import com.etu.expensemanagement.dto.request.DecisionRequest;
import com.etu.expensemanagement.dto.response.CategoryResponse;
import com.etu.expensemanagement.dto.response.EmployeeResponse;
import com.etu.expensemanagement.exception.ConflictException;
import com.etu.expensemanagement.exception.ForbiddenException;
import com.etu.expensemanagement.model.Department;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.model.Expense;
import com.etu.expensemanagement.model.Role;
import com.etu.expensemanagement.repository.CategoryRepository;
import com.etu.expensemanagement.repository.DepartmentRepository;
import com.etu.expensemanagement.repository.EmployeeRepository;
import com.etu.expensemanagement.repository.ExpenseApprovalRepository;
import com.etu.expensemanagement.repository.ExpenseRepository;
import com.etu.expensemanagement.repository.RoleRepository;
import com.etu.expensemanagement.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleAuthorizationServiceTest {

    @Mock
    CurrentUser currentUser;
    @Mock
    EmployeeRepository employeeRepository;
    @Mock
    DepartmentRepository departmentRepository;
    @Mock
    RoleRepository roleRepository;
    @Mock
    CategoryRepository categoryRepository;
    @Mock
    ExpenseRepository expenseRepository;
    @Mock
    ExpenseApprovalRepository approvalRepository;
    @Mock
    PasswordEncoder passwordEncoder;

    EmployeeService employeeService;
    CategoryService categoryService;
    ExpenseService expenseService;

    private static final Employee FINANCE_ADMIN = new Employee(
            101, "Ahmet", "Yılmaz", 1, null, Role.FINANCE_ADMIN,
            LocalDate.of(2020, 1, 15), "ahmet@sirket.com", "hash");
    private static final Employee DEPT_ADMIN = new Employee(
            102, "Ayşe", "Kaya", 2, 101, Role.ADMIN,
            LocalDate.of(2020, 6, 10), "ayse@sirket.com", "hash");
    private static final Employee MANAGER = new Employee(
            105, "Mehmet", "Demir", 5, 102, Role.MANAGER,
            LocalDate.of(2021, 5, 1), "mehmet@sirket.com", "hash");
    private static final Employee STAFF = new Employee(
            109, "Emre", "Arslan", 5, 105, Role.EMPLOYEE,
            LocalDate.of(2022, 4, 22), "emre@sirket.com", "hash");

    @BeforeEach
    void setUp() {
        employeeService = new EmployeeService(currentUser, employeeRepository, departmentRepository, roleRepository,
                passwordEncoder);
        categoryService = new CategoryService(categoryRepository, employeeService);
        expenseService = new ExpenseService(employeeService, expenseRepository, approvalRepository,
                departmentRepository);
    }

    private void actAs(Employee employee) {
        when(currentUser.employeeId()).thenReturn(employee.employeeId().longValue());
        when(employeeRepository.findById(employee.employeeId())).thenReturn(Optional.of(employee));
    }

    @Test
    void createEmployee_byManager_isForbidden() {
        actAs(MANAGER);
        var req = new CreateEmployeeRequest("Ali", "Veli", 5, Role.EMPLOYEE, null, "ali@sirket.com", "secret123");

        assertThatThrownBy(() -> employeeService.createEmployee(req))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createEmployee_byAdminOutsideDepartmentScope_isForbidden() {
        actAs(DEPT_ADMIN);
        when(departmentRepository.findById(3)).thenReturn(Optional.of(new Department(3, "Finans", 103, 1)));
        when(departmentRepository.findSubtreeDepartmentIds(2)).thenReturn(List.of(2, 5));

        var req = new CreateEmployeeRequest("Ali", "Veli", 3, Role.EMPLOYEE, null, "ali@sirket.com", "secret123");

        assertThatThrownBy(() -> employeeService.createEmployee(req))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("department");
    }

    @Test
    void createEmployee_byAdminAssigningFinanceAdminRole_isForbidden() {
        actAs(DEPT_ADMIN);
        when(departmentRepository.findById(5)).thenReturn(Optional.of(new Department(5, "Yazılım", 105, 2)));
        when(departmentRepository.findSubtreeDepartmentIds(2)).thenReturn(List.of(2, 5));

        var req = new CreateEmployeeRequest("Ali", "Veli", 5, Role.FINANCE_ADMIN, null, "ali@sirket.com",
                "secret123");

        assertThatThrownBy(() -> employeeService.createEmployee(req))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("higher");
    }

    @Test
    void createEmployee_byAdminInSubDepartment_succeedsAndNormalizesMail() {
        actAs(DEPT_ADMIN);
        var dept5 = new Department(5, "Yazılım Geliştirme", 105, 2);
        var empRole = new Role(Role.EMPLOYEE, "employee", "desc");
        var created = new EmployeeResponse(121, "Ali", "Veli", 5, "Yazılım Geliştirme", 105,
                Role.EMPLOYEE, "employee", LocalDate.of(2026, 11, 29), "ali.veli@sirket.com", false);

        when(departmentRepository.findById(5)).thenReturn(Optional.of(dept5));
        when(departmentRepository.findSubtreeDepartmentIds(2)).thenReturn(List.of(2, 5));
        when(roleRepository.findById(Role.EMPLOYEE)).thenReturn(Optional.of(empRole));
        when(employeeRepository.existsByMailIgnoreCase("ali.veli@sirket.com")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenReturn(121);
        when(employeeRepository.findDirectoryById(121)).thenReturn(Optional.of(created));

        var req = new CreateEmployeeRequest(" Ali ", " Veli ", 5, Role.EMPLOYEE,
                LocalDate.of(2026, 11, 29), "  ALI.VELI@sirket.com ", "secret123");

        EmployeeResponse res = employeeService.createEmployee(req);

        assertThat(res.id()).isEqualTo(121);
        assertThat(res.mail()).isEqualTo("ali.veli@sirket.com");
        assertThat(res.roleName()).isEqualTo("employee");
        assertThat(res.manager()).isFalse();

        // super_id is derived from the target department's manager, not from the request
        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        assertThat(captor.getValue().superId()).isEqualTo(105);
    }

    @Test
    void createEmployee_duplicateEmail_throwsConflict() {
        actAs(FINANCE_ADMIN);
        when(departmentRepository.findById(5)).thenReturn(Optional.of(new Department(5, "Yazılım", 105, 2)));
        when(roleRepository.findById(Role.EMPLOYEE))
                .thenReturn(Optional.of(new Role(Role.EMPLOYEE, "employee", "desc")));
        when(employeeRepository.existsByMailIgnoreCase("emre@sirket.com")).thenReturn(true);

        var req = new CreateEmployeeRequest("Emre", "Yeni", 5, Role.EMPLOYEE, null, "EMRE@sirket.com",
                "secret123");

        assertThatThrownBy(() -> employeeService.createEmployee(req))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void listTeamEmployees_byStaff_isForbidden() {
        actAs(STAFF);

        assertThatThrownBy(() -> employeeService.listTeamEmployees())
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createCategory_byAdmin_isForbidden() {
        actAs(DEPT_ADMIN);

        assertThatThrownBy(() -> categoryService.createCategory(new CreateCategoryRequest("Seyahat")))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createCategory_byFinanceAdmin_duplicateThrowsConflict() {
        actAs(FINANCE_ADMIN);
        when(categoryRepository.existsByNameIgnoreCase("Ulaşım")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.createCategory(new CreateCategoryRequest("  Ulaşım  ")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void createCategory_byFinanceAdmin_succeeds() {
        actAs(FINANCE_ADMIN);
        when(categoryRepository.existsByNameIgnoreCase("Danışmanlık")).thenReturn(false);
        when(categoryRepository.save("Danışmanlık")).thenReturn(9);

        CategoryResponse res = categoryService.createCategory(new CreateCategoryRequest("  Danışmanlık  "));

        assertThat(res).isEqualTo(new CategoryResponse(9, "Danışmanlık"));
        verify(categoryRepository).save("Danışmanlık");
    }

    @Test
    void approveExpense_byManagerOutsideDepartmentScope_isForbidden() {
        actAs(MANAGER); // dept 5
        Expense dept3Expense = new Expense(6, 115, 3, 3, 7, 1, OffsetDateTime.now(), 75050, Expense.PENDING);
        when(expenseRepository.findById(6)).thenReturn(Optional.of(dept3Expense));
        when(departmentRepository.findSubtreeDepartmentIds(5)).thenReturn(List.of(5));

        assertThatThrownBy(() -> expenseService.approveExpense(6, new DecisionRequest("ok")))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("department scope");
    }
}