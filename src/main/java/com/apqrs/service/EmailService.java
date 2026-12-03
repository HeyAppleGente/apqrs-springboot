package com.apqrs.service;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/**
 * Envío de correos (bienvenida y código de recuperación).
 * Si no hay MAIL_USER/MAIL_PASSWORD configurados, NO falla: solo deja un aviso en el log
 * y devuelve false, para que enviar un correo nunca tumbe el registro de una cuenta.
 */
@Service
public class EmailService {

    private static final Logger LOG = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender sender;
    private final String usuario;
    private final String remitente;

    public EmailService(JavaMailSender sender,
                        @Value("${spring.mail.username:}") String usuario,
                        @Value("${app.mail.from:}") String remitente) {
        this.sender = sender;
        this.usuario = usuario;
        this.remitente = (remitente == null || remitente.isBlank()) ? usuario : remitente;
    }

    public boolean estaConfigurado() {
        return usuario != null && !usuario.isBlank();
    }

    public boolean enviar(String destinatario, String asunto, String html) {
        if (!estaConfigurado()) {
            LOG.warn("Correo NO enviado a {}: el servidor de correo no está configurado (MAIL_USER / MAIL_PASSWORD).", destinatario);
            return false;
        }
        try {
            MimeMessage mensaje = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, "UTF-8");
            helper.setFrom(new InternetAddress(remitente));
            helper.setTo(destinatario);
            helper.setSubject(asunto);
            helper.setText(html, true);
            sender.send(mensaje);
            return true;
        } catch (Exception e) {
            LOG.error("No se pudo enviar el correo a {}", destinatario, e);
            return false;
        }
    }

    public boolean enviarBienvenida(String destinatario, String nombre) {
        String cuerpo = "<div style='font-family:Arial,sans-serif;max-width:480px;margin:0 auto;'>"
                + "<h2 style='color:#1e3a8a;'>¡Hola, " + HtmlUtils.htmlEscape(nombre) + "!</h2>"
                + "<p>Tu cuenta de residente en el <strong>Sistema APQRS</strong> se creó correctamente con este correo.</p>"
                + "<p>Ya puedes iniciar sesión para radicar PQRS y ver tus citas.</p>"
                + "<p style='color:#64748b;font-size:0.85rem;margin-top:24px;'>Si tú no creaste esta cuenta, por favor ignora este mensaje.</p>"
                + "</div>";
        return enviar(destinatario, "¡Bienvenido al Sistema APQRS!", cuerpo);
    }

    public boolean enviarCodigoVerificacion(String destinatario, String nombre, String codigo) {
        String cuerpo = "<div style='font-family:Arial,sans-serif;max-width:480px;margin:0 auto;'>"
                + "<h2 style='color:#1e3a8a;'>Hola, " + HtmlUtils.htmlEscape(nombre) + "</h2>"
                + "<p>Tu código para recuperar la contraseña es:</p>"
                + "<p style='font-size:2rem;font-weight:700;letter-spacing:6px;color:#1e3a8a;'>" + codigo + "</p>"
                + "<p>Vence en 10 minutos. Si no lo solicitaste, ignora este mensaje.</p>"
                + "</div>";
        return enviar(destinatario, "Código de verificación - Sistema APQRS", cuerpo);
    }
}
