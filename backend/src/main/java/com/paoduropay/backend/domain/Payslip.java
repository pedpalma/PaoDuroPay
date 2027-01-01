package com.paoduropay.backend.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Objects;

public record Payslip(
        BigDecimal baseSalary,
        Duration overtime50,
        Duration overtime100,
        Duration lateness,
        BigDecimal advanceAmount,
        InssTable inssTable
) {
    private static final BigDecimal MONTHLY_HOURS = new BigDecimal("220");
    private static final BigDecimal MINUTES_PER_HOUR = new BigDecimal("60");
    private static final BigDecimal OVERTIME_50_MULTIPLIER = new BigDecimal("1.5");
    private static final BigDecimal OVERTIME_100_MULTIPLIER = new BigDecimal("2");

    public Payslip {
        Objects.requireNonNull(baseSalary, "O salário base não pode ser nulo.");
        Objects.requireNonNull(overtime50, "As horas extras de 50% não podem ser nulas.");
        Objects.requireNonNull(overtime100, "As horas extras de 100% não podem ser nulas.");
        Objects.requireNonNull(lateness, "Os atrasos não podem ser nulos.");
        Objects.requireNonNull(advanceAmount, "O adiantamento não pode ser nulo.");
        Objects.requireNonNull(inssTable, "A tabela do INSS não pode ser nula.");

        if (baseSalary.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O salário base deve ser positivo.");
        }
        if (overtime50.isNegative()) {
            throw new IllegalArgumentException("As horas extras de 50% não podem ser negativas.");
        }
        if (overtime100.isNegative()) {
            throw new IllegalArgumentException("As horas extras de 100% não podem ser negativas.");
        }
        if (lateness.isNegative()) {
            throw new IllegalArgumentException("Os atrasos não podem ser negativos.");
        }
        if (advanceAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("O adiantamento não pode ser negativo.");
        }
    }

    private BigDecimal amountFor(Duration duration, BigDecimal multiplier) {
        BigDecimal durationInMinutes = BigDecimal.valueOf(duration.toMinutes());

        BigDecimal numerator = baseSalary.multiply(durationInMinutes.multiply(multiplier));
        BigDecimal denominator = MONTHLY_HOURS.multiply(MINUTES_PER_HOUR);

        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal overtime50Pay() {
        return amountFor(overtime50, OVERTIME_50_MULTIPLIER);
    }

    public BigDecimal overtime100Pay() {
        return amountFor(overtime100, OVERTIME_100_MULTIPLIER);
    }

    public BigDecimal latenessDeduction() {
        return amountFor(lateness, BigDecimal.ONE);
    }

    public BigDecimal inssBase() {
        return baseSalary
                .add(overtime50Pay())
                .add(overtime100Pay())
                .subtract(latenessDeduction());
    }

    public BigDecimal inssDeduction() {
        return inssTable.calculateContribution(inssBase());
    }

    public BigDecimal netPay() {
        return inssBase()
                .subtract(inssDeduction())
                .subtract(advanceAmount);
    }
}
