package com.apqrs.service;

import com.apqrs.model.Cita;
import com.apqrs.model.Pqrs;
import com.apqrs.model.Usuario;
import com.apqrs.repository.CitaRepository;
import com.apqrs.repository.PqrsRepository;
import lombok.Getter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Avisos de la campana del RESIDENTE.
 *
 * A diferencia de las notificaciones del administrador, estos avisos no se guardan en la base de datos:
 * se calculan en el momento a partir de las PQRS y citas del propio residente. Por eso desaparecen solos
 * cuando dejan de ser relevantes (la cita ya pasó, la respuesta tiene más de 7 días, etc.).
 */
@Service
@Transactional(readOnly = true)
public class AvisoResidenteService {

    private static final int DIAS_RESPUESTA_RECIENTE = 7;
    private static final int HORAS_CITA_PROXIMA = 48;
    private static final int MAXIMO_AVISOS = 8;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final PqrsRepository pqrs;
    private final CitaRepository citas;

    public AvisoResidenteService(PqrsRepository pqrs, CitaRepository citas) {
        this.pqrs = pqrs;
        this.citas = citas;
    }

    @Getter
    public static class Aviso {
        private final String titulo;
        private final String mensaje;
        private final String tipo;          // "cita" o "pqrs"
        private final LocalDateTime momento;
        private final String url;

        Aviso(String titulo, String mensaje, String tipo, LocalDateTime momento, String url) {
            this.titulo = titulo;
            this.mensaje = mensaje;
            this.tipo = tipo;
            this.momento = momento;
            this.url = url;
        }

        /** Clase CSS del icono de la campana. */
        public String getClaseIcono() {
            return "cita".equals(tipo) ? "type-cita" : "type-pqrs";
        }
    }

    public List<Aviso> avisosDe(Usuario residente) {
        LocalDateTime ahora = LocalDateTime.now();
        List<Aviso> lista = new ArrayList<>();

        for (Cita c : citas.findByUsuarioIdUsuarioOrderByFechaDescHoraDesc(residente.getIdUsuario())) {
            String cuando = c.getFecha() + " a las " + c.getHora().format(HORA);
            if (c.isCancelada() && !c.isNotificadaResidente()) {
                // administración canceló la cita y el residente aún no la ha visto
                lista.add(new Aviso("Cita cancelada por administración",
                        "Tu cita del " + cuando + " fue cancelada. Puedes agendar otro horario.",
                        "cita", c.getFechaRespuesta() != null ? c.getFechaRespuesta() : ahora, "/residente/citas"));
            } else if (!c.isCancelada() && c.isFutura()
                    && c.getFechaHora().isBefore(ahora.plusHours(HORAS_CITA_PROXIMA))) {
                lista.add(new Aviso("Tienes una cita próxima", "Tu cita es el " + cuando + ".",
                        "cita", ahora, "/residente/citas"));
            }
        }

        for (Pqrs p : pqrs.findByUsuarioIdUsuarioOrderByFechaRegistroDesc(residente.getIdUsuario())) {
            if (p.isResuelta() && p.getFechaRespuesta() != null
                    && p.getFechaRespuesta().isAfter(ahora.minusDays(DIAS_RESPUESTA_RECIENTE))) {
                lista.add(new Aviso("Tu PQRS fue respondida", p.getCodigo() + " · " + p.getAsunto(),
                        "pqrs", p.getFechaRespuesta(), "/residente/pqrs"));
            }
        }

        lista.sort(Comparator.comparing(Aviso::getMomento).reversed());
        return lista.size() > MAXIMO_AVISOS ? lista.subList(0, MAXIMO_AVISOS) : lista;
    }
}
