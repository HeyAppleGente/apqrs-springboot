package com.apqrs.web;

import com.apqrs.model.Usuario;
import com.apqrs.service.EmailService;
import com.apqrs.service.RecuperacionSesion;
import com.apqrs.service.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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

    private static final Logger LOG = LoggerFactory.getLogger(RecuperarController.class);

    private final UsuarioService usuarios;
    private final EmailService correo;
    private final RecuperacionSesion sesion;
    private final boolean codigoEnConsola;

    public RecuperarController(UsuarioService usuarios, EmailService correo, RecuperacionSesion sesion,
                               @Value("${app.recuperacion.codigo-en-consola:false}") boolean codigoEnConsola) {
        this.usuarios = usuarios;
        this.correo = correo;
        this.sesion = sesion;
        this.codigoEnConsola = codigoEnConsola;
    }

    /**
     * Envía el código al correo de la cuenta. Devuelve true si se puede continuar al paso 2.
     * Con app.recuperacion.codigo-en-consola=true (SOLO PARA PRUEBAS) y sin correo configurado,
     * el código se escribe en la consola del servidor en lugar de enviarse.
     */
    private boolean despacharCodigo(String destino, String nombre, String codigo, RedirectAttributes flash) {
        EmailService.Resultado r = correo.enviarCodigoVerificacion(destino, nombre, codigo);
        if (r == EmailService.Resultado.ENVIADO) {
            flash.addFlashAttribute("mensaje", "Te enviamos un código de 6 dígitos a " + destino + ". Revisa también la carpeta de spam.");
            return true;
        }
        if (r == EmailService.Resultado.NO_CONFIGURADO && codigoEnConsola) {
            LOG.warn("[MODO PRUEBAS] Código de recuperación para {}: {}", destino, codigo);
            flash.addFlashAttribute("mensaje", "Modo de pruebas: el correo no está configurado, así que el código aparece en la consola del servidor.");
            return true;
        }
        flash.addFlashAttribute("error", r == EmailService.Resultado.NO_CONFIGURADO
                ? "El envío de correos todavía no está configurado en el servidor. Contacta a administración."
                : "No se pudo enviar el correo. Inténtalo de nuevo en unos minutos o contacta a administración.");
        return false;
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
        if (!despacharCodigo(u.get().getCorreo(), u.get().getNombre(), codigo, flash)) {
            sesion.limpiar();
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
        if (!despacharCodigo(sesion.getCorreo(), sesion.getNombre(), codigo, flash)) {
            sesion.limpiar();
        }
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
