package com.apqrs.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LegacyPasswordEncoderTest {

    private final LegacyPasswordEncoder encoder = new LegacyPasswordEncoder();

    @Test
    void contrasenaNuevaSeGuardaConBcryptYCoincide() {
        String hash = encoder.encode("Clave123*");
        assertThat(hash).startsWith("$2");
        assertThat(encoder.matches("Clave123*", hash)).isTrue();
        assertThat(encoder.matches("otra", hash)).isFalse();
        assertThat(encoder.upgradeEncoding(hash)).isFalse();
    }

    @Test
    void contrasenaEnTextoPlanoSigueFuncionandoYSeMarcaParaMigrar() {
        assertThat(encoder.matches("Admin123*", "Admin123*")).isTrue();
        assertThat(encoder.matches("mala", "Admin123*")).isFalse();
        assertThat(encoder.upgradeEncoding("Admin123*")).isTrue();
    }

    @Test
    void valoresVaciosNuncaCoinciden() {
        assertThat(encoder.matches("", "")).isFalse();
        assertThat(encoder.matches("x", null)).isFalse();
    }
}
