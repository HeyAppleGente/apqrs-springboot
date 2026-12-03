package com.apqrs.service;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Funciones de formato para usar en las plantillas: ${@fmt.tiempoRelativo(fecha)}
 * (el nombre del bean es "fmt").
 */
@Component("fmt")
public class Formatos {

    private static final Locale ES = new Locale("es", "CO");

    public String tiempoRelativo(LocalDateTime t) {
        if (t == null) {
            return "";
        }
        long min = ChronoUnit.MINUTES.between(t, LocalDateTime.now());
        if (min < 1) return "Hace instantes";
        if (min < 60) return "Hace " + min + " min";
        long horas = min / 60;
        if (horas < 24) return "Hace " + horas + (horas == 1 ? " hora" : " horas");
        long dias = horas / 24;
        return "Hace " + dias + (dias == 1 ? " día" : " días");
    }

    /** "Martes, 8 de noviembre 2026". */
    public String fechaLarga(LocalDate f) {
        String dia = f.getDayOfWeek().getDisplayName(TextStyle.FULL, ES);
        String mes = f.getMonth().getDisplayName(TextStyle.FULL, ES);
        return mayuscula(dia) + ", " + f.getDayOfMonth() + " de " + mes + " " + f.getYear();
    }

    public String nombreMes(java.time.YearMonth ym) {
        return mayuscula(ym.getMonth().getDisplayName(TextStyle.FULL, ES)) + " " + ym.getYear();
    }

    private String mayuscula(String s) {
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    /** Pluraliza: plural(3, "cita") -> "3 citas". */
    public String plural(long n, String singular) {
        return n + " " + singular + (n == 1 ? "" : "s");
    }
}
