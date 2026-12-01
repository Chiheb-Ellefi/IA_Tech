package com.iatechnology.platform.service;

import com.iatechnology.platform.entity.Parametres;
import com.iatechnology.platform.repository.ParametresRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;

import java.util.Properties;

/**
 * Envoi d'e-mails : serveur SMTP des paramètres du site s'il est renseigné (§4.3.6),
 * sinon configuration Spring (variables SPRING_MAIL_*).
 */
@Service
public class MailService {

    private final ParametresRepository parametres;
    private final ObjectProvider<JavaMailSender> springSender;
    private final String defaultFrom;

    public MailService(ParametresRepository parametres, ObjectProvider<JavaMailSender> springSender,
                       @Value("${app.mail.from:}") String defaultFrom) {
        this.parametres = parametres;
        this.springSender = springSender;
        this.defaultFrom = defaultFrom;
    }

    public boolean configured() {
        Parametres p = parametres.findById(1L).orElse(null);
        return (p != null && notBlank(p.getSmtpHost())) || springSender.getIfAvailable() != null;
    }

    /** @throws IllegalStateException si aucun serveur n'est configuré. */
    public void send(String to, String subject, String text, String replyTo) {
        Parametres p = parametres.findById(1L).orElse(null);
        JavaMailSender sender = p != null && notBlank(p.getSmtpHost()) ? fromSettings(p) : springSender.getIfAvailable();
        if (sender == null) {
            throw new IllegalStateException("Serveur d'e-mail non configuré (Paramètres du site > SMTP).");
        }
        SimpleMailMessage mail = new SimpleMailMessage();
        String from = p != null && notBlank(p.getSmtpExpediteur()) ? p.getSmtpExpediteur() : defaultFrom;
        if (notBlank(from)) {
            mail.setFrom(from);
        }
        if (notBlank(replyTo)) {
            mail.setReplyTo(replyTo);
        }
        mail.setTo(to);
        mail.setSubject(subject);
        mail.setText(text);
        sender.send(mail);
    }

    private static JavaMailSender fromSettings(Parametres p) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(p.getSmtpHost());
        sender.setPort(p.getSmtpPort() != null ? p.getSmtpPort() : 587);
        sender.setDefaultEncoding("UTF-8");
        Properties props = sender.getJavaMailProperties();
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        if (notBlank(p.getSmtpUtilisateur())) {
            sender.setUsername(p.getSmtpUtilisateur());
            sender.setPassword(p.getSmtpMotDePasse());
            props.put("mail.smtp.auth", "true");
        }
        props.put("mail.smtp.starttls.enable", String.valueOf(!Boolean.FALSE.equals(p.getSmtpStarttls())));
        return sender;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
