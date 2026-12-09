package com.apqrs.service;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.HtmlUtils;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Envío de correos vía Resend (preferido) o SMTP local. */
@Service
public class EmailService {

    public enum Resultado { ENVIADO, NO_CONFIGURADO, ERROR }

    private static final Logger LOG = LoggerFactory.getLogger(EmailService.class);
    private static final String RESEND_API_URL = "https://api.resend.com";

    private final JavaMailSender smtpSender;
    private final RestClient resendClient;
    private final String smtpUsuario;
    private final String smtpClave;
    private final String smtpRemitente;
    private final String resendApiKey;
    private final String resendRemitente;

    public EmailService(JavaMailSender smtpSender,
                        @Value("${spring.mail.username:}") String smtpUsuario,
                        @Value("${spring.mail.password:}") String smtpClave,
                        @Value("${app.mail.from:}") String smtpRemitente,
                        @Value("${app.mail.resend.api-key:}") String resendApiKey,
                        @Value("${app.mail.resend.from:}") String resendRemitente) {
        this.smtpSender = smtpSender;
        this.smtpUsuario = smtpUsuario;
        this.smtpClave = smtpClave;
        this.smtpRemitente = (smtpRemitente == null || smtpRemitente.isBlank()) ? smtpUsuario : smtpRemitente;
        this.resendApiKey = resendApiKey;
        this.resendRemitente = resendRemitente;
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.resendClient = RestClient.builder().baseUrl(RESEND_API_URL).requestFactory(requestFactory).build();
    }

    public boolean estaConfigurado() {
        return resendConfigurado() || (smtpUsuario != null && !smtpUsuario.isBlank()
                && smtpClave != null && !smtpClave.isBlank());
    }

    private boolean resendConfigurado() {
        return resendApiKey != null && !resendApiKey.isBlank()
                && resendRemitente != null && !resendRemitente.isBlank();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void avisarEstadoAlArrancar() {
        if (resendConfigurado()) {
            LOG.info("Correo configurado mediante Resend.");
        } else if (smtpUsuario != null && !smtpUsuario.isBlank() && smtpClave != null && !smtpClave.isBlank()) {
            LOG.info("Correo configurado mediante SMTP.");
        } else {
            LOG.warn("Correo no configurado: define RESEND_API_KEY y RESEND_FROM (o MAIL_USER y MAIL_PASSWORD).");
        }
    }

    public Resultado enviar(String destinatario, String asunto, String html) {
        if (resendApiKey != null && !resendApiKey.isBlank()) {
            if (!resendConfigurado()) {
                LOG.warn("Correo no enviado: falta configurar RESEND_FROM.");
                return Resultado.NO_CONFIGURADO;
            }
            return enviarConResend(destinatario, asunto, html);
        }
        if (smtpUsuario == null || smtpUsuario.isBlank() || smtpClave == null || smtpClave.isBlank()) {
            LOG.warn("Correo no enviado: no hay un proveedor de correo configurado.");
            return Resultado.NO_CONFIGURADO;
        }
        try {
            MimeMessage mensaje = smtpSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, "UTF-8");
            helper.setFrom(new InternetAddress(smtpRemitente));
            helper.setTo(destinatario);
            helper.setSubject(asunto);
            helper.setText(html, true);
            smtpSender.send(mensaje);
            return Resultado.ENVIADO;
        } catch (MailAuthenticationException e) {
            LOG.error("El servidor SMTP rechazó las credenciales configuradas.");
            return Resultado.ERROR;
        } catch (Exception e) {
            LOG.error("No se pudo enviar el correo por SMTP.", e);
            return Resultado.ERROR;
        }
    }

    private Resultado enviarConResend(String destinatario, String asunto, String html) {
        try {
            resendClient.post().uri("/emails")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + resendApiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("from", resendRemitente, "to", List.of(destinatario), "subject", asunto, "html", html))
                    .retrieve().toBodilessEntity();
            return Resultado.ENVIADO;
        } catch (RestClientResponseException e) {
            LOG.error("Resend rechazó el correo (HTTP {}).", e.getStatusCode().value());
            return Resultado.ERROR;
        } catch (RestClientException e) {
            LOG.error("No se pudo conectar con Resend para enviar el correo.", e);
            return Resultado.ERROR;
        }
    }

    public Resultado enviarBienvenida(String destinatario, String nombre) {
        String cuerpo = "<div style='font-family:Arial,sans-serif;max-width:480px;margin:0 auto;'>"
                + "<h2 style='color:#1e3a8a;'>¡Hola, " + HtmlUtils.htmlEscape(nombre) + "!</h2>"
                + "<p>Tu cuenta de residente en el <strong>Sistema APQRS</strong> se creó correctamente con este correo.</p>"
                + "<p>Ya puedes iniciar sesión para radicar PQRS y ver tus citas.</p>"
                + "<p style='color:#64748b;font-size:0.85rem;margin-top:24px;'>Si tú no creaste esta cuenta, por favor ignora este mensaje.</p></div>";
        return enviar(destinatario, "¡Bienvenido al Sistema APQRS!", cuerpo);
    }

    public Resultado enviarAprobacion(String destinatario, String nombre) {
        String cuerpo = "<div style='font-family:Arial,sans-serif;max-width:480px;margin:0 auto;'>"
                + "<h2 style='color:#1e3a8a;'>Hola, " + HtmlUtils.htmlEscape(nombre) + "</h2>"
                + "<p>Administración aprobó tu cuenta del <strong>Sistema APQRS</strong>.</p>"
                + "<p>Ya puedes iniciar sesión con el correo y la contraseña que registraste.</p>"
                + "<p style='color:#64748b;font-size:0.85rem;margin-top:24px;'>Si no solicitaste este acceso, contacta a administración.</p></div>";
        return enviar(destinatario, "Tu cuenta APQRS fue aprobada", cuerpo);
    }

    public Resultado enviarCodigoVerificacion(String destinatario, String nombre, String codigo) {
        String cuerpo = "<div style='font-family:Arial,sans-serif;max-width:480px;margin:0 auto;'>"
                + "<h2 style='color:#1e3a8a;'>Hola, " + HtmlUtils.htmlEscape(nombre) + "</h2>"
                + "<p>Tu código para recuperar la contraseña es:</p>"
                + "<p style='font-size:2rem;font-weight:700;letter-spacing:6px;color:#1e3a8a;'>" + codigo + "</p>"
                + "<p>Vence en 10 minutos. Si no lo solicitaste, ignora este mensaje.</p></div>";
        return enviar(destinatario, "Código de verificación - Sistema APQRS", cuerpo);
    }
}
