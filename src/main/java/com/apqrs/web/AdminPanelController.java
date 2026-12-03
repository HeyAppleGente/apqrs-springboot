package com.apqrs.web;

import com.apqrs.service.DashboardService;
import com.apqrs.service.NotificacionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AdminPanelController {

    private final DashboardService dashboard;
    private final NotificacionService notificaciones;

    public AdminPanelController(DashboardService dashboard, NotificacionService notificaciones) {
        this.dashboard = dashboard;
        this.notificaciones = notificaciones;
    }

    @GetMapping("/admin")
    public String panel(Model model) {
        model.addAttribute("p", dashboard.panelAdmin());
        return "admin/panel";
    }

    /** Botón "Marcar todas como leídas" de la campana. Vuelve a la página donde estabas. */
    @PostMapping("/admin/notificaciones/marcar-todas")
    public String marcarTodas(HttpServletRequest request) {
        notificaciones.marcarTodasLeidas();
        return "redirect:" + GlobalModelAdvice.volverA(request, "/admin");
    }
}
