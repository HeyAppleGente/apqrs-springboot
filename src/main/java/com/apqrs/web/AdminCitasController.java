package com.apqrs.web;

import com.apqrs.entity.Usuario;
import com.apqrs.security.UsuarioPrincipal;
import com.apqrs.service.CitaService;
import com.apqrs.service.ReglaNegocioException;
import com.apqrs.service.UsuarioService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Citas vistas por el ADMINISTRADOR. Ya NO agenda: define su disponibilidad y consulta la agenda
 * que van llenando los residentes. Puede marcar asistencia y, en casos excepcionales, cancelar una cita.
 */
@Controller
@RequestMapping("/admin/citas")
public class AdminCitasController {

    private final CitaService citas;
    private final UsuarioService usuarios;

    public AdminCitasController(CitaService citas, UsuarioService usuarios) {
        this.citas = citas;
        this.usuarios = usuarios;
    }

    private Usuario admin(UsuarioPrincipal p) {
        return usuarios.obtener(p.getIdUsuario());
    }

    // ------------------------------------------------------------------ lista (Hoy / Próximas / Horario)

    @GetMapping
    public String lista(@RequestParam(defaultValue = "hoy") String tab, Model model) {
        model.addAttribute("tab", List.of("hoy", "proximas", "horario").contains(tab) ? tab : "hoy");
        model.addAttribute("resumen", citas.resumenAdmin());
        model.addAttribute("config", citas.configuracion());
        model.addAttribute("historial", citas.historialPorCita());
        return "admin/gestion-citas";
    }

    // ------------------------------------------------------------------ calendario (solo consulta)

    @GetMapping("/calendario")
    public String calendario(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes, Model model) {
        YearMonth m = mes != null ? mes : YearMonth.now();
        model.addAttribute("vistaDia", false);
        model.addAttribute("mes", m);
        model.addAttribute("mesAnterior", m.minusMonths(1));
        model.addAttribute("mesSiguiente", m.plusMonths(1));
        model.addAttribute("offsetInicial", m.atDay(1).getDayOfWeek().getValue() % 7); // 0 = domingo
        model.addAttribute("hoy", LocalDate.now());
        model.addAttribute("citasPorDia", citas.citasPorDia(m));
        model.addAttribute("config", citas.configuracion());
        return "admin/calendario";
    }

    @GetMapping("/dia")
    public String dia(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha, Model model) {
        List<LocalTime> slots = citas.generarSlots();
        model.addAttribute("vistaDia", true);
        model.addAttribute("fecha", fecha);
        model.addAttribute("mesDeVuelta", YearMonth.from(fecha));
        model.addAttribute("citasDelDia", citas.delDia(fecha));
        model.addAttribute("diaLaboral", citas.configuracion().esDiaLaboral(fecha.getDayOfWeek().getValue()));
        model.addAttribute("totalCupos", slots.size());
        model.addAttribute("cuposOcupados", citas.horasOcupadas(fecha, null).size());
        return "admin/calendario";
    }

    // ------------------------------------------------------------------ cancelar / asistencia

    @PostMapping("/{id}/cancelar")
    public String cancelar(@AuthenticationPrincipal UsuarioPrincipal p, @PathVariable Integer id,
                           @RequestParam(defaultValue = "proximas") String tab,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate volverADia,
                           RedirectAttributes flash) {
        citas.cancelarPorAdmin(admin(p), id);
        flash.addFlashAttribute("mensaje", "Cita cancelada. El residente verá el aviso en su panel.");
        return volverADia != null ? "redirect:/admin/citas/dia?fecha=" + volverADia : "redirect:/admin/citas?tab=" + tab;
    }

    @PostMapping("/{id}/asistencia")
    public String asistencia(@AuthenticationPrincipal UsuarioPrincipal p, @PathVariable Integer id,
                             @RequestParam String valor, @RequestParam(defaultValue = "hoy") String tab,
                             RedirectAttributes flash) {
        citas.marcarAsistencia(admin(p), id, valor);
        flash.addFlashAttribute("mensaje", "Asistencia registrada.");
        return "redirect:/admin/citas?tab=" + tab;
    }

    // ------------------------------------------------------------------ disponibilidad (lo que ven los residentes)

    @GetMapping("/disponibilidad")
    public String disponibilidad(Model model) {
        model.addAttribute("config", citas.configuracion());
        return "admin/disponibilidad";
    }

    @PostMapping("/disponibilidad")
    public String guardarDisponibilidad(@RequestParam String horaInicio, @RequestParam String horaFin,
                                        @RequestParam int duracionSlot,
                                        @RequestParam(required = false) String[] dias, RedirectAttributes flash) {
        try {
            citas.guardarDisponibilidad(LocalTime.parse(horaInicio), LocalTime.parse(horaFin), duracionSlot, dias);
            flash.addFlashAttribute("mensaje", "Disponibilidad actualizada. Los residentes ya ven los nuevos cupos.");
            return "redirect:/admin/citas?tab=horario";
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (DateTimeParseException e) {
            flash.addFlashAttribute("error", "Las horas indicadas no son válidas.");
        }
        return "redirect:/admin/citas/disponibilidad";
    }
}
