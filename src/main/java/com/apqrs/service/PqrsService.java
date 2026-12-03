package com.apqrs.service;

import com.apqrs.entity.*;
import com.apqrs.repository.*;
import com.apqrs.web.form.PqrsForm;
import lombok.Getter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class PqrsService {

    private final PqrsRepository pqrs;
    private final TipoPqrsRepository tipos;
    private final CitaRepository citas;
    private final SeguimientoRepository seguimientos;
    private final NotificacionService notificaciones;

    public PqrsService(PqrsRepository pqrs, TipoPqrsRepository tipos, CitaRepository citas,
                       SeguimientoRepository seguimientos, NotificacionService notificaciones) {
        this.pqrs = pqrs;
        this.tipos = tipos;
        this.citas = citas;
        this.seguimientos = seguimientos;
        this.notificaciones = notificaciones;
    }

    @Transactional(readOnly = true)
    public List<TipoPqrs> tipos() {
        return tipos.findAllByOrderByIdTipoPqrsAsc();
    }

    // ------------------------------------------------------------------ acciones

    public Pqrs radicar(Usuario autor, PqrsForm form) {
        TipoPqrs tipo = tipos.findById(form.getTipoPqrs())
                .orElseThrow(() -> new ReglaNegocioException("Selecciona un tipo de PQRS válido."));
        LocalDateTime ahora = LocalDateTime.now();
        Pqrs p = new Pqrs();
        p.setAsunto(form.getAsunto().trim());
        p.setDescripcion(form.getDescripcion().trim());
        p.setRespuesta("");
        p.setFechaRegistro(ahora);
        p.setFechaRespuesta(ahora);
        p.setTipo(tipo);
        p.setUsuario(autor);
        p = pqrs.save(p);

        notificaciones.crearParaAdmin("Nueva PQRS",
                autor.getNombreCompleto() + " ha registrado una nueva solicitud: \"" + p.getAsunto() + "\".",
                TipoNotificacion.PQRS, null, p);
        return p;
    }

    public void responder(Integer idPqrs, String respuesta) {
        if (respuesta == null || respuesta.isBlank()) {
            throw new ReglaNegocioException("La respuesta no puede estar vacía.");
        }
        if (respuesta.trim().length() > 500) {
            throw new ReglaNegocioException("La respuesta puede tener máximo 500 caracteres.");
        }
        Pqrs p = pqrs.findById(idPqrs).orElseThrow(() -> new ReglaNegocioException("PQRS no válida."));
        p.setRespuesta(respuesta.trim());
        p.setFechaRespuesta(LocalDateTime.now());
    }

    public void guardarPlazos(Map<Integer, Integer> diasPorTipo) {
        for (TipoPqrs t : tipos.findAll()) {
            Integer dias = diasPorTipo.get(t.getIdTipoPqrs());
            if (dias != null && dias > 0 && dias <= 90) {
                t.setDiasPlazo(dias);
            }
        }
    }

    // ------------------------------------------------------------------ consultas para las pantallas

    @Transactional(readOnly = true)
    public Pqrs obtener(Integer id) {
        return pqrs.findById(id).orElseThrow(() -> new ReglaNegocioException("La PQRS no existe."));
    }

    @Transactional(readOnly = true)
    public List<Pqrs> listarPorUsuario(Integer idUsuario) {
        return pqrs.findByUsuarioIdUsuarioOrderByFechaRegistroDesc(idUsuario);
    }

    @Transactional(readOnly = true)
    public List<PqrsItem> itemsDelResidente(Integer idUsuario) {
        return armar(listarPorUsuario(idUsuario));
    }

    @Getter
    public static class VistaAdmin {
        private final List<PqrsItem> items;
        private final int total, pendientes, resueltasMes, vencidas;

        VistaAdmin(List<PqrsItem> items, int total, int pendientes, int resueltasMes, int vencidas) {
            this.items = items;
            this.total = total;
            this.pendientes = pendientes;
            this.resueltasMes = resueltasMes;
            this.vencidas = vencidas;
        }
    }

    @Transactional(readOnly = true)
    public VistaAdmin vistaAdmin() {
        List<PqrsItem> items = armar(pqrs.findAllByOrderByFechaRegistroDesc());
        LocalDate hoy = LocalDate.now();
        int pendientes = 0, resueltasMes = 0, vencidas = 0;
        for (PqrsItem it : items) {
            Pqrs p = it.getPqrs();
            if (!p.isResuelta()) {
                pendientes++;
                if (it.getPlazo() != null && it.getPlazo().isVencida()) {
                    vencidas++;
                }
            } else if (p.getFechaRespuesta() != null
                    && p.getFechaRespuesta().getMonth() == hoy.getMonth()
                    && p.getFechaRespuesta().getYear() == hoy.getYear()) {
                resueltasMes++;
            }
        }
        return new VistaAdmin(items, items.size(), pendientes, resueltasMes, vencidas);
    }

    /**
     * Arma los PqrsItem con SOLO 2 consultas extra (citas y seguimientos), sin importar cuántas PQRS haya.
     * Evita el clásico problema "N+1" (una consulta por fila).
     */
    private List<PqrsItem> armar(List<Pqrs> lista) {
        Map<Integer, List<Cita>> citasPorPqrs = citas.findByPqrsIsNotNullOrderByFechaAscHoraAsc().stream()
                .collect(Collectors.groupingBy(c -> c.getPqrs().getIdPqrs()));
        Map<Integer, List<Seguimiento>> historialPorPqrs = seguimientos.findAllByOrderByFechaRegistroAsc().stream()
                .filter(s -> s.getPqrs() != null)
                .collect(Collectors.groupingBy(s -> s.getPqrs().getIdPqrs()));
        Map<Integer, Long> conteo = pqrs.findAll().stream()
                .collect(Collectors.groupingBy(p -> p.getUsuario().getIdUsuario(), Collectors.counting()));

        List<PqrsItem> items = new ArrayList<>();
        for (Pqrs p : lista) {
            List<Cita> cs = citasPorPqrs.getOrDefault(p.getIdPqrs(), List.of());
            List<Seguimiento> hs = historialPorPqrs.getOrDefault(p.getIdPqrs(), List.of());
            boolean activa = cs.stream().anyMatch(c -> !c.isCancelada());
            int dias = p.getTipo() != null ? p.getTipo().getDiasPlazo() : 15;

            PlazoUtil.EstadoPlazo plazo = null;
            Boolean aTiempo = null;
            LocalDate limiteOriginal = null;
            if (p.getFechaRegistro() != null) {
                if (!p.isResuelta()) {
                    plazo = PlazoUtil.calcularEstado(p.getFechaRegistro(), dias);
                } else if (p.getFechaRespuesta() != null) {
                    limiteOriginal = PlazoUtil.sumarDiasHabiles(p.getFechaRegistro().toLocalDate(), dias);
                    aTiempo = !p.getFechaRespuesta().toLocalDate().isAfter(limiteOriginal);
                }
            }
            items.add(new PqrsItem(p, cs, hs, plazo, activa,
                    conteo.getOrDefault(p.getUsuario().getIdUsuario(), 1L).intValue(), aTiempo, limiteOriginal));
        }
        return items;
    }
}
