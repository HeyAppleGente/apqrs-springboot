package com.apqrs.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * Codificador de contraseñas que entiende los TRES formatos que pueden existir en tu tabla Usuario:
 *
 *   1. BCrypt            ($2a$10$...)   -> formato NUEVO. Todo lo que se guarde desde ahora usa este.
 *   2. PBKDF2 "sal$hash"                -> formato de tu proyecto anterior (PasswordUtil.java).
 *   3. Texto plano                      -> contraseñas de ejemplo de BD.sql (Admin123*).
 *
 * Gracias a upgradeEncoding(), Spring Security re-guarda en BCrypt cualquier contraseña antigua
 * la primera vez que el usuario inicia sesión. Nadie tiene que restablecer su clave.
 */
public class LegacyPasswordEncoder implements PasswordEncoder {

    private static final int ITERACIONES = 65536;
    private static final int LONGITUD_LLAVE_BITS = 256;

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    @Override
    public String encode(CharSequence raw) {
        return bcrypt.encode(raw);
    }

    @Override
    public boolean matches(CharSequence raw, String guardada) {
        if (raw == null || guardada == null || guardada.isEmpty()) {
            return false;
        }
        if (esBcrypt(guardada)) {
            return bcrypt.matches(raw, guardada);
        }
        if (esPbkdf2(guardada)) {
            return coincidePbkdf2(raw.toString(), guardada);
        }
        // Texto plano antiguo: comparación en tiempo constante.
        return MessageDigest.isEqual(raw.toString().getBytes(StandardCharsets.UTF_8),
                guardada.getBytes(StandardCharsets.UTF_8));
    }

    /** true = Spring volverá a guardar la contraseña con encode() (BCrypt) tras un login correcto. */
    @Override
    public boolean upgradeEncoding(String guardada) {
        return guardada == null || !esBcrypt(guardada);
    }

    private boolean esBcrypt(String valor) {
        return valor.startsWith("$2a$") || valor.startsWith("$2b$") || valor.startsWith("$2y$");
    }

    private boolean esPbkdf2(String valor) {
        String[] partes = valor.split("\\$");
        if (partes.length != 2) {
            return false;
        }
        try {
            Base64.getDecoder().decode(partes[0]);
            Base64.getDecoder().decode(partes[1]);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private boolean coincidePbkdf2(String plana, String guardada) {
        try {
            String[] partes = guardada.split("\\$");
            byte[] sal = Base64.getDecoder().decode(partes[0]);
            byte[] esperado = Base64.getDecoder().decode(partes[1]);
            PBEKeySpec spec = new PBEKeySpec(plana.toCharArray(), sal, ITERACIONES, LONGITUD_LLAVE_BITS);
            byte[] calculado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(esperado, calculado);
        } catch (Exception e) {
            return false;
        }
    }
}
