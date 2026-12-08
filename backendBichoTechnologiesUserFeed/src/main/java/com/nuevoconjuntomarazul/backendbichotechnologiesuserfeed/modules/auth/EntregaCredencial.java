package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
class EntregaCredencial {
    private final ObjectProvider<JavaMailSender> mail;
    private final boolean enabled;
    private final String from;

    EntregaCredencial(ObjectProvider<JavaMailSender> mail,
            @Value("${bicho.auth.entrega-credencial-correo:false}") boolean enabled,
            @Value("${bicho.auth.mail-from:}") String from) {
        this.mail = mail;
        this.enabled = enabled;
        this.from = from;
    }

    boolean enviar(String email, String password) {
        if (!enabled || from.isBlank()) return false;
        var sender = mail.getIfAvailable();
        if (sender == null) return false;
        try {
            var message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(email);
            message.setSubject("Acceso a Bicho Technologies");
            message.setText("Tu contraseña inicial de Bicho Technologies es: " + password);
            sender.send(message);
            return true;
        } catch (MailException failure) {
            LoggerFactory.getLogger(getClass()).warn("Falló la entrega de una credencial de alta.");
            return false;
        }
    }
}
