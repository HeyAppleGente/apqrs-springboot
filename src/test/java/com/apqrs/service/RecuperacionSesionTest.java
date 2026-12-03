package com.apqrs.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RecuperacionSesionTest {

    @Test
    void flujoCompletoCodigoCorrecto() {
        RecuperacionSesion s = new RecuperacionSesion(10);
        assertThat(s.paso()).isEqualTo(1);
        String codigo = s.iniciar(1, "Ana", "ana@mail.com");
        assertThat(codigo).hasSize(6);
        assertThat(s.paso()).isEqualTo(2);
        assertThat(s.verificar(codigo)).isTrue();
        assertThat(s.paso()).isEqualTo(3);
        assertThat(s.puedeCambiar()).isTrue();
    }

    @Test
    void tras5CodigosIncorrectosElProcesoSeInvalida() {
        RecuperacionSesion s = new RecuperacionSesion(10);
        s.iniciar(1, "Ana", "ana@mail.com");
        for (int i = 0; i < 5; i++) {
            assertThat(s.verificar("000000x")).isFalse();
        }
        assertThat(s.vigente()).isFalse();
    }
}
