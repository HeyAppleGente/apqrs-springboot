package com.apqrs.web;

import com.apqrs.entity.Usuario;
import com.apqrs.security.UsuarioPrincipal;
import com.apqrs.service.*;
import com.apqrs.web.form.PqrsForm;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/** Todo lo que ve el RESIDENTE (la seguridad exige ROLE_RESIDENTE para /residente/**). */
@Controller
@RequestMapping("/residente")
public class ResidenteController {

    private final UsuarioService usuarios;
    private final PqrsService pqrs;
    private final CitaService citas;
    private final DashboardService dashboard;

    public ResidenteController(UsuarioService usuarios, PqrsService pqrs, CitaService citas, DashboardService dashboard) {
        this.usuarios = usuarios;
        this.pqrs = pqrs;
        this.citas = citas;
        this.dashboard = dashboard;
    }

    private Usuario actual(UsuarioPrincipal p) {
        return usuarios.obtener(p.getIdUsuario());
    }

    @GetMapping
    public String panel(@AuthenticationPrincipal UsuarioPrincipal p, Model model) {
        Usuario u = actual(p);
        model.addAttribute("panel", dashboard.panelResidente(u));
        citas.marcarVistasPorResidente(u.getIdUsuario()); // la alerta de "cita nueva" no se repite
        return "residente/panel";
    }

    @GetMapping("/pqrs")
    public String misPqrs(@AuthenticationPrincipal UsuarioPrincipal p, Model model) {
        model.addAttribute("items", pqrs.itemsDelResidente(p.getIdUsuario()));
        model.addAttribute("tipos", pqrs.tipos());
        return "residente/mis-pqrs";
    }

    @GetMapping("/pqrs/nueva")
    public String nuevaPqrs(Model model) {
        model.addAttribute("form", new PqrsForm());
        model.addAttribute("tipos", pqrs.tipos());
        return "residente/crear-pqrs";
    }

    @PostMapping("/pqrs")
    public String radicar(@AuthenticationPrincipal UsuarioPrincipal p, @Valid @ModelAttribute("form") PqrsForm form,
                          BindingResult resultado, Model model, RedirectAttributes flash) {
        model.addAttribute("tipos", pqrs.tipos());
        if (resultado.hasErrors()) {
            model.addAttribute("error", resultado.getAllErrors().get(0).getDefaultMessage());
            return "residente/crear-pqrs";
        }
        try {
            pqrs.radicar(actual(p), form);
        } catch (ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            return "residente/crear-pqrs";
        }
        flash.addFlashAttribute("mensaje", "Tu PQRS fue radicada con éxito.");
        return "redirect:/residente/pqrs";
    }

    @GetMapping("/citas")
    public String misCitas(@AuthenticationPrincipal UsuarioPrincipal p, Model model) {
        model.addAttribute("citas", citas.delResidente(p.getIdUsuario()));
        model.addAttribute("historial", citas.historialPorCita());
        model.addAttribute("tipos", citas.tipos());
        citas.marcarVistasPorResidente(p.getIdUsuario());
        return "residente/mis-citas";
    }

    // ------------------------------------------------------------------ agendar (según la disponibilidad del administrador)

    /** Calendario del mes: solo se pueden elegir los días en los que administración atiende y quedan cupos. */
    @GetMapping("/citas/agendar")
    public String calendarioAgendar(@AuthenticationPrincipal UsuarioPrincipal p,
                                    @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes,
                                    @RequestParam(required = false) Integer idPqrs, Model model) {
        YearMonth actual = YearMonth.now();
        YearMonth limite = YearMonth.now().plusMonths(2);
        YearMonth m = mes == null || mes.isBefore(actual) ? actual : (mes.isAfter(limite) ? limite : mes);
        model.addAttribute("vistaDia", false);
        model.addAttribute("mes", m);
        model.addAttribute("hayMesAnterior", m.isAfter(actual));
        model.addAttribute("hayMesSiguiente", m.isBefore(limite));
        model.addAttribute("mesAnterior", m.minusMonths(1));
        model.addAttribute("mesSiguiente", m.plusMonths(1));
        model.addAttribute("offsetInicial", m.atDay(1).getDayOfWeek().getValue() % 7); // 0 = domingo
        model.addAttribute("hoy", LocalDate.now());
        model.addAttribute("cupos", citas.cuposLibresPorDia(m));
        model.addAttribute("config", citas.configuracion());
        model.addAttribute("idPqrs", idPqrs);
        return "residente/agendar";
    }

