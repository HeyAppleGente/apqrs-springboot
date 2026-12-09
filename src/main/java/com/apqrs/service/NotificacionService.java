package com.apqrs.service;

import com.apqrs.model.Cita;
import com.apqrs.model.Notificacion;
import com.apqrs.model.Pqrs;
import com.apqrs.repository.NotificacionRepository;
import com.apqrs.repository.TipoNotificacionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Notificaciones para el equipo de administración (la campana del panel). */
@Service
@Transactional
public class NotificacionService {

    private final NotificacionRepository notificaciones;
    private final TipoNotificacionRepository tipos;

    public NotificacionService(NotificacionRepository notificaciones, TipoNotificacionRepository tipos) {
        this.notificaciones = notificaciones;
        this.tipos = tipos;
    }

    public void crearParaAdmin(String titulo, String mensaje, int idTipo, Cita cita, Pqrs pqrs) {
        Notificacion n = new Notificacion();
        n.setTitulo(recortar(titulo, 45));
        n.setMensaje(recortar(mensaje, 500));
        n.setTipo(tipos.getReferenceById(idTipo));
        n.setCita(cita);
        n.setPqrs(pqrs);
        notificaciones.save(n);
    }

    @Transactional(readOnly = true)
    public List<Notificacion> recientesParaAdmin(int limite) {
        return notificaciones.findByUsuarioIsNullOrderByFechaEnvioDesc(PageRequest.of(0, limite));
    }

    @Transactional(readOnly = true)
    public long contarNoLeidasParaAdmin() {
        return notificaciones.countByUsuarioIsNullAndLeidoFalse();
    }

    /**
     * Se llama al pulsar una notificación de la campana: la marca como leída y devuelve la pantalla
     * a la que debe llevar (la agenda del día de la cita, la gestión de PQRS o la lista de usuarios).
     */
    public String abrir(Integer id) {
        Notificacion n = notificaciones.findById(id)
                .filter(x -> x.getUsuario() == null) // solo las notificaciones de administración
                .orElseThrow(() -> new ReglaNegocioException("La notificación no existe."));
        n.setLeido(true);
        if (n.getCita() != null) {
            return "/admin/citas/dia?fecha=" + n.getCita().getFecha();
        }
        if (n.getPqrs() != null) {
            return "/admin/pqrs";
        }
        return "/admin/usuarios";
    }

    public void marcarTodasLeidas() {
        notificaciones.marcarTodasLeidasParaAdmin();
    }

    static String recortar(String texto, int max) {
        if (texto == null) {
            return "";
        }
        return texto.length() > max ? texto.substring(0, max) : texto;
    }
}
