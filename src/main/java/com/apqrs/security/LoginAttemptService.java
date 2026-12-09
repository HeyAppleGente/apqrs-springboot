package com.apqrs.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Protección contra fuerza bruta: tras N fallos seguidos con un mismo correo,
 * ese correo se bloquea por unos minutos. Equivale a tu antigua LoginAttemptTracker,
 * pero ahora es un @Service de Spring configurable desde application.properties.
 */
@Service
public class LoginAttemptService {

    private static class Registro {
        final AtomicInteger intentos = new AtomicInteger();
        volatile long bloqueadoHasta = 0;
    }

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();
    private final int maxIntentos;
    private final long bloqueoMs;

    public LoginAttemptService(@Value("${app.login.max-intentos:5}") int maxIntentos,
                               @Value("${app.login.bloqueo-minutos:15}") int bloqueoMinutos) {
        this.maxIntentos = maxIntentos;
        this.bloqueoMs = bloqueoMinutos * 60_000L;
    }

    private String clave(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase();
    }

    public boolean estaBloqueado(String correo) {
        Registro r = registros.get(clave(correo));
        return r != null && System.currentTimeMillis() < r.bloqueadoHasta;
    }

    public int minutosRestantes(String correo) {
        Registro r = registros.get(clave(correo));
        if (r == null) {
            return 0;
        }
        long faltan = r.bloqueadoHasta - System.currentTimeMillis();
        return faltan <= 0 ? 0 : (int) Math.ceil(faltan / 60000.0);
    }

    public void registrarFallo(String correo) {
        Registro r = registros.computeIfAbsent(clave(correo), k -> new Registro());
        // Si el bloqueo anterior ya venció, se empieza de cero.
        if (r.bloqueadoHasta != 0 && System.currentTimeMillis() >= r.bloqueadoHasta) {
            r.intentos.set(0);
            r.bloqueadoHasta = 0;
        }
        if (r.intentos.incrementAndGet() >= maxIntentos) {
            r.bloqueadoHasta = System.currentTimeMillis() + bloqueoMs;
        }
    }

    public void limpiar(String correo) {
        registros.remove(clave(correo));
    }
}
