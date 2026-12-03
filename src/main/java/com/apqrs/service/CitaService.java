package com.apqrs.service;

import com.apqrs.entity.*;
import com.apqrs.repository.*;
import lombok.Getter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Agenda de citas.
 *
 * FLUJO: el ADMINISTRADOR define su disponibilidad (días, horario y duración del cupo, ver
 * ConfiguracionAgenda) y el RESIDENTE agenda, reprograma o cancela sus propias citas dentro de
 * los cupos libres. El administrador solo consulta la agenda, marca asistencia y, si hace falta,
 * cancela una cita (el residente recibe el aviso en su panel).
 *
 * Cada cambio deja huella en Seguimiento y avisa a administración mediante una notificación.
 */
@Service
@Transactional
public class CitaService {

    /** Máximo de días hacia el futuro en los que un residente puede agendar. */
    public static final int MAX_DIAS_ANTICIPACION = 60;

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final CitaRepository citas;
    private final ConfiguracionAgendaRepository configuracion;
    private final TipoCitaRepository tiposCita;
    private final PqrsRepository pqrs;
    private final SeguimientoRepository seguimientos;
    private final NotificacionService notificaciones;

    public CitaService(CitaRepository citas, ConfiguracionAgendaRepository configuracion, TipoCitaRepository tiposCita,
                       PqrsRepository pqrs, SeguimientoRepository seguimientos, NotificacionService notificaciones) {
        this.citas = citas;
        this.configuracion = configuracion;
        this.tiposCita = tiposCita;
        this.pqrs = pqrs;
        this.seguimientos = seguimientos;
        this.notificaciones = notificaciones;
    }

    // ================================================================== disponibilidad (la define el administrador)

    public ConfiguracionAgenda configuracion() {
        return configuracion.findById(ConfiguracionAgenda.ID_UNICO)
                .orElseGet(() -> configuracion.save(new ConfiguracionAgenda()));
    }

    public void guardarDisponibilidad(LocalTime inicio, LocalTime fin, int duracion, String[] dias) {
        if (!fin.isAfter(inicio)) {
            throw new ReglaNegocioException("La hora de fin debe ser posterior a la de inicio.");
        }
        if (duracion < 10 || duracion > 180) {
            throw new ReglaNegocioException("La duración del cupo no es válida.");
        }
        ConfiguracionAgenda c = configuracion();
        c.setHoraInicio(inicio);
        c.setHoraFin(fin);
        c.setDuracionSlotMinutos(duracion);
        c.setDiasLaborales(dias != null && dias.length > 0 ? String.join(",", dias) : "1,2,3,4,5,6");
        configuracion.save(c);
    }

    /** Todas las horas posibles de un día según la configuración (08:00, 08:30, ...). */
    public List<LocalTime> generarSlots() {
        ConfiguracionAgenda c = configuracion();
        List<LocalTime> slots = new ArrayList<>();
        LocalTime actual = c.getHoraInicio();
        while (actual.isBefore(c.getHoraFin())) {
            slots.add(actual);
            actual = actual.plusMinutes(c.getDuracionSlotMinutos());
        }
        return slots;
    }

    @Transactional(readOnly = true)
    public boolean esDiaAgendable(LocalDate fecha) {
        LocalDate hoy = LocalDate.now();
        return !fecha.isBefore(hoy)
                && !fecha.isAfter(hoy.plusDays(MAX_DIAS_ANTICIPACION))
                && configuracion().esDiaLaboral(fecha.getDayOfWeek().getValue());
    }

    /** Horas ya ocupadas ese día (las canceladas liberan su horario). La cita que se edita cuenta como libre. */
    @Transactional(readOnly = true)
    public List<LocalTime> horasOcupadas(LocalDate fecha, Cita citaQueSeEdita) {
        List<LocalTime> ocupadas = new ArrayList<>(citas.horasOcupadas(fecha));
        if (citaQueSeEdita != null && fecha.equals(citaQueSeEdita.getFecha())) {
            ocupadas.remove(citaQueSeEdita.getHora());
        }
        return ocupadas;
    }

