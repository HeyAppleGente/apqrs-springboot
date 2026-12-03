package com.apqrs.service;

import lombok.Getter;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Cálculo de plazos de atención (SLA) de las PQRS en días hábiles (lunes a viernes).
 * No descuenta festivos: es una aproximación razonable para un conjunto residencial.
 */
public final class PlazoUtil {

    private PlazoUtil() {
    }

    private static boolean esHabil(LocalDate f) {
        return f.getDayOfWeek() != DayOfWeek.SATURDAY && f.getDayOfWeek() != DayOfWeek.SUNDAY;
    }

    public static LocalDate sumarDiasHabiles(LocalDate inicio, int dias) {
        LocalDate fecha = inicio;
        int sumados = 0;
        while (sumados < dias) {
            fecha = fecha.plusDays(1);
            if (esHabil(fecha)) {
                sumados++;
            }
        }
        return fecha;
    }

    /** Días hábiles entre hoy y la fecha límite (negativo si ya venció). */
    public static int diasHabilesRestantes(LocalDate limite) {
        LocalDate hoy = LocalDate.now();
        if (limite.isEqual(hoy)) {
            return 0;
        }
        int signo = limite.isAfter(hoy) ? 1 : -1;
        LocalDate cursor = signo == 1 ? hoy : limite;
        LocalDate hasta = signo == 1 ? limite : hoy;
        int contados = 0;
        while (cursor.isBefore(hasta)) {
            cursor = cursor.plusDays(1);
            if (esHabil(cursor)) {
                contados++;
            }
        }
        return contados * signo;
    }

    public static EstadoPlazo calcularEstado(LocalDateTime fechaRegistro, int diasPlazo) {
        LocalDate limite = sumarDiasHabiles(fechaRegistro.toLocalDate(), diasPlazo);
        return new EstadoPlazo(limite, diasHabilesRestantes(limite), diasPlazo);
    }

    @Getter
    public static class EstadoPlazo {
        private final LocalDate fechaLimite;
        private final int diasRestantes;
        private final int diasPlazo;
        private final boolean vencida;
        private final boolean porVencer;

        EstadoPlazo(LocalDate fechaLimite, int diasRestantes, int diasPlazo) {
            this.fechaLimite = fechaLimite;
            this.diasRestantes = diasRestantes;
            this.diasPlazo = diasPlazo;
            this.vencida = diasRestantes < 0;
            this.porVencer = !vencida && diasRestantes <= 2;
        }

        public int getDiasAbs() {
            return Math.abs(diasRestantes);
        }
    }
}
