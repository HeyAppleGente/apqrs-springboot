package com.apqrs.service;

import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class EmailServiceTest {

    @Test
    void sinUsuarioNiClaveNoIntentaEnviarYAvisaQueNoEstaConfigurado() {
        JavaMailSender sender = mock(JavaMailSender.class);
        EmailService servicio = new EmailService(sender, "", "", "", "", "");

        assertThat(servicio.estaConfigurado()).isFalse();
        assertThat(servicio.enviarCodigoVerificacion("ana@mail.com", "Ana", "123456"))
                .isEqualTo(EmailService.Resultado.NO_CONFIGURADO);
        verifyNoInteractions(sender);
    }

    @Test
    void conUsuarioYClaveSeConsideraConfigurado() {
        EmailService servicio = new EmailService(
                mock(JavaMailSender.class), "yo@gmail.com", "abcdefghijklmnop", "", "", "");
        assertThat(servicio.estaConfigurado()).isTrue();
    }
}