    /** Cupos que el residente realmente puede tomar: libres y, si es hoy, que no hayan pasado ya. */
    @Transactional(readOnly = true)
    public List<LocalTime> slotsLibres(LocalDate fecha, Cita citaQueSeEdita) {
        if (!esDiaAgendable(fecha)) {
            return List.of();
        }
        List<LocalTime> ocupadas = horasOcupadas(fecha, citaQueSeEdita);
        LocalDateTime limite = LocalDateTime.now();
        return generarSlots().stream()
                .filter(h -> !ocupadas.contains(h))
                .filter(h -> LocalDateTime.of(fecha, h).isAfter(limite))
                .collect(Collectors.toList());
    }

    /**
     * Para pintar el calendario del residente: día del mes -> cupos libres.
     * Un día que NO aparece en el mapa no está disponible (pasado, no laboral o muy lejano).
     * Un día con valor 0 es laboral pero ya está lleno.
     */
    @Transactional(readOnly = true)
    public Map<Integer, Integer> cuposLibresPorDia(YearMonth mes) {
        List<LocalTime> slots = generarSlots();
        Map<LocalDate, Set<LocalTime>> ocupadasPorDia = new HashMap<>();
        for (Cita c : citas.findByFechaBetweenAndCanceladaFalse(mes.atDay(1), mes.atEndOfMonth())) {
            ocupadasPorDia.computeIfAbsent(c.getFecha(), k -> new HashSet<>()).add(c.getHora());
        }
        LocalDateTime ahora = LocalDateTime.now();
        Map<Integer, Integer> mapa = new HashMap<>();
        for (int dia = 1; dia <= mes.lengthOfMonth(); dia++) {
            LocalDate fecha = mes.atDay(dia);
            if (!esDiaAgendable(fecha)) {
                continue;
            }
            Set<LocalTime> ocupadas = ocupadasPorDia.getOrDefault(fecha, Set.of());
            int libres = (int) slots.stream()
                    .filter(h -> !ocupadas.contains(h))
                    .filter(h -> LocalDateTime.of(fecha, h).isAfter(ahora))
                    .count();
            mapa.put(dia, libres);
        }
        return mapa;
    }

    // ================================================================== acciones del RESIDENTE

    public Cita agendar(Usuario residente, LocalDate fecha, LocalTime hora, Integer idTipoCita,
                        String observaciones, Integer idPqrs) {
        Pqrs origen = pqrsPropia(residente, idPqrs);
        validarObservaciones(observaciones);
        validarCupo(fecha, hora, null);
        if (citas.existsByUsuarioIdUsuarioAndFechaAndCanceladaFalse(residente.getIdUsuario(), fecha)) {
            throw new ReglaNegocioException("Ya tienes una cita agendada ese día. Elige otro día o reprograma la que tienes.");
        }

        LocalDateTime ahora = LocalDateTime.now();
        Cita c = new Cita();
        c.setFecha(fecha);
        c.setHora(hora);
        c.setObservaciones(observaciones.trim());
        c.setRespuesta("Cita confirmada automáticamente según la disponibilidad de administración.");
        c.setFechaCreacion(ahora);
        c.setFechaRespuesta(ahora);
        c.setUsuario(residente);
        c.setTipoCita(tipo(idTipoCita));
        c.setPqrs(origen);
        c.setNotificadaResidente(true); // la agendó él mismo: no necesita aviso
        c = guardar(c);

        seguimiento(c, residente, origen != null
                ? "El residente agendó una cita para tratar su PQRS \"" + origen.getAsunto() + "\"."
                : "El residente agendó una cita.");
        notificaciones.crearParaAdmin("Cita agendada",
                residente.getNombreCompleto() + " agendó una cita para el " + fecha + " a las " + hora.format(HORA)
                        + (origen != null ? " (PQRS: \"" + origen.getAsunto() + "\")." : "."),
                TipoNotificacion.CITA, c, origen);
        return c;
    }

