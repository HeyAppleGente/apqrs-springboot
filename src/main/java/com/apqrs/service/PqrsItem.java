package com.apqrs.service;

import com.apqrs.entity.Cita;
import com.apqrs.entity.Pqrs;
import com.apqrs.entity.Seguimiento;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

/**
 * "View model": una PQRS junto con todo lo que la pantalla necesita mostrar
 * (citas relacionadas, historial, estado del plazo...). Se arma en PqrsService
 * con consultas masivas, para no consultar la BD una vez por cada fila.
 */
@Getter
public class PqrsItem {

    private final Pqrs pqrs;
    private final List<Cita> citas;
    private final List<Seguimiento> historial;
    private final PlazoUtil.EstadoPlazo plazo;      // null si ya está resuelta
    private final boolean tieneCitaActiva;
    private final int totalDelResidente;
    private final Boolean respondidaATiempo;        // null si sigue pendiente
    private final LocalDate limiteOriginal;         // null si no hay fechas

    PqrsItem(Pqrs pqrs, List<Cita> citas, List<Seguimiento> historial, PlazoUtil.EstadoPlazo plazo,
             boolean tieneCitaActiva, int totalDelResidente, Boolean respondidaATiempo, LocalDate limiteOriginal) {
        this.pqrs = pqrs;
        this.citas = citas;
        this.historial = historial;
        this.plazo = plazo;
        this.tieneCitaActiva = tieneCitaActiva;
        this.totalDelResidente = totalDelResidente;
        this.respondidaATiempo = respondidaATiempo;
        this.limiteOriginal = limiteOriginal;
    }

    /** na | normal | porvencer | vencida: se usa en filtros y colores. */
    public String getClasePlazo() {
        if (plazo == null) return "na";
        return plazo.isVencida() ? "vencida" : plazo.isPorVencer() ? "porvencer" : "normal";
    }

    /** Sufijo de la clase CSS "plazo-xxx" (usa guiones). */
    public String getClasePlazoCss() {
        return "porvencer".equals(getClasePlazo()) ? "por-vencer" : getClasePlazo();
    }

    public String getClaseBannerPlazo() {
        if (plazo == null) return "";
        return plazo.isVencida() ? "plazo-vencida" : plazo.isPorVencer() ? "plazo-por-vencer" : "plazo-a-tiempo";
    }

    public String getTextoPlazoCorto() {
        if (plazo == null) return "";
        return plazo.isVencida() ? "Vencida hace " + plazo.getDiasAbs() + "d" : "Vence en " + plazo.getDiasRestantes() + "d";
    }
}
