package com.apqrs.service;

import com.apqrs.model.*;
import com.apqrs.repository.*;
import lombok.Getter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Calcula los números de los paneles de inicio (administrador y residente). */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final PqrsRepository pqrs;
    private final CitaRepository citas;
    private final UsuarioRepository usuarios;
    private final ApartamentoRepository apartamentos;

    public DashboardService(PqrsRepository pqrs, CitaRepository citas, UsuarioRepository usuarios,
                            ApartamentoRepository apartamentos) {
        this.pqrs = pqrs;
        this.citas = citas;
        this.usuarios = usuarios;
        this.apartamentos = apartamentos;
    }

    @Getter
    public static class Evento {
        private final LocalDateTime momento;
        private final String titulo, detalle, tipo; // tipo: pqrs | resuelta | cita | residente

        Evento(LocalDateTime momento, String titulo, String detalle, String tipo) {
            this.momento = momento;
            this.titulo = titulo;
            this.detalle = detalle;
            this.tipo = tipo;
        }
    }

    @Getter
    public static class PanelAdmin {
        int residentesActivos, pqrsPendientes, pqrsVencidas, citasHoy, porcentajeOcupacion;
        int pqrsSemanaActual, pqrsSemanaAnterior, citasMesActual, citasMesAnterior, tasaRespuesta;
        double promedioHoras;
        boolean hayTiempos;
        List<Evento> eventosRecientes = new ArrayList<>();

        /** Variación porcentual respecto al periodo anterior (null si no hay base de comparación). */
        public Integer getVariacionPqrs() {
            return variacion(pqrsSemanaActual, pqrsSemanaAnterior);
        }

        public Integer getVariacionCitas() {
            return variacion(citasMesActual, citasMesAnterior);
        }

        private Integer variacion(int actual, int anterior) {
            return anterior > 0 ? (int) Math.round((actual - anterior) * 100.0 / anterior) : null;
        }
    }

    public PanelAdmin panelAdmin() {
        PanelAdmin p = new PanelAdmin();
        List<Pqrs> todas = pqrs.findAllByOrderByFechaRegistroDesc();
        List<Cita> todasCitas = citas.findAllByOrderByFechaDescHoraDesc();
        List<Usuario> residentes = usuarios.findByRolIdRolOrderByNombreAscApellidoAsc(Rol.RESIDENTE);
        List<Usuario> activos = residentes.stream().filter(Usuario::isActivo).toList();
        LocalDate hoy = LocalDate.now();
        LocalDateTime ahora = LocalDateTime.now();

        p.residentesActivos = activos.size();
        long resueltas = 0, conTiempo = 0, sumaHoras = 0;
        for (Pqrs q : todas) {
            if (!q.isResuelta()) {
                p.pqrsPendientes++;
                if (q.getFechaRegistro() != null
                        && PlazoUtil.calcularEstado(q.getFechaRegistro(), q.getTipo().getDiasPlazo()).isVencida()) {
                    p.pqrsVencidas++;
                }
            } else {
                resueltas++;
                if (q.getFechaRegistro() != null && q.getFechaRespuesta() != null) {
                    long h = ChronoUnit.HOURS.between(q.getFechaRegistro(), q.getFechaRespuesta());
                    if (h >= 0) {
                        sumaHoras += h;
                        conTiempo++;
                    }
                }
            }
            if (q.getFechaRegistro() != null) {
                long dias = ChronoUnit.DAYS.between(q.getFechaRegistro(), ahora);
                if (dias >= 0 && dias < 7) p.pqrsSemanaActual++;
                else if (dias >= 7 && dias < 14) p.pqrsSemanaAnterior++;
            }
        }
        LocalDate mesPasado = hoy.minusMonths(1);
        for (Cita c : todasCitas) {
            if (c.getFecha().equals(hoy)) p.citasHoy++;
            if (!c.isConfirmada()) continue;
            if (c.getFecha().getMonth() == hoy.getMonth() && c.getFecha().getYear() == hoy.getYear()) p.citasMesActual++;
            else if (c.getFecha().getMonth() == mesPasado.getMonth() && c.getFecha().getYear() == mesPasado.getYear()) p.citasMesAnterior++;
        }
        Set<Integer> ocupados = new HashSet<>();
        activos.forEach(r -> ocupados.add(r.getApartamento().getIdApartamento()));
        long totalAptos = apartamentos.count();
        p.porcentajeOcupacion = totalAptos > 0 ? (int) Math.round(ocupados.size() * 100.0 / totalAptos) : 0;
        p.tasaRespuesta = todas.isEmpty() ? 0 : (int) Math.round(resueltas * 100.0 / todas.size());
        p.hayTiempos = conTiempo > 0;
        p.promedioHoras = conTiempo > 0 ? sumaHoras / (double) conTiempo : 0;

        // Línea de actividad reciente: PQRS + citas + residentes nuevos, ordenados por fecha.
        List<Evento> eventos = new ArrayList<>();
        for (Pqrs q : todas) {
            String detalle = q.getAsunto() + " · " + q.getUsuario().getNombreCompleto();
            eventos.add(q.isResuelta()
                    ? new Evento(q.getFechaRespuesta(), "PQRS resuelta", detalle, "resuelta")
                    : new Evento(q.getFechaRegistro(), "Nueva PQRS registrada", detalle, "pqrs"));
        }
        for (Cita c : todasCitas) {
            LocalDateTime momento = c.isConfirmada() && c.getFechaRespuesta() != null ? c.getFechaRespuesta() : c.getFechaCreacion();
            eventos.add(new Evento(momento, c.isConfirmada() ? "Cita gestionada" : "Nueva cita solicitada",
                    c.getUsuario().getNombreCompleto() + " · " + c.getFecha(), "cita"));
        }
        for (Usuario r : activos) {
            eventos.add(new Evento(r.getFechaRegistro(), "Nuevo residente registrado",
                    r.getNombreCompleto() + " · Apto " + r.getApartamento().getNumero(), "residente"));
        }
        eventos.removeIf(e -> e.getMomento() == null);
        eventos.sort(Comparator.comparing(Evento::getMomento).reversed());
        p.eventosRecientes = eventos.size() > 4 ? eventos.subList(0, 4) : eventos;
        return p;
    }

    // ------------------------------------------------------------------ residente

    @Getter
    public static class PanelResidente {
        String saludo, ubicacion;
        int totalPqrs, enProceso, resueltas, citasNuevas; // citasNuevas = citas canceladas por administración que el residente aún no ha visto
        List<Pqrs> recientes = new ArrayList<>();
        Cita proximaCita;

        public int getNotificaciones() {
            return enProceso + citasNuevas;
        }
    }

    public PanelResidente panelResidente(Usuario u) {
        PanelResidente p = new PanelResidente();
        int hora = LocalTime.now().getHour();
        p.saludo = hora < 12 ? "Buenos días" : hora < 19 ? "Buenas tardes" : "Buenas noches";
        p.ubicacion = u.getApartamento().getBloque().getNombre() + " · Apto " + u.getApartamento().getNumero();

        List<Pqrs> mias = pqrs.findByUsuarioIdUsuarioOrderByFechaRegistroDesc(u.getIdUsuario());
        p.totalPqrs = mias.size();
        p.resueltas = (int) mias.stream().filter(Pqrs::isResuelta).count();
        p.enProceso = p.totalPqrs - p.resueltas;
        p.recientes = mias.size() > 4 ? mias.subList(0, 4) : mias;

        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime mejor = null;
        for (Cita c : citas.findByUsuarioIdUsuarioOrderByFechaDescHoraDesc(u.getIdUsuario())) {
            if (!c.isNotificadaResidente()) p.citasNuevas++;
            LocalDateTime momento = LocalDateTime.of(c.getFecha(), c.getHora());
            if (!c.isCancelada() && !momento.isBefore(ahora) && (mejor == null || momento.isBefore(mejor))) {
                mejor = momento;
                p.proximaCita = c;
            }
        }
        return p;
    }
}