    public void reprogramar(Usuario residente, Integer idCita, LocalDate fecha, LocalTime hora,
                            Integer idTipoCita, String observaciones) {
        Cita c = citaModificable(residente, idCita);
        validarObservaciones(observaciones);
        validarCupo(fecha, hora, c);
        if (citas.existsByUsuarioIdUsuarioAndFechaAndCanceladaFalseAndIdCitasNot(residente.getIdUsuario(), fecha, idCita)) {
            throw new ReglaNegocioException("Ya tienes otra cita agendada ese día.");
        }
        String anterior = c.getFecha() + " " + c.getHora().format(HORA);
        c.setFecha(fecha);
        c.setHora(hora);
        c.setTipoCita(tipo(idTipoCita));
        c.setObservaciones(observaciones.trim());
        guardar(c);

        seguimiento(c, residente, "El residente reprogramó la cita: de " + anterior + " a " + fecha + " " + hora.format(HORA) + ".");
        notificaciones.crearParaAdmin("Cita reprogramada",
                residente.getNombreCompleto() + " movió su cita de " + anterior + " al " + fecha + " a las " + hora.format(HORA) + ".",
                TipoNotificacion.CITA, c, c.getPqrs());
    }

    public void cancelarPorResidente(Usuario residente, Integer idCita) {
        Cita c = citaModificable(residente, idCita);
        c.setCancelada(true);
        c.setRespuesta("Cita cancelada por el residente.");
        c.setFechaRespuesta(LocalDateTime.now());
        guardar(c);

        seguimiento(c, residente, "El residente canceló la cita.");
        notificaciones.crearParaAdmin("Cita cancelada",
                residente.getNombreCompleto() + " canceló su cita del " + c.getFecha() + " a las " + c.getHora().format(HORA) + ".",
                TipoNotificacion.CITA, c, c.getPqrs());
    }

    // ================================================================== acciones del ADMINISTRADOR

    /** Cancelación excepcional hecha por administración. El residente la verá marcada como "nueva" en su panel. */
    public void cancelarPorAdmin(Usuario admin, Integer idCita) {
        Cita c = citas.findById(idCita).orElseThrow(() -> new ReglaNegocioException("La cita no existe."));
        if (c.isCancelada()) {
            return;
        }
        c.setCancelada(true);
        c.setRespuesta("Cita cancelada por administración.");
        c.setFechaRespuesta(LocalDateTime.now());
        c.setNotificadaResidente(false); // activa el aviso en el panel del residente
        guardar(c);
        seguimiento(c, admin, "Cita cancelada por administración.");
    }

    public void marcarAsistencia(Usuario admin, Integer idCita, String valor) {
        if (!"Asistio".equals(valor) && !"Inasistencia".equals(valor)) {
            throw new ReglaNegocioException("Valor de asistencia no válido.");
        }
        Cita c = citas.findById(idCita).orElseThrow(() -> new ReglaNegocioException("La cita no existe."));
        c.setAsistencia(valor);
        seguimiento(c, admin, "Asistio".equals(valor) ? "El residente asistió a la cita." : "El residente NO asistió a la cita.");
    }

    // ================================================================== consultas

    @Transactional(readOnly = true)
    public Cita obtener(Integer id) {
        return citas.findById(id).orElseThrow(() -> new ReglaNegocioException("La cita no existe."));
    }

    /** Devuelve la cita solo si es del residente y todavía se puede cambiar. */
    @Transactional(readOnly = true)
    public Cita obtenerModificable(Usuario residente, Integer id) {
        return citaModificable(residente, id);
    }

    @Transactional(readOnly = true)
    public List<Cita> delDia(LocalDate fecha) {
        return citas.findByFechaOrderByHoraAsc(fecha);
    }

