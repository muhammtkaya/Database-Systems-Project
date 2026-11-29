package com.etu.expensemanagement.dto;

import com.etu.expensemanagement.dto.request.CreateEmployeeRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class CreateEmployeeRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static Set<String> invalidFields(CreateEmployeeRequest r) {
        return validator.validate(r).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void validRequest_hasNoViolations() {
        var req = new CreateEmployeeRequest(
                "Ali", "Yılmaz", 5, 105, 1, LocalDate.of(2026, 11, 1), "ali@sirket.com", "secret123");
        assertThat(validator.validate(req)).isEmpty();
    }

    @Test
    void invalidEmailAndShortPassword_areRejected() {
        var req = new CreateEmployeeRequest(
                "Ali", "Yılmaz", 5, null, 1, null, "not-an-email", "123");
        assertThat(invalidFields(req)).containsExactlyInAnyOrder("mail", "password");
    }

    @Test
    void missingRequiredFields_areRejected() {
        var req = new CreateEmployeeRequest(
                " ", "", null, null, null, null, "", "");
        assertThat(invalidFields(req))
                .containsExactlyInAnyOrder("firstName", "lastName", "departmentId", "roleId", "mail", "password");
    }
}