package com.apqrs.security;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/** Spring Security publica "eventos" en cada login; aquí los usamos para contar fallos. */
@Component
public class LoginEventsListener {

    private final LoginAttemptService intentos;

    public LoginEventsListener(LoginAttemptService intentos) {
        this.intentos = intentos;
    }

    @EventListener
    public void alFallar(AuthenticationFailureBadCredentialsEvent evento) {
        intentos.registrarFallo(evento.getAuthentication().getName());
    }

    @EventListener
    public void alIngresar(AuthenticationSuccessEvent evento) {
        intentos.limpiar(evento.getAuthentication().getName());
    }
}