    @Transactional(readOnly = true)
    public List<Cita> delResidente(Integer idUsuario) {
        return citas.findByUsuarioIdUsuarioOrderByFechaDescHoraDesc(idUsuario);
    }

    public void marcarVistasPorResidente(Integer idUsuario) {
        citas.marcarNotificadas(idUsuario);
    }

    @Transactional(readOnly = true)
    public List<TipoCita> tipos() {
        return tiposCita.findAllByOrderByIdTipoCitaAsc();
    }

    /** Historial de todas las citas agrupado por id de cita (una sola consulta). */
    @Transactional(readOnly = true)
    public Map<Integer, List<Seguimiento>> historialPorCita() {
        Map<Integer, List<Seguimiento>> mapa = new HashMap<>();
        for (Seguimiento s : seguimientos.findAllByOrderByFechaRegistroAsc()) {
            mapa.computeIfAbsent(s.getCita().getIdCitas(), k -> new ArrayList<>()).add(s);
        }
        return mapa;
    }

    /** Cuántas citas activas hay en cada día del mes (calendario del administrador). */
    @Transactional(readOnly = true)
    public Map<Integer, Integer> citasPorDia(YearMonth mes) {
        Map<Integer, Integer> mapa = new HashMap<>();
        for (Cita c : citas.findByFechaBetweenAndCanceladaFalse(mes.atDay(1), mes.atEndOfMonth())) {
            mapa.merge(c.getFecha().getDayOfMonth(), 1, Integer::sum);
        }
        return mapa;
    }

    @Getter
    public static class ResumenAdmin {
        private final List<Cita> hoy, proximas;
        private final int totalSemana, tasaAsistencia;

        ResumenAdmin(List<Cita> hoy, List<Cita> proximas, int totalSemana, int tasaAsistencia) {
            this.hoy = hoy;
            this.proximas = proximas;
            this.totalSemana = totalSemana;
            this.tasaAsistencia = tasaAsistencia;
        }
    }

    @Transactional(readOnly = true)
    public ResumenAdmin resumenAdmin() {
        LocalDate hoy = LocalDate.now();
        LocalDate finSemana = hoy.plusDays(7);
        List<Cita> citasHoy = new ArrayList<>(), proximas = new ArrayList<>();
        int semana = 0, asistieron = 0, faltaron = 0;
        for (Cita c : citas.findAllByOrderByFechaDescHoraDesc()) {
            if (c.isCancelada()) continue;
            LocalDate f = c.getFecha();
            if (f.isEqual(hoy)) citasHoy.add(c);
            else if (f.isAfter(hoy)) proximas.add(c);
            if (!f.isBefore(hoy) && f.isBefore(finSemana)) semana++;
            if ("Asistio".equals(c.getAsistencia())) asistieron++;
            else if ("Inasistencia".equals(c.getAsistencia())) faltaron++;
        }
        citasHoy.sort(Comparator.comparing(Cita::getHora));
        proximas.sort(Comparator.comparing(Cita::getFecha).thenComparing(Cita::getHora));
        int tasa = (asistieron + faltaron) > 0 ? (int) Math.round(asistieron * 100.0 / (asistieron + faltaron)) : 100;
        return new ResumenAdmin(citasHoy, proximas, semana, tasa);
    }

    /** PQRS pendientes del residente, para que pueda vincular una cita a una de ellas. */
    @Transactional(readOnly = true)
    public List<Pqrs> pqrsPendientesDe(Usuario residente) {
        return pqrs.findByUsuarioIdUsuarioOrderByFechaRegistroDesc(residente.getIdUsuario()).stream()
                .filter(p -> !p.isResuelta())
                .collect(Collectors.toList());
    }

    // ================================================================== privados

