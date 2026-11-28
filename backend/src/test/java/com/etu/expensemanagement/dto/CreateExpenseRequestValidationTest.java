package com.etu.expensemanagement.dto;

import com.etu.expensemanagement.dto.request.CreateExpenseRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class CreateExpenseRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static CreateExpenseRequest request(Integer vendorId, Integer categoryId, Integer currencyId,
                                                String amount, LocalDate date) {
        return new CreateExpenseRequest(
                vendorId, categoryId, currencyId, amount == null ? null : new BigDecimal(amount), date);
    }

    /** A request that should pass every constraint, used as the baseline for the field tests. */
    private static CreateExpenseRequest valid() {
        return request(2, 3, 1, "125.50", LocalDate.now().minusDays(1));
    }

    private static Set<String> invalidFields(CreateExpenseRequest r) {
        return validator.validate(r).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void validRequest_hasNoViolations() {
        assertThat(validator.validate(valid())).isEmpty();
    }

    @Test
    void missingVendor_isRejected() {
        assertThat(invalidFields(request(null, 3, 1, "10", LocalDate.now()))).containsExactly("vendorId");
    }

    @Test
    void missingCategory_isRejected() {
        assertThat(invalidFields(request(1, null, 1, "10", LocalDate.now()))).containsExactly("categoryId");
    }

    @Test
    void missingCurrency_isRejected() {
        assertThat(invalidFields(request(1, 3, null, "10", LocalDate.now()))).containsExactly("currencyId");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-5", "-0.01"})
    void zeroOrNegativeAmount_isRejected(String amount) {
        assertThat(invalidFields(request(1, 3, 1, amount, LocalDate.now()))).containsExactly("amount");
    }

    @Test
    void tooManyDecimals_isRejected() {
        assertThat(invalidFields(request(1, 3, 1, "10.123", LocalDate.now()))).containsExactly("amount");
    }

    @Test
    void tooManyIntegerDigits_isRejected() {
        assertThat(invalidFields(request(1, 3, 1, "1234567890", LocalDate.now()))).containsExactly("amount");
    }

    @Test
    void missingAmount_isRejected() {
        assertThat(invalidFields(request(1, 3, 1, null, LocalDate.now()))).containsExactly("amount");
    }

    @Test
    void futureDate_isRejected() {
        assertThat(invalidFields(request(1, 3, 1, "10", LocalDate.now().plusDays(1)))).containsExactly("expenseDate");
    }

    @Test
    void missingDate_isRejected() {
        assertThat(invalidFields(request(1, 3, 1, "10", null))).containsExactly("expenseDate");
    }
}
