package com.etu.expensemanagement.controller;

import com.etu.expensemanagement.dto.request.ReportQuery;
import com.etu.expensemanagement.dto.response.SpendingReportResponse;
import com.etu.expensemanagement.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** The caller's own spending report. */
    @GetMapping("/me")
    public SpendingReportResponse me(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String granularity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer currencyId,
            @RequestParam(required = false) Integer vendorId) {
        return reportService.getMyReport(new ReportQuery(from, to, granularity, status, currencyId, null, vendorId));
    }

    /** A department (default: the caller's own) and its sub-departments. Manager or higher. */
    @GetMapping("/department")
    public SpendingReportResponse department(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String granularity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer currencyId,
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) Integer vendorId) {
        return reportService.getDepartmentReport(
                new ReportQuery(from, to, granularity, status, currencyId, departmentId, vendorId));
    }

    /** The whole company. finance_admin only. */
    @GetMapping("/company")
    public SpendingReportResponse company(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String granularity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer currencyId,
            @RequestParam(required = false) Integer vendorId) {
        return reportService.getCompanyReport(new ReportQuery(from, to, granularity, status, currencyId, null, vendorId));
    }
}