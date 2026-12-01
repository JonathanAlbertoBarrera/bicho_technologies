package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
final class PasswordRecovery {
    private static final Logger LOG = LoggerFactory.getLogger(PasswordRecovery.class);
    private final AuthSettings settings;
    private final ObjectProvider<JavaMailSender> mail;
    private final Accounts accounts;
    private final String smtpHost;
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(32));

    PasswordRecovery(AuthSettings settings, ObjectProvider<JavaMailSender> mail, Accounts accounts,
                     @Value("${spring.mail.host:}") String smtpHost) {
        this.settings = settings;
        this.mail = mail;
        this.accounts = accounts;
        this.smtpHost = smtpHost;
    }

    boolean enabled() {
        return settings.recoveryEnabled() && !settings.mailFrom().isBlank() && !smtpHost.isBlank()
                && mail.getIfAvailable() != null;
    }

    void request(String email) {
        if (!enabled()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        try {
            worker.execute(() -> send(email));
        } catch (RejectedExecutionException busy) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        }
    }

    private void send(String email) {
        try {
            String token = Tokens.create();
            String hash = Tokens.hash(token);
            if (!accounts.issueReset(email, hash)) return;
            var message = new SimpleMailMessage();
            message.setFrom(settings.mailFrom());
            message.setTo(email);
            message.setSubject("Restablece tu contraseña de Bicho Technologies");
            message.setText("Este enlace vence en 20 minutos. Si no pediste el cambio, ignora este correo.\n\n"
                    + settings.url("/?acceso#restablecer=" + token));
            mail.getObject().send(message);
        } catch (RuntimeException error) {
            LOG.warn("No se pudo completar la recuperación ({})", error.getClass().getSimpleName());
        }
    }

    @PreDestroy
    void stop() {
        worker.shutdownNow();
    }
}
