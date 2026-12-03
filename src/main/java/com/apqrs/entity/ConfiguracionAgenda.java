package com.apqrs.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalTime;

/** Horario de atención para citas. Hay un único registro (id = 1). */
@Entity
@Table(name = "ConfiguracionAgenda")
@Getter @Setter
public class ConfiguracionAgenda {

    public static final int ID_UNICO = 1;
    public static final String[] NOMBRES_DIAS =
            {"", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};

    @Id
    @Column(name = "id_configuracion")
    private Integer id = ID_UNICO;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio = LocalTime.of(8, 0);

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin = LocalTime.of(17, 0);

    @Column(name = "duracion_slot_minutos", nullable = false)
    private Integer duracionSlotMinutos = 30;

    /** Días laborales como texto: "1,2,3,4,5,6" (1 = lunes ... 7 = domingo). */
    @Column(name = "dias_laborales", nullable = false, length = 20)
    private String diasLaborales = "1,2,3,4,5,6";

    public boolean esDiaLaboral(int diaSemanaIso) {
        for (String d : diasLaborales.split(",")) {
            if (d.trim().equals(String.valueOf(diaSemanaIso))) {
                return true;
            }
        }
        return false;
    }

    public String getDiasLaboralesTexto() {
        StringBuilder sb = new StringBuilder();
        for (int d = 1; d <= 7; d++) {
            if (esDiaLaboral(d)) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(NOMBRES_DIAS[d]);
            }
        }
        return sb.toString();
    }
}
