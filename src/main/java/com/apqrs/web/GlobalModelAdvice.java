package com.apqrs.web;

import com.apqrs.model.Usuario;
import com.apqrs.security.UsuarioPrincipal;
import com.apqrs.service.AvisoResidenteService;
import com.apqrs.service.NotificacionService;
import com.apqrs.service.ReglaNegocioException;
import com.apqrs.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URI;

/**
 * Código que se ejecuta para TODOS los controladores:
 *  - deja "usuarioActual" y las notificaciones del administrador disponibles en cada plantilla
 *    (antes cada JSP las consultaba por su cuenta);
 *  - atrapa las ReglaNegocioException que nadie más haya manejado.
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final UsuarioService usuarios;
    private final NotificacionService notificaciones;
    private final AvisoResidenteService avisos;

    public GlobalModelAdvice(UsuarioService usuarios, NotificacionService notificaciones, AvisoResidenteService avisos) {
        this.usuarios = usuarios;
        this.notificaciones = notificaciones;
        this.avisos = avisos;
    }

    @ModelAttribute
    public void datosComunes(Authentication auth, Model model) {
        if (auth != null && auth.getPrincipal() instanceof UsuarioPrincipal p) {
            try {
                Usuario u = usuarios.obtener(p.getIdUsuario());
                model.addAttribute("usuarioActual", u);
                if (u.isAdmin()) {
                    model.addAttribute("notificacionesAdmin", notificaciones.recientesParaAdmin(10));
                    model.addAttribute("noLeidasAdmin", notificaciones.contarNoLeidasParaAdmin());
                } else {
                    // La campana del residente: avisos calculados con sus propias PQRS y citas
                    model.addAttribute("avisosResidente", avisos.avisosDe(u));
                }
            } catch (ReglaNegocioException ignorada) {
                // El usuario fue eliminado mientras tenía la sesión abierta: Spring lo sacará en el siguiente login.
            }
        }
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public String reglaNegocio(ReglaNegocioException e, HttpServletRequest request, RedirectAttributes flash) {
        flash.addFlashAttribute("error", e.getMessage());
        return "redirect:" + volverA(request, "/");
    }

    /** Ruta de la página anterior (solo ruta + query, para no permitir redirecciones a otros sitios). */
    static String volverA(HttpServletRequest request, String porDefecto) {
        String referer = request.getHeader("Referer");
        if (referer == null) {
            return porDefecto;
        }
        try {
            URI uri = URI.create(referer);
            String ruta = uri.getRawPath() + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
            return ruta.startsWith("/") && !ruta.startsWith("//") ? ruta : porDefecto;
        } catch (IllegalArgumentException e) {
            return porDefecto;
        }
    }
}
