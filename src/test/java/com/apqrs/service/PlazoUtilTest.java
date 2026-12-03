package com.apqrs.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PlazoUtilTest {

    @Test
    void sumarDiasHabilesSaltaLosFinesDeSemana() {
        LocalDate viernes = LocalDate.of(2026, 11, 6);           // viernes
        assertThat(PlazoUtil.sumarDiasHabiles(viernes, 1)).isEqualTo(LocalDate.of(2026, 11, 9)); // lunes
        assertThat(PlazoUtil.sumarDiasHabiles(viernes, 5)).isEqualTo(LocalDate.of(2026, 11, 13)); // viernes siguiente
    }

    @Test
    void unaFechaLimitePasadaEstaVencida() {
        LocalDate limite = LocalDate.now().minusDays(10);
        assertThat(PlazoUtil.diasHabilesRestantes(limite)).isNegative();
    }
}
