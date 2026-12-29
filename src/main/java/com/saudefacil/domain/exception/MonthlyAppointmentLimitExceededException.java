package com.saudefacil.domain.exception;

public class MonthlyAppointmentLimitExceededException extends DomainException {

    public MonthlyAppointmentLimitExceededException(int limit) {
        super("Limite de " + limit + " consultas por mês do plano atingido. "
                + "Novas consultas poderão ser criadas no próximo mês ou com upgrade de plano.");
    }
}
