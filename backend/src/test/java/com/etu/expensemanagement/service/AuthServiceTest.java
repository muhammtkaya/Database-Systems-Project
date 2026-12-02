package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.request.LoginRequest;
import com.etu.expensemanagement.dto.response.LoginResponse;
import com.etu.expensemanagement.exception.UnauthorizedException;
import com.etu.expensemanagement.model.Employee;
import com.etu.expensemanagement.repository.EmployeeRepository;
import com.etu.expensemanagement.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final EmployeeRepository employees = mock(EmployeeRepository.class);
    private final JwtService jwt = new JwtService("unit-test-secret-unit-test-secret-1234", 60);
    private final AuthService service = new AuthService(employees, encoder, jwt);

    private static Employee employee(String passwordHash) {
        return new Employee(109, "Emre", "Arslan", 5, 105, 1, LocalDate.of(2022, 4, 22), "emre@x.com", passwordHash);
    }

    @Test
    void correctPassword_returnsATokenForThatEmployee() {
        when(employees.findByMailIgnoreCase("emre@x.com"))
                .thenReturn(Optional.of(employee(encoder.encode("secret123"))));

        LoginResponse r = service.login(new LoginRequest("emre@x.com", "secret123"));

        assertThat(r.employeeId()).isEqualTo(109);
        assertThat(r.tokenType()).isEqualTo("Bearer");
        assertThat(jwt.parseEmployeeId(r.token())).isEqualTo(109L);
    }

    @Test
    void wrongPassword_isUnauthorized() {
        when(employees.findByMailIgnoreCase("emre@x.com"))
                .thenReturn(Optional.of(employee(encoder.encode("secret123"))));

        assertThatThrownBy(() -> service.login(new LoginRequest("emre@x.com", "wrong")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void unknownMail_givesTheSameMessage() {
        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@x.com", "whatever")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void passwordStoredAsPlainText_isNotAccepted() {
        when(employees.findByMailIgnoreCase("emre@x.com")).thenReturn(Optional.of(employee("secret123")));

        assertThatThrownBy(() -> service.login(new LoginRequest("emre@x.com", "secret123")))
                .isInstanceOf(UnauthorizedException.class);
    }
}