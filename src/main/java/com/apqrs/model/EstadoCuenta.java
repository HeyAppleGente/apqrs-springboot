package com.apqrs.model;

/** Estado de acceso a la cuenta del residente. */
public enum EstadoCuenta {
    PENDIENTE("Pendiente de aprobación"),
    ACTIVO("Activa"),
    RECHAZADO("Solicitud rechazada");

    private final String etiqueta;

    EstadoCuenta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
