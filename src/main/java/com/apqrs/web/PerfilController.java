package com.apqrs.web;

import com.apqrs.security.UsuarioPrincipal;
import com.apqrs.service.ReglaNegocioException;
import com.apqrs.service.UsuarioService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Páginas comunes a administrador y residente. El usuario actual llega a la vista como "usuarioActual". */
@Controller
public class PerfilController {

    private final UsuarioService usuarios;

    public PerfilController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping("/perfil")
    public String perfil() {
        return "comun/perfil";
    }

    @PostMapping("/perfil")
    public String actualizar(@AuthenticationPrincipal UsuarioPrincipal p, @RequestParam(required = false) String telefono,
                             @RequestParam(required = false) String actualPassword,
                             @RequestParam(required = false) String nuevaPassword,
                             @RequestParam(required = false) String confirmarPassword, RedirectAttributes flash) {
        try {
            usuarios.actualizarPerfil(p.getIdUsuario(), telefono, actualPassword, nuevaPassword, confirmarPassword);
            flash.addFlashAttribute("mensaje", "Tus datos se actualizaron correctamente.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/perfil";
    }

    @GetMapping("/configuracion")
    public String configuracion() {
        return "redirect:/perfil";
    }

    @GetMapping("/ayuda")
    public String ayuda() {
        return "comun/ayuda";
    }
}
