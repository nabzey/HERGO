package com.hergo.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envoi des emails transactionnels. Si le SMTP n'est pas configuré (SMTP_USER vide),
 * l'envoi est ignoré : c'est le mode simulé du prototype.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String smtpUser;

    @Value("${app.mail-from:no-reply@hergo.sn}")
    private String from;

    /** Développement uniquement : sans SMTP, affiche le code dans les journaux pour pouvoir tester. */
    @Value("${app.mail.dev-log:false}")
    private boolean devLog;

    public void sendOtp(String to, String firstName, String otp) {
        if (devLog && (smtpUser == null || smtpUser.isBlank())) {
            log.warn("[MODE DÉVELOPPEMENT] Code de réinitialisation pour {} : {}", to, otp);
            return;
        }
        send(to, "HERGO - Code de réinitialisation",
            "Bonjour " + firstName + ",\n\nVotre code de réinitialisation est : " + otp
                + "\nIl expire dans 15 minutes.\n\nL'équipe HERGO");
    }

    private void send(String to, String subject, String body) {
        if (smtpUser == null || smtpUser.isBlank()) {
            // Ne jamais journaliser le contenu (il contient l'OTP)
            log.info("SMTP non configuré : email « {} » non envoyé.", subject);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (MailException e) {
            log.warn("Échec d'envoi de l'email « {} » : {}", subject, e.getMessage());
        }
    }
}
