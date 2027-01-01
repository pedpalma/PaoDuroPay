package com.paoduropay.backend.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayslipTest {

    @Test
    void rejectsNullBaseSalary() {
        assertThatThrownBy(() -> new Payslip(
                null,
                Duration.ZERO,
                Duration.ZERO,
                Duration.ZERO,
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        ))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("O salário base não pode ser nulo.");
    }

    @Test
    void rejectsNullOvertime50() {
        assertThatThrownBy(() -> new Payslip(
                new BigDecimal("3000.00"),
                null,
                Duration.ZERO,
                Duration.ZERO,
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        ))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("As horas extras de 50% não podem ser nulas.");
    }

    @Test
    void rejectsNullOvertime100() {
        assertThatThrownBy(() -> new Payslip(
                new BigDecimal("3000.00"),
                Duration.ZERO,
                null,
                Duration.ZERO,
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        ))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("As horas extras de 100% não podem ser nulas.");
    }

    @Test
    void rejectsNullLateness() {
        assertThatThrownBy(() -> new Payslip(
                new BigDecimal("3000.00"),
                Duration.ZERO,
                Duration.ZERO,
                null,
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        ))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Os atrasos não podem ser nulos.");
    }

    @Test
    void rejectsNullAdvanceAmount() {
        assertThatThrownBy(() -> new Payslip(
                new BigDecimal("3000.00"),
                Duration.ZERO,
                Duration.ZERO,
                Duration.ZERO,
                null,
                InssTable.TABLE_2026
        ))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("O adiantamento não pode ser nulo.");
    }

    @Test
    void rejectsNullInssTable() {
        assertThatThrownBy(() -> new Payslip(
                new BigDecimal("3000.00"),
                Duration.ZERO,
                Duration.ZERO,
                Duration.ZERO,
                new BigDecimal("500.00"),
                null
        ))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("A tabela do INSS não pode ser nula.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1.00"})
    void rejectsNonPositiveBaseSalary(String salary) {
        assertThatThrownBy(() -> new Payslip(
                new BigDecimal(salary),
                Duration.ZERO,
                Duration.ZERO,
                Duration.ZERO,
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("O salário base deve ser positivo.");
    }

    @Test
    void rejectsNegativeOvertime50() {
        assertThatThrownBy(() -> new Payslip(
                new BigDecimal("3000.00"),
                Duration.ofHours(-1),
                Duration.ZERO,
                Duration.ZERO,
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("As horas extras de 50% não podem ser negativas.");
    }

    @Test
    void rejectsNegativeOvertime100() {
        assertThatThrownBy(() -> new Payslip(
                new BigDecimal("3000.00"),
                Duration.ZERO,
                Duration.ofHours(-1),
                Duration.ZERO,
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("As horas extras de 100% não podem ser negativas.");
    }

    @Test
    void rejectsNegativeLateness() {
        assertThatThrownBy(() -> new Payslip(
                new BigDecimal("3000.00"),
                Duration.ZERO,
                Duration.ZERO,
                Duration.ofHours(-1),
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Os atrasos não podem ser negativos.");
    }

    @Test
    void rejectsNegativeAdvanceAmount() {
        assertThatThrownBy(() -> new Payslip(
                new BigDecimal("3000.00"),
                Duration.ZERO,
                Duration.ZERO,
                Duration.ZERO,
                new BigDecimal("-100.00"),
                InssTable.TABLE_2026
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("O adiantamento não pode ser negativo.");
    }

    @ParameterizedTest
    @CsvSource({
            "2200.00, PT1H, 15.00",
            "2200.00, PT30M, 7.50",
            "3000.00, PT10H, 204.55",
            "3000.00, PT1M, 0.34"
    })
    void calculatesOvertime50Pay(BigDecimal salary, Duration duration, BigDecimal expected) {
        // Arrange
        Payslip payslip = new Payslip(
                salary,
                duration,
                Duration.ZERO,
                Duration.ZERO,
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        );

        // Act
        BigDecimal result = payslip.overtime50Pay();

        // Assert
        assertThat(result).isEqualByComparingTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "2200.00, PT1H, 20.00",
            "3000.00, PT4H, 109.09"
    })
    void calculatesOvertime100Pay(BigDecimal salary, Duration duration, BigDecimal expected) {
        // Arrange
        Payslip payslip = new Payslip(
                salary,
                Duration.ZERO,
                duration,
                Duration.ZERO,
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        );

        // Act
        BigDecimal result = payslip.overtime100Pay();

        // Assert
        assertThat(result).isEqualByComparingTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "2200.00, PT1H, 10.00",
            "3000.00, PT1H30M, 20.45"
    })
    void calculatesLatenessDeduction(BigDecimal salary, Duration duration, BigDecimal expected) {
        // Arrange
        Payslip payslip = new Payslip(
                salary,
                Duration.ZERO,
                Duration.ZERO,
                duration,
                new BigDecimal("500.00"),
                InssTable.TABLE_2026
        );

        // Act
        BigDecimal result = payslip.latenessDeduction();

        // Assert
        assertThat(result).isEqualByComparingTo(expected);
    }

    @Test
    void calculatesCompletePayslipWithOvertimeAndDeductions() {
        Payslip payslip = new Payslip(
                new BigDecimal("3000.00"),
                Duration.ofHours(10),
                Duration.ofHours(4),
                Duration.ofHours(1).plusMinutes(30),
                new BigDecimal("1200.00"),
                InssTable.TABLE_2026
        );

        assertThat(payslip.inssBase()).isEqualByComparingTo("3293.19");
        assertThat(payslip.inssDeduction()).isEqualByComparingTo("283.78");
        assertThat(payslip.netPay()).isEqualByComparingTo("1809.41");
    }

    @Test
    void calculatesCompletePayslipWithoutOvertimeOrDeductions() {
        Payslip payslip = new Payslip(
                new BigDecimal("3000.00"),
                Duration.ZERO,
                Duration.ZERO,
                Duration.ZERO,
                BigDecimal.ZERO,
                InssTable.TABLE_2026
        );

        assertThat(payslip.inssBase()).isEqualByComparingTo("3000.00");
        assertThat(payslip.inssDeduction()).isEqualByComparingTo("248.60");
        assertThat(payslip.netPay()).isEqualByComparingTo("2751.40");
    }
}
