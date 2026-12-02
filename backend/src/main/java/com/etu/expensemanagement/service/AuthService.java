package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.request.LoginRequest;
import com.etu.expensemanagement.dto.response.LoginResponse;
import com.etu.expensemanagement.exception.UnauthorizedException;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.repository.EmployeeRepository;
import com.etu.expensemanagement.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    private final EmployeeRepository employees;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    /** A valid hash of a random password, checked when the mail is unknown (see login). */
    private final String dummyHash;

    public AuthService(EmployeeRepository employees, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.employees = employees;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyHash = passwordEncoder.encode("not-a-real-password");
    }

    /**
     * Checks mail + password and returns a token. A wrong password and an unknown mail give the SAME
     * message, and BCrypt runs in both cases, so neither the text nor the response time reveals
     * which mails exist.
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Optional<Employee> found = employees.findByMailIgnoreCase(request.mail().trim());
        String storedHash = found.map(Employee::passwordHash).orElse(dummyHash);
        boolean passwordOk = passwordEncoder.matches(request.password(), storedHash);
        if (found.isEmpty() || !passwordOk) {
            throw new UnauthorizedException("Invalid email or password");
        }
        Employee e = found.get();
        return new LoginResponse(jwtService.issue(e.employeeId()), "Bearer", jwtService.getTtlSeconds(), e.employeeId());
    }
}