    /** Horas libres de un día y formulario para confirmar. */
    @GetMapping("/citas/agendar/dia")
    public String diaAgendar(@AuthenticationPrincipal UsuarioPrincipal p,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                             @RequestParam(required = false) Integer idPqrs, Model model) {
        Usuario u = actual(p);
        model.addAttribute("vistaDia", true);
        model.addAttribute("fecha", fecha);
        model.addAttribute("mesDeVuelta", YearMonth.from(fecha));
        model.addAttribute("diaAgendable", citas.esDiaAgendable(fecha));
        model.addAttribute("slots", citas.generarSlots());
        model.addAttribute("libres", citas.slotsLibres(fecha, null));
        model.addAttribute("tiposCita", citas.tipos());
        model.addAttribute("pqrsPendientes", citas.pqrsPendientesDe(u));
        model.addAttribute("idPqrs", idPqrs);
        return "residente/agendar";
    }

    @PostMapping("/citas")
    public String agendar(@AuthenticationPrincipal UsuarioPrincipal p,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                          @RequestParam String hora, @RequestParam Integer tipoCita, @RequestParam String observaciones,
                          @RequestParam(required = false) Integer idPqrs, RedirectAttributes flash) {
        try {
            citas.agendar(actual(p), fecha, LocalTime.parse(hora), tipoCita, observaciones, idPqrs);
            flash.addFlashAttribute("mensaje", "¡Tu cita quedó agendada para el " + fecha + " a las " + hora + "!");
            return "redirect:/residente/citas";
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (DateTimeParseException e) {
            flash.addFlashAttribute("error", "La hora elegida no es válida.");
        }
        return "redirect:/residente/citas/agendar/dia?fecha=" + fecha + (idPqrs != null ? "&idPqrs=" + idPqrs : "");
    }

    // ------------------------------------------------------------------ reprogramar y cancelar (solo sus propias citas)

    @GetMapping("/citas/{id}/editar")
    public String editarCita(@AuthenticationPrincipal UsuarioPrincipal p, @PathVariable Integer id,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                             Model model, RedirectAttributes flash) {
        com.apqrs.entity.Cita cita;
        try {
            cita = citas.obtenerModificable(actual(p), id);
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/residente/citas";
        }
        LocalDate consulta = fecha != null ? fecha : cita.getFecha();
        model.addAttribute("cita", cita);
        model.addAttribute("fechaConsulta", consulta);
        model.addAttribute("slots", citas.generarSlots());
        model.addAttribute("libres", citas.slotsLibres(consulta, cita));
        model.addAttribute("diaAgendable", citas.esDiaAgendable(consulta));
        model.addAttribute("tiposCita", citas.tipos());
        return "residente/editar-cita";
    }

    @PostMapping("/citas/{id}/editar")
    public String reprogramar(@AuthenticationPrincipal UsuarioPrincipal p, @PathVariable Integer id,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                              @RequestParam String hora, @RequestParam Integer tipoCita,
                              @RequestParam String observaciones, RedirectAttributes flash) {
        try {
            citas.reprogramar(actual(p), id, fecha, LocalTime.parse(hora), tipoCita, observaciones);
            flash.addFlashAttribute("mensaje", "Tu cita fue reprogramada para el " + fecha + " a las " + hora + ".");
            return "redirect:/residente/citas";
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (DateTimeParseException e) {
            flash.addFlashAttribute("error", "La hora elegida no es válida.");
        }
        return "redirect:/residente/citas/" + id + "/editar?fecha=" + fecha;
    }

    @PostMapping("/citas/{id}/cancelar")
    public String cancelarCita(@AuthenticationPrincipal UsuarioPrincipal p, @PathVariable Integer id, RedirectAttributes flash) {
        try {
            citas.cancelarPorResidente(actual(p), id);
            flash.addFlashAttribute("mensaje", "Tu cita fue cancelada. El horario quedó libre para otros residentes.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/residente/citas";
    }
}
