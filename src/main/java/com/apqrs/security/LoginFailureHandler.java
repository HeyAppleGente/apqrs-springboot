package com.apqrs.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Decide a qué mensaje de error enviar al usuario cuando falla el login. */
@Component
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private final LoginAttemptService intentos;

    public LoginFailureHandler(LoginAttemptService intentos) {
        this.intentos = intentos;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String email = request.getParameter("email");
        String destino;
        if (email == null || email.isBlank()) {
            destino = "/login?error=vacio";
        } else if (exception instanceof DisabledException) {
            destino = "/login?error=pendiente";
        } else if (intentos.estaBloqueado(email)) {
            destino = "/login?error=bloqueado&min=" + intentos.minutosRestantes(email);
        } else {
            destino = "/login?error=credenciales";
        }
        response.sendRedirect(request.getContextPath() + destino);
    }
}