    private Cita citaModificable(Usuario residente, Integer id) {
        Cita c = citas.findById(id).orElseThrow(() -> new ReglaNegocioException("La cita no existe."));
        if (!c.getUsuario().getIdUsuario().equals(residente.getIdUsuario())) {
            throw new ReglaNegocioException("Esa cita no te pertenece.");
        }
        if (c.isCancelada()) {
            throw new ReglaNegocioException("La cita ya fue cancelada.");
        }
        if (!c.isModificablePorResidente()) {
            throw new ReglaNegocioException("Solo puedes cambiar o cancelar una cita con al menos "
                    + Cita.HORAS_MINIMAS_CAMBIO + " horas de anticipación. Comunícate con administración.");
        }
        return c;
    }

    private Pqrs pqrsPropia(Usuario residente, Integer idPqrs) {
        if (idPqrs == null) {
            return null;
        }
        Pqrs p = pqrs.findById(idPqrs).orElseThrow(() -> new ReglaNegocioException("La PQRS indicada no existe."));
        if (!p.getUsuario().getIdUsuario().equals(residente.getIdUsuario())) {
            throw new ReglaNegocioException("Solo puedes vincular una cita a tus propias PQRS.");
        }
        return p;
    }

    private TipoCita tipo(Integer id) {
        return tiposCita.findById(id).orElseThrow(() -> new ReglaNegocioException("Tipo de cita no válido."));
    }

    private void validarObservaciones(String obs) {
        if (obs == null || obs.isBlank()) {
            throw new ReglaNegocioException("Debes indicar el motivo de la cita.");
        }
        if (obs.trim().length() > 500) {
            throw new ReglaNegocioException("El motivo puede tener máximo 500 caracteres.");
        }
    }

    /** Verifica que el cupo exista dentro de la disponibilidad del administrador y siga libre. */
    private void validarCupo(LocalDate fecha, LocalTime hora, Cita citaQueSeEdita) {
        if (LocalDateTime.of(fecha, hora).isBefore(LocalDateTime.now())) {
            throw new ReglaNegocioException("No puedes agendar una cita en una fecha u hora que ya pasó.");
        }
        if (fecha.isAfter(LocalDate.now().plusDays(MAX_DIAS_ANTICIPACION))) {
            throw new ReglaNegocioException("Solo puedes agendar con hasta " + MAX_DIAS_ANTICIPACION + " días de anticipación.");
        }
        if (!configuracion().esDiaLaboral(fecha.getDayOfWeek().getValue())) {
            throw new ReglaNegocioException("Administración no atiende ese día. Elige un día disponible.");
        }
        if (!generarSlots().contains(hora)) {
            throw new ReglaNegocioException("La hora elegida no está dentro del horario de atención.");
        }
        boolean ocupada = citaQueSeEdita == null
                ? citas.existsByFechaAndHoraAndCanceladaFalse(fecha, hora)
                : citas.existsByFechaAndHoraAndCanceladaFalseAndIdCitasNot(fecha, hora, citaQueSeEdita.getIdCitas());
        if (ocupada) {
            throw new ReglaNegocioException("Ese horario acaba de ser tomado por otra persona. Elige otro.");
        }
    }

    /**
     * Guarda y fuerza el INSERT/UPDATE en el acto. Si dos residentes toman el mismo cupo al mismo tiempo,
     * el índice único de la BD (sql/03_migracion_citas_residente.sql) rechaza al segundo y aquí lo convertimos
     * en un mensaje entendible.
     */
    private Cita guardar(Cita c) {
        try {
            return citas.saveAndFlush(c);
        } catch (DataIntegrityViolationException e) {
            throw new ReglaNegocioException("Ese horario acaba de ser tomado por otra persona. Elige otro.");
        }
    }

    private void seguimiento(Cita cita, Usuario autor, String comentario) {
        Seguimiento s = new Seguimiento();
        s.setComentario(NotificacionService.recortar(comentario, 200));
        s.setFechaRegistro(LocalDateTime.now());
        s.setCita(cita);
        s.setUsuario(autor);
        s.setPqrs(cita.getPqrs());
        seguimientos.save(s);
    }
}
