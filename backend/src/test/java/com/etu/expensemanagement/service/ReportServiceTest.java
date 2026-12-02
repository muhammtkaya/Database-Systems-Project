package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.request.ReportQuery;
import com.etu.expensemanagement.dto.response.SpendingReportResponse;
import com.etu.expensemanagement.exception.BadRequestException;
import com.etu.expensemanagement.exception.ForbiddenException;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.model.ReportFilter;
import com.etu.expensemanagement.model.ReportScope;
import com.etu.expensemanagement.model.Role;
import com.etu.expensemanagement.repository.DepartmentRepository;
import com.etu.expensemanagement.repository.ReportRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportServiceTest {

    private final EmployeeService employeeService = mock(EmployeeService.class);
    private final ReportRepository reports = mock(ReportRepository.class);
    private final DepartmentRepository departments = mock(DepartmentRepository.class);
    private final ReportService service = new ReportService(employeeService, reports, departments);

    private static Employee employee(int id, int roleId, Integer departmentId) {
        return new Employee(id, "Test", "User", departmentId, null, roleId,
                LocalDate.of(2020, 1, 1), "t@x.com", "hash");
    }

    private static ReportQuery query(String granularity, String status, Integer departmentId) {
        return new ReportQuery(null, null, granularity, status, null, departmentId, null);
    }

    @Test
    void myReport_usesDefaults_andIsScopedToTheCaller() {
        when(employeeService.requireCurrentEmployee()).thenReturn(employee(7, Role.EMPLOYEE, 5));

        SpendingReportResponse r = service.getMyReport(query(null, null, null));

        assertThat(r.scope()).isEqualTo("ME");
        assertThat(r.granularity()).isEqualTo("month");
        assertThat(r.statuses()).containsExactly("APPROVED", "PAID");
        assertThat(r.byDepartment()).isEmpty();
        assertThat(r.byEmployee()).isEmpty();

        ArgumentCaptor<ReportFilter> captor = ArgumentCaptor.forClass(ReportFilter.class);
        verify(reports).timeSeries(captor.capture());
        assertThat(captor.getValue().scope()).isEqualTo(ReportScope.ME);
        assertThat(captor.getValue().employeeId()).isEqualTo(7);
        verify(reports, never()).byDepartment(any());
        verify(reports, never()).byEmployee(any());
    }

    @Test
    void unknownGranularity_isRejected() {
        when(employeeService.requireCurrentEmployee()).thenReturn(employee(7, Role.EMPLOYEE, 5));
        assertThatThrownBy(() -> service.getMyReport(query("hour", null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void unknownStatus_isRejected() {
        when(employeeService.requireCurrentEmployee()).thenReturn(employee(7, Role.EMPLOYEE, 5));
        assertThatThrownBy(() -> service.getMyReport(query(null, "FOO", null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void fromAfterTo_isRejected() {
        when(employeeService.requireCurrentEmployee()).thenReturn(employee(7, Role.EMPLOYEE, 5));
        ReportQuery q = new ReportQuery(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1), null, null, null, null, null);
        assertThatThrownBy(() -> service.getMyReport(q)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void departmentReport_outsideTheCallersSubtree_isForbidden() {
        when(employeeService.requireCurrentEmployee()).thenReturn(employee(8, Role.MANAGER, 5));
        when(departments.findSubtreeDepartmentIds(5)).thenReturn(List.of(5));

        assertThatThrownBy(() -> service.getDepartmentReport(query(null, null, 2)))
                .isInstanceOf(ForbiddenException.class);
        verify(reports, never()).timeSeries(any());
    }

    @Test
    void departmentReport_insideTheCallersSubtree_usesThatDepartmentAsRoot() {
        when(employeeService.requireCurrentEmployee()).thenReturn(employee(8, Role.MANAGER, 2));
        when(departments.findSubtreeDepartmentIds(2)).thenReturn(List.of(2, 5));

        SpendingReportResponse r = service.getDepartmentReport(query(null, null, 5));

        assertThat(r.scope()).isEqualTo("DEPARTMENT");
        assertThat(r.departmentId()).isEqualTo(5);
        ArgumentCaptor<ReportFilter> captor = ArgumentCaptor.forClass(ReportFilter.class);
        verify(reports).byDepartment(captor.capture());
        assertThat(captor.getValue().rootDepartmentId()).isEqualTo(5);
    }

    @Test
    void companyReport_requiresFinanceAdmin() {
        Employee me = employee(9, Role.MANAGER, 2);
        when(employeeService.requireCurrentEmployee()).thenReturn(me);
        doThrow(new ForbiddenException("no")).when(employeeService)
                .requireMinRole(eq(me), eq(Role.FINANCE_ADMIN), anyString());

        assertThatThrownBy(() -> service.getCompanyReport(query(null, null, null)))
                .isInstanceOf(ForbiddenException.class);
        verify(reports, never()).totalsByCurrency(any());
    }
}