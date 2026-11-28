package com.etu.expensemanagement.util;

import com.etu.expensemanagement.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AmountConverterTest {

    @ParameterizedTest
    @CsvSource({
            "12505, 125.05",
            "12550, 125.50",
            "99, 0.99",
            "168357, 1683.57",
            "1000, 10.00",
            "0, 0.00"
    })
    void toAmount_convertsMinorUnitsToBigDecimal(int minorUnits, String expected) {
        BigDecimal result = AmountConverter.toAmount(minorUnits);
        assertThat(result).isEqualByComparingTo(expected);
        assertThat(result.scale()).isEqualTo(2);
    }

    @Test
    void toAmount_rejectsNegativeMinorUnits() {
        assertThatThrownBy(() -> AmountConverter.toAmount(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "125.50, 12550",
            "125.5, 12550",
            "125.05, 12505",
            "0.07, 7",
            "10, 1000",
            "10.00, 1000",
            "10.1000, 1010",
            "21474836.47, 2147483647"
    })
    void toMinorUnits_convertsAmount(String amount, int expectedMinorUnits) {
        assertThat(AmountConverter.toMinorUnits(new BigDecimal(amount))).isEqualTo(expectedMinorUnits);
    }

    @ParameterizedTest
    @CsvSource({ "0", "0.00", "-1", "-0.01", "10.001", "21474836.48" })
    void toMinorUnits_rejectsBadAmounts(String amount) {
        assertThatThrownBy(() -> AmountConverter.toMinorUnits(new BigDecimal(amount)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void toMinorUnits_rejectsNull() {
        assertThatThrownBy(() -> AmountConverter.toMinorUnits(null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void roundTrip_keepsTheAmount() {
        BigDecimal original = new BigDecimal("4321.09");
        int minorUnits = AmountConverter.toMinorUnits(original);
        assertThat(AmountConverter.toAmount(minorUnits)).isEqualByComparingTo(original);
    }
}