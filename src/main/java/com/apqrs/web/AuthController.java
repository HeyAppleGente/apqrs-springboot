package com.apqrs.web;

import com.apqrs.service.ReglaNegocioException;
import com.apqrs.service.UsuarioService;
import com.apqrs.web.form.ResidenteForm;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Páginas públicas: inicio, login y registro de residentes. */
@Controller
public class AuthController {

    private final UsuarioService usuarios;

    public AuthController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    private boolean autenticado(Authentication a) {
        return a != null && a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken);
    }

    private String panelSegunRol(Authentication a) {
        boolean admin = a.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals("ROLE_ADMIN"));
        return "redirect:" + (admin ? "/admin" : "/residente");
    }

    @GetMapping("/")
    public String inicio(Authentication auth) {
        return autenticado(auth) ? panelSegunRol(auth) : "redirect:/login";
    }

    /** El POST de /login lo procesa Spring Security; aquí solo se muestra el formulario. */
    @GetMapping("/login")
    public String login(Authentication auth) {
        return autenticado(auth) ? panelSegunRol(auth) : "auth/login";
    }

    @GetMapping("/registro")
    public String formularioRegistro(Model model) {
        model.addAttribute("form", new ResidenteForm());
        model.addAttribute("tiposDocumento", usuarios.tiposDocumento());
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("form") ResidenteForm form, BindingResult resultado,
                            Model model, RedirectAttributes flash) {
        model.addAttribute("tiposDocumento", usuarios.tiposDocumento());
        if (resultado.hasErrors()) {
            model.addAttribute("error", resultado.getAllErrors().get(0).getDefaultMessage());
            return "auth/registro";
        }
        try {
            usuarios.crearResidente(form, true);
        } catch (ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/registro";
        }
        flash.addFlashAttribute("mensaje", "Recibimos tu solicitud. Podrás iniciar sesión cuando administración apruebe tu cuenta.");
        return "redirect:/login";
    }
}
