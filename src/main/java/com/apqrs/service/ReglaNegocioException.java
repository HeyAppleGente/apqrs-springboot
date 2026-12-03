package com.apqrs.service;

/**
 * Se lanza cuando se viola una regla del negocio (hora ocupada, correo repetido...).
 * El mensaje está pensado para mostrarse tal cual al usuario.
 */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
