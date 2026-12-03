package com.apqrs.web;

import com.apqrs.entity.Usuario;
import com.apqrs.service.EmailService;
import com.apqrs.service.RecuperacionSesion;
import com.apqrs.service.UsuarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/** Recuperar contraseña en 3 pasos: correo -> código enviado por email -> nueva contraseña. */
@Controller
@org.springframework.web.bind.annotation.RequestMapping("/recuperar")
public class RecuperarController {

    private final UsuarioService usuarios;
    private final EmailService correo;
    private final RecuperacionSesion sesion;

    public RecuperarController(UsuarioService usuarios, EmailService correo, RecuperacionSesion sesion) {
        this.usuarios = usuarios;
        this.correo = correo;
        this.sesion = sesion;
    }

    @GetMapping
    public String pantalla(Model model) {
        int paso = sesion.paso(); // también limpia si el código ya venció
        model.addAttribute("paso", paso);
        model.addAttribute("correoReset", sesion.getCorreo());
        model.addAttribute("nombreReset", sesion.getNombre());
        return "auth/recuperar";
    }

    @PostMapping("/enviar")
    public String enviarCodigo(@RequestParam String correoUsuario, RedirectAttributes flash) {
        if (correoUsuario == null || correoUsuario.isBlank()) {
            flash.addFlashAttribute("error", "Debes ingresar tu correo.");
            return "redirect:/recuperar";
        }
        Optional<Usuario> u = usuarios.buscarPorCorreo(correoUsuario);
        if (u.isEmpty()) {
            flash.addFlashAttribute("error", "No encontramos ninguna cuenta con ese correo.");
            return "redirect:/recuperar";
        }
        String codigo = sesion.iniciar(u.get().getIdUsuario(), u.get().getNombre(), u.get().getCorreo());
        if (!correo.enviarCodigoVerificacion(u.get().getCorreo(), u.get().getNombre(), codigo)) {
            sesion.limpiar();
            flash.addFlashAttribute("error", "No se pudo enviar el correo con el código. Contacta a administración "
                    + "(es posible que el servidor de correo no esté configurado todavía).");
        }
        return "redirect:/recuperar";
    }

    @PostMapping("/verificar")
    public String verificar(@RequestParam String codigo, RedirectAttributes flash) {
        if (!sesion.vigente()) {
            sesion.limpiar();
            flash.addFlashAttribute("error", "El código expiró. Solicita uno nuevo.");
        } else if (!sesion.verificar(codigo)) {
            flash.addFlashAttribute("error", sesion.vigente()
                    ? "El código no es correcto. Verifica que lo hayas copiado bien."
                    : "Demasiados intentos fallidos. Solicita un código nuevo.");
        }
        return "redirect:/recuperar";
    }

    @PostMapping("/reenviar")
    public String reenviar(RedirectAttributes flash) {
        if (sesion.getCorreo() == null) {
            return "redirect:/recuperar";
        }
        String codigo = sesion.nuevoCodigo();
        correo.enviarCodigoVerificacion(sesion.getCorreo(), sesion.getNombre(), codigo);
        flash.addFlashAttribute("mensaje", "Te reenviamos un nuevo código.");
        return "redirect:/recuperar";
    }

    @PostMapping("/cambiar")
    public String cambiar(@RequestParam String nuevaPassword, @RequestParam String confirmarPassword,
                          RedirectAttributes flash) {
        if (!sesion.puedeCambiar()) {
            sesion.limpiar();
            flash.addFlashAttribute("error", "La verificación expiró o no es válida. Por favor intenta de nuevo.");
            return "redirect:/recuperar";
        }
        if (nuevaPassword == null || nuevaPassword.length() < 6) {
            flash.addFlashAttribute("error", "La nueva contraseña debe tener al menos 6 caracteres.");
            return "redirect:/recuperar";
        }
        if (!nuevaPassword.equals(confirmarPassword)) {
            flash.addFlashAttribute("error", "Las contraseñas no coinciden.");
            return "redirect:/recuperar";
        }
        usuarios.cambiarContrasena(sesion.getIdUsuario(), nuevaPassword);
        sesion.limpiar();
        return "redirect:/login?recuperada=1";
    }

    @PostMapping("/cancelar")
    public String cancelar() {
        sesion.limpiar();
        return "redirect:/recuperar";
    }
}
