package com.apqrs.web;

import com.apqrs.model.Usuario;
import com.apqrs.service.CitaService;
import com.apqrs.service.EmailService;
import com.apqrs.service.PqrsService;
import com.apqrs.service.ReglaNegocioException;
import com.apqrs.service.UsuarioService;
import com.apqrs.web.form.ResidenteForm;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;

/** Módulo "Usuarios y Unidades" (solo administrador). */
@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuariosController {

    private final UsuarioService usuarios;
    private final PqrsService pqrs;
    private final CitaService citas;
    private final EmailService correo;

    public AdminUsuariosController(UsuarioService usuarios, PqrsService pqrs, CitaService citas, EmailService correo) {
        this.usuarios = usuarios;
        this.pqrs = pqrs;
        this.citas = citas;
        this.correo = correo;
    }

    @GetMapping
    public String lista(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "Todos") String estado,
                        @RequestParam(defaultValue = "1") int pagina, Model model) {
        model.addAttribute("pag", usuarios.buscar(q, estado, pagina));
        model.addAttribute("q", q);
        model.addAttribute("estado", estado);
        return "admin/usuarios";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        prepararFormulario(model, false, null, new ResidenteForm());
        return "admin/form-residente";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("form") ResidenteForm form, BindingResult resultado,
                        Model model, RedirectAttributes flash) {
        if (resultado.hasErrors()) {
            prepararFormulario(model, false, null, form);
            model.addAttribute("error", resultado.getAllErrors().get(0).getDefaultMessage());
            return "admin/form-residente";
        }
        try {
            usuarios.crearResidente(form, false);
        } catch (ReglaNegocioException e) {
            prepararFormulario(model, false, null, form);
            model.addAttribute("error", e.getMessage());
            return "admin/form-residente";
        }
        flash.addFlashAttribute("mensaje", "Residente creado con éxito.");
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/{id}")
    public String ver(@PathVariable Integer id, Model model) {
        Usuario r = usuarios.obtener(id);
        model.addAttribute("residente", r);
        model.addAttribute("misPqrs", pqrs.listarPorUsuario(id));
        model.addAttribute("misCitas", citas.delResidente(id));
        return "admin/ver-residente";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        Usuario u = usuarios.obtener(id);
        ResidenteForm f = new ResidenteForm();
        f.setTipoDocumento(u.getTipoDocumento().getIdTipoDocumento());
        f.setNumeroDocumento(u.getDocumento());
        f.setNombre(u.getNombre());
        f.setApellido(u.getApellido());
        f.setTelefono(u.getTelefono());
        f.setCorreo(u.getCorreo());
        f.setTorre(u.getApartamento().getBloque().getNombre());
        f.setNumeroApartamento(u.getApartamento().getNumero());
        f.setTipoOcupante(u.getTipoOcupante());
        prepararFormulario(model, true, id, f);
        return "admin/form-residente";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Integer id, @Valid @ModelAttribute("form") ResidenteForm form,
                             BindingResult resultado, Model model, RedirectAttributes flash) {
        if (resultado.hasErrors()) {
            prepararFormulario(model, true, id, form);
            model.addAttribute("error", resultado.getAllErrors().get(0).getDefaultMessage());
            return "admin/form-residente";
        }
        try {
            usuarios.actualizarResidente(id, form);
        } catch (ReglaNegocioException e) {
            prepararFormulario(model, true, id, form);
            model.addAttribute("error", e.getMessage());
            return "admin/form-residente";
        }
        flash.addFlashAttribute("mensaje", "Datos del residente actualizados.");
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/{id}/aprobar")
    public String aprobar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            Usuario residente = usuarios.aprobarRegistro(id);
            EmailService.Resultado envio = correo.enviarAprobacion(residente.getCorreo(), residente.getNombre());
            flash.addFlashAttribute("mensaje", envio == EmailService.Resultado.ENVIADO
                    ? "Cuenta aprobada. Se notificó al residente por correo."
                    : "Cuenta aprobada. El residente ya puede iniciar sesión; no se pudo enviar el correo de aviso.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/{id}/rechazar")
    public String rechazar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            usuarios.rechazarRegistro(id);
            flash.addFlashAttribute("mensaje", "Solicitud rechazada. La cuenta no puede iniciar sesión.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar() {
        byte[] csv = usuarios.exportarCsv().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"usuarios_unidades.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv);
    }

    private void prepararFormulario(Model model, boolean editar, Integer id, ResidenteForm form) {
        model.addAttribute("editar", editar);
        model.addAttribute("idEditar", id);
        model.addAttribute("form", form);
        model.addAttribute("tiposDocumento", usuarios.tiposDocumento());
    }
}
