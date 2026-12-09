package com.apqrs.service;

import com.apqrs.model.*;
import com.apqrs.repository.*;
import com.apqrs.web.form.ResidenteForm;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;

/** Todo lo relacionado con residentes y administradores: alta, edición, búsqueda, contraseñas. */
@Service
@Transactional
public class UsuarioService {

    // Torres 1, 10 y 32: solo tienen 2 apartamentos por piso.
    private static final Set<String> TORRES_RESTRINGIDAS = Set.of("1", "10", "32");
    private static final Set<String> APTOS_VALIDOS_RESTRINGIDOS =
            Set.of("101", "102", "201", "202", "301", "302", "401", "402", "501", "502");

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final TipoDocumentoRepository tiposDocumento;
    private final BloqueRepository bloques;
    private final ApartamentoRepository apartamentos;
    private final PasswordEncoder encoder;
    private final NotificacionService notificaciones;
    private final EmailService correo;
    private final int porPagina;

    public UsuarioService(UsuarioRepository usuarios, RolRepository roles, TipoDocumentoRepository tiposDocumento,
                          BloqueRepository bloques, ApartamentoRepository apartamentos, PasswordEncoder encoder,
                          NotificacionService notificaciones, EmailService correo,
                          @Value("${app.usuarios.por-pagina:5}") int porPagina) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.tiposDocumento = tiposDocumento;
        this.bloques = bloques;
        this.apartamentos = apartamentos;
        this.encoder = encoder;
        this.notificaciones = notificaciones;
        this.correo = correo;
        this.porPagina = porPagina;
    }

    @Transactional(readOnly = true)
    public Usuario obtener(Integer id) {
        return usuarios.findById(id).orElseThrow(() -> new ReglaNegocioException("El usuario no existe."));
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPorCorreo(String correo) {
        return usuarios.findByCorreoIgnoreCase(correo.trim());
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarResidentes() {
        return usuarios.findByRolIdRolOrderByNombreAscApellidoAsc(Rol.RESIDENTE);
    }

    @Transactional(readOnly = true)
    public List<TipoDocumento> tiposDocumento() {
        return tiposDocumento.findAllByOrderByIdTipoDocumentoAsc();
    }

    // ------------------------------------------------------------------ altas y cambios

    /** Registro público (el residente se crea su cuenta) o alta hecha por el administrador. */
    public Usuario crearResidente(ResidenteForm f, boolean esRegistroPublico) {
        validarUbicacion(f.getTorre(), f.getNumeroApartamento());
        validarClave(f.getPassword(), true);
        String mail = f.getCorreo().trim().toLowerCase(Locale.ROOT);
        if (usuarios.existsByCorreoIgnoreCaseOrDocumento(mail, f.getNumeroDocumento().trim())) {
            throw new ReglaNegocioException("El correo o número de documento ya se encuentra registrado.");
        }
        Usuario u = new Usuario();
        copiarDatos(f, u, !esRegistroPublico);
        u.setRol(roles.getReferenceById(Rol.RESIDENTE));
        u.setEstadoCuenta(esRegistroPublico ? EstadoCuenta.PENDIENTE : EstadoCuenta.ACTIVO);
        u.setContrasena(encoder.encode(f.getPassword()));
        u = usuarios.save(u);

        if (esRegistroPublico) {
            notificaciones.crearParaAdmin("Solicitud de registro",
                    "Pendiente de aprobación: " + u.getNombreCompleto() + " ("
                            + u.getApartamento().getUnidad() + ", " + u.getTipoOcupante() + ").",
                    TipoNotificacion.ADMINISTRACION, null, null);
        }
        return u;
    }

    public Usuario aprobarRegistro(Integer id) {
        Usuario u = obtener(id);
        if (u.isAdmin() || u.getEstadoCuenta() == EstadoCuenta.ACTIVO) {
            throw new ReglaNegocioException("La cuenta ya está activa o no corresponde a un residente.");
        }
        u.setEstadoCuenta(EstadoCuenta.ACTIVO);
        return usuarios.save(u);
    }

    public void rechazarRegistro(Integer id) {
        Usuario u = obtener(id);
        if (u.isAdmin() || u.getEstadoCuenta() != EstadoCuenta.PENDIENTE) {
            throw new ReglaNegocioException("La solicitud ya fue atendida o no corresponde a un residente.");
        }
        u.setEstadoCuenta(EstadoCuenta.RECHAZADO);
        usuarios.save(u);
    }

    public Usuario actualizarResidente(Integer id, ResidenteForm f) {
        Usuario u = obtener(id);
        validarUbicacion(f.getTorre(), f.getNumeroApartamento());
        validarClave(f.getPassword(), false);
        if (usuarios.existeEnOtroUsuario(f.getCorreo().trim(), f.getNumeroDocumento().trim(), id)) {
            throw new ReglaNegocioException("El correo o número de documento ya se encuentra registrado.");
        }
        copiarDatos(f, u, true);
        if (f.getPassword() != null && !f.getPassword().isBlank()) {
            u.setContrasena(encoder.encode(f.getPassword()));
        }
        return usuarios.save(u);
    }

    public void cambiarContrasena(Integer id, String nuevaClavePlana) {
        validarClave(nuevaClavePlana, true);
        usuarios.actualizarContrasena(id, encoder.encode(nuevaClavePlana));
    }

    /** Perfil: el usuario solo puede cambiar su teléfono y su contraseña. */
    public void actualizarPerfil(Integer id, String telefono, String actual, String nueva, String confirmar) {
        Usuario u = obtener(id);
        if (telefono != null && !telefono.isBlank()) {
            if (telefono.trim().length() > 45) {
                throw new ReglaNegocioException("El teléfono es demasiado largo.");
            }
            u.setTelefono(telefono.trim());
        }
        boolean cambiaClave = nueva != null && !nueva.isBlank();
        boolean ingresoClaveActual = actual != null && !actual.isBlank();
        if (cambiaClave && !encoder.matches(actual == null ? "" : actual, u.getContrasena())) {
            throw new ReglaNegocioException("La contraseña actual no es correcta.");
        }
        if (!cambiaClave && ingresoClaveActual) {
            throw new ReglaNegocioException("Escribe la nueva contraseña que deseas guardar.");
        }
        if (cambiaClave) {
            validarClave(nueva, true);
            if (!nueva.equals(confirmar)) {
                throw new ReglaNegocioException("Las contraseñas no coinciden.");
            }
            u.setContrasena(encoder.encode(nueva));
        }
        usuarios.save(u);
    }

    // ------------------------------------------------------------------ reglas

    private void validarClave(String clave, boolean obligatoria) {
        boolean vacia = clave == null || clave.isBlank();
        if (vacia && obligatoria) {
            throw new ReglaNegocioException("La contraseña es obligatoria.");
        }
        if (!vacia && clave.length() < 8) {
            throw new ReglaNegocioException("La contraseña debe tener al menos 8 caracteres.");
        }
    }

    private void validarUbicacion(String torre, String apto) {
        String t = torre.trim();
        if (TORRES_RESTRINGIDAS.contains(t) && !APTOS_VALIDOS_RESTRINGIDOS.contains(apto.trim())) {
            throw new ReglaNegocioException("La torre " + t + " solo tiene 2 apartamentos por piso "
                    + "(101, 102, 201, 202, 301, 302, 401, 402, 501, 502). Revisa el número que ingresaste.");
        }
    }

    /** Pasa los datos del formulario a la entidad. La torre y el apartamento se buscan o se crean. */
    private void copiarDatos(ResidenteForm f, Usuario u, boolean permitirCrearUnidad) {
        u.setNombre(f.getNombre().trim());
        u.setApellido(f.getApellido().trim());
        u.setDocumento(f.getNumeroDocumento().trim());
        u.setTelefono(f.getTelefono().trim());
        u.setCorreo(f.getCorreo().trim().toLowerCase(Locale.ROOT));
        u.setTipoOcupante(f.getTipoOcupante());
        u.setTipoDocumento(tiposDocumento.findById(f.getTipoDocumento())
                .orElseThrow(() -> new ReglaNegocioException("Tipo de documento no válido.")));
        u.setApartamento(resolverApartamento(f.getTorre().trim(), f.getNumeroApartamento().trim(), permitirCrearUnidad));
    }

    private Apartamento resolverApartamento(String nombreTorre, String numero, boolean permitirCrear) {
        Bloque bloque = bloques.findByNombre(nombreTorre).orElse(null);
        if (bloque == null && !permitirCrear) {
            throw new ReglaNegocioException("No encontramos esa torre. Verifica la unidad o contacta a administración.");
        }
        if (bloque == null) {
            Bloque nuevo = new Bloque();
            nuevo.setNombre(nombreTorre);
            bloque = bloques.save(nuevo);
        }
        Optional<Apartamento> existente = apartamentos.findByNumeroAndBloqueIdBloque(numero, bloque.getIdBloque());
        if (existente.isPresent()) {
            return existente.get();
        }
        if (!permitirCrear) {
            throw new ReglaNegocioException("No encontramos ese apartamento en la torre indicada. Contacta a administración.");
        }
            Apartamento a = new Apartamento();
            a.setNumero(numero);
            a.setBloque(bloque);
            return apartamentos.save(a);
    }

    // ------------------------------------------------------------------ listado con filtros y paginación

    @Getter
    public static class PaginaResidentes {
        private final List<Usuario> residentes;
        private final int totalResidentes, propietarios, arrendatarios, porcentajeOcupacion;
        private final int pendientes;
        private final int pagina, totalPaginas, desde, hasta, totalFiltrados;

        PaginaResidentes(List<Usuario> residentes, int totalResidentes, int propietarios, int arrendatarios, int pendientes,
                         int porcentajeOcupacion, int pagina, int totalPaginas, int desde, int hasta, int totalFiltrados) {
            this.residentes = residentes;
            this.totalResidentes = totalResidentes;
            this.propietarios = propietarios;
            this.arrendatarios = arrendatarios;
            this.pendientes = pendientes;
            this.porcentajeOcupacion = porcentajeOcupacion;
            this.pagina = pagina;
            this.totalPaginas = totalPaginas;
            this.desde = desde;
            this.hasta = hasta;
            this.totalFiltrados = totalFiltrados;
        }
    }

    @Transactional(readOnly = true)
    public PaginaResidentes buscar(String q, String estado, int pagina) {
        List<Usuario> todos = listarResidentes();
        String texto = q == null ? "" : q.trim().toLowerCase();
        boolean filtraEstado = estado != null && !estado.isBlank() && !"Todos".equalsIgnoreCase(estado);

        List<Usuario> filtrados = new ArrayList<>();
        for (Usuario u : todos) {
            if (filtraEstado && !estado.equalsIgnoreCase(u.getTipoOcupante())) {
                continue;
            }
            if (!texto.isEmpty()) {
                String pajar = (u.getNombreCompleto() + " " + u.getCorreo() + " "
                        + u.getApartamento().getUnidad()).toLowerCase();
                if (!pajar.contains(texto)) {
                    continue;
                }
            }
            filtrados.add(u);
        }
        int totalFiltrados = filtrados.size();
        int totalPaginas = Math.max(1, (int) Math.ceil(totalFiltrados / (double) porPagina));
        int pag = Math.min(Math.max(1, pagina), totalPaginas);
        int desde = (pag - 1) * porPagina;
        int hasta = Math.min(desde + porPagina, totalFiltrados);
        List<Usuario> pagActual = desde < hasta ? filtrados.subList(desde, hasta) : List.of();

        List<Usuario> activos = todos.stream().filter(Usuario::isActivo).toList();
        int pendientes = (int) todos.stream().filter(u -> u.getEstadoCuenta() == EstadoCuenta.PENDIENTE).count();
        int arrendatarios = (int) activos.stream().filter(Usuario::isArrendatario).count();
        Set<Integer> ocupados = new HashSet<>();
        activos.forEach(u -> ocupados.add(u.getApartamento().getIdApartamento()));
        long totalAptos = apartamentos.count();
        int ocupacion = totalAptos > 0 ? (int) Math.round(ocupados.size() * 100.0 / totalAptos) : 0;

        return new PaginaResidentes(pagActual, activos.size(), activos.size() - arrendatarios, arrendatarios, pendientes, ocupacion,
                pag, totalPaginas, totalFiltrados == 0 ? 0 : desde + 1, hasta, totalFiltrados);
    }

    /** CSV para Excel (con BOM UTF-8 para que respete las tildes). */
    @Transactional(readOnly = true)
    public String exportarCsv() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        StringBuilder sb = new StringBuilder("\uFEFFNombre,Unidad,Correo,Telefono,Estado,FechaRegistro\n");
        for (Usuario u : listarResidentes().stream().filter(Usuario::isActivo).toList()) {
            sb.append(csv(u.getNombreCompleto())).append(',')
              .append(csv(u.getApartamento().getUnidad())).append(',')
              .append(csv(u.getCorreo())).append(',')
              .append(csv(u.getTelefono())).append(',')
              .append(csv(u.getTipoOcupante())).append(',')
              .append(u.getFechaRegistro() != null ? u.getFechaRegistro().format(fmt) : "").append('\n');
        }
        return sb.toString();
    }

    private String csv(String valor) {
        if (valor == null) {
            return "";
        }
        // Protección contra "inyección de fórmulas" al abrir el CSV en Excel.
        String v = valor.replace("\"", "\"\"");
        if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return (v.contains(",") || v.contains("\"") || v.contains("\n")) ? "\"" + v + "\"" : v;
    }
}
