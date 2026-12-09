package com.apqrs.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;

/**
 * Estado del proceso "Olvidé mi contraseña" de UN visitante.
 * @SessionScope = Spring crea una instancia distinta por cada sesión HTTP, así que no hay que
 * guardar atributos sueltos con session.setAttribute(...) como hacía el servlet anterior.
 *
 * Flujo: 1) pide el correo -> se envía un código de 6 dígitos  2) escribe el código  3) nueva contraseña.
 */
@Component
@SessionScope
public class RecuperacionSesion {

    private static final int MAX_INTENTOS_CODIGO = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final long vigenciaMs;

    private Integer idUsuario;
    private String nombre;
    private String correo;
    private String codigo;
    private long emitidoEn;
    private boolean verificado;
    private int intentosFallidos;

    public RecuperacionSesion(@Value("${app.recuperacion.vigencia-minutos:10}") int vigenciaMinutos) {
        this.vigenciaMs = vigenciaMinutos * 60_000L;
    }

    /** Inicia (o reinicia) el proceso y devuelve el código que hay que enviar por correo. */
    public String iniciar(Integer idUsuario, String nombre, String correo) {
        this.idUsuario = idUsuario;
        this.nombre = nombre;
        this.correo = correo;
        return nuevoCodigo();
    }

    public String nuevoCodigo() {
        this.codigo = String.valueOf(100000 + RANDOM.nextInt(900000)); // siempre 6 dígitos
        this.emitidoEn = System.currentTimeMillis();
        this.verificado = false;
        this.intentosFallidos = 0;
        return codigo;
    }

    public boolean vigente() {
        return codigo != null && System.currentTimeMillis() - emitidoEn <= vigenciaMs;
    }

    /** 1 = pedir correo, 2 = pedir código, 3 = nueva contraseña. */
    public int paso() {
        if (!vigente()) {
            limpiar();
            return 1;
        }
        return puedeCambiar() ? 3 : 2;
    }

    /** Devuelve true si el código es correcto. Tras 5 fallos el código se invalida. */
    public boolean verificar(String ingresado) {
        if (!vigente() || ingresado == null) {
            return false;
        }
        boolean ok = MessageDigest.isEqual(ingresado.trim().getBytes(StandardCharsets.UTF_8),
                codigo.getBytes(StandardCharsets.UTF_8));
        if (ok) {
            verificado = true;
        } else if (++intentosFallidos >= MAX_INTENTOS_CODIGO) {
            limpiar();
        }
        return ok;
    }

    public boolean puedeCambiar() {
        return vigente() && verificado && idUsuario != null;
    }

    public void limpiar() {
        idUsuario = null;
        nombre = null;
        correo = null;
        codigo = null;
        verificado = false;
        intentosFallidos = 0;
        emitidoEn = 0;
    }

    public Integer getIdUsuario() { return idUsuario; }
    public String getNombre() { return nombre; }
    public String getCorreo() { return correo; }
}
