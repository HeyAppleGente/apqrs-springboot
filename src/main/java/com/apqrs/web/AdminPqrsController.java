package com.apqrs.web;

import com.apqrs.service.PqrsService;
import com.apqrs.service.ReglaNegocioException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/pqrs")
public class AdminPqrsController {

    private final PqrsService pqrs;

    public AdminPqrsController(PqrsService pqrs) {
        this.pqrs = pqrs;
    }

    @GetMapping
    public String gestion(Model model) {
        model.addAttribute("vista", pqrs.vistaAdmin());
        model.addAttribute("tipos", pqrs.tipos());
        return "admin/gestion-pqrs";
    }

    @PostMapping("/{id}/responder")
    public String responder(@PathVariable Integer id, @RequestParam String respuesta, RedirectAttributes flash) {
        try {
            pqrs.responder(id, respuesta);
            flash.addFlashAttribute("mensaje", "Respuesta guardada correctamente.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/pqrs";
    }

    @GetMapping("/plazos")
    public String plazos(Model model) {
        model.addAttribute("tipos", pqrs.tipos());
        return "admin/plazos";
    }

    /** Llegan parámetros dias_1, dias_2, ... (uno por tipo de PQRS). */
    @PostMapping("/plazos")
    public String guardarPlazos(@RequestParam Map<String, String> params, RedirectAttributes flash) {
        Map<Integer, Integer> dias = new HashMap<>();
        params.forEach((clave, valor) -> {
            if (clave.startsWith("dias_")) {
                try {
                    dias.put(Integer.parseInt(clave.substring(5)), Integer.parseInt(valor.trim()));
                } catch (NumberFormatException ignorado) {
                    // se ignora el valor mal escrito
                }
            }
        });
        pqrs.guardarPlazos(dias);
        flash.addFlashAttribute("mensaje", "Plazos actualizados correctamente.");
        return "redirect:/admin/pqrs/plazos";
    }
}
