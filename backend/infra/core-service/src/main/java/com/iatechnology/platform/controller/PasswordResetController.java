package com.iatechnology.platform.controller;

import com.iatechnology.platform.entity.User;
import com.iatechnology.platform.repository.UserRepository;
import com.iatechnology.platform.security.ResetToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Réinitialisation du mot de passe par e-mail (cahier des charges §4.1). Débit limité par AuthRateLimitFilter. */
@RestController
@RequestMapping("/api/v1/auth")
public class PasswordResetController {

    private static final Logger LOG = LoggerFactory.getLogger(PasswordResetController.class);
    private static final long TTL_SECONDS = 30 * 60;

    private final ResetToken tokens;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String frontendUrl;
    private final String from;
    private final boolean logLink;

    public PasswordResetController(@Value("${app.jwt.secret}") String secret,
                                   UserRepository users, PasswordEncoder passwordEncoder,
                                   ObjectProvider<JavaMailSender> mailSender,
                                   @Value("${app.frontend-url:http://localhost:4200}") String frontendUrl,
                                   @Value("${app.mail.from:}") String from,
                                   @Value("${app.reset.log-link:false}") boolean logLink) {
        this.tokens = new ResetToken(secret);
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
        this.from = from;
        this.logLink = logLink;
    }

    public record ForgotRequest(String email) {}

    public record ResetRequest(String token, String password) {}

    /** Réponse identique que le compte existe ou non ; l'envoi se fait en arrière-plan. */
    @PostMapping("/forgot-password")
    public Map<String, String> forgot(@RequestBody ForgotRequest request) {
        users.findByEmail(String.valueOf(request.email()).trim()).ifPresent(this::send);
        return Map.of("message", "Si un compte correspond à cette adresse, un lien vient d'être envoyé.");
    }

    @PostMapping("/reset-password")
    public Map<String, String> reset(@RequestBody ResetRequest request) {
        if (request.password() == null || request.password().length() < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères.");
        }
        User user = tokens.email(request.token())
                .flatMap(users::findByEmail)
                .filter(u -> tokens.isValid(request.token(), u.getPassword(), Instant.now().getEpochSecond()))
                .orElseThrow(() -> new IllegalArgumentException("Lien invalide ou expiré. Refaites une demande."));
        user.setPassword(passwordEncoder.encode(request.password()));
        users.save(user);
        return Map.of("message", "Mot de passe modifié. Vous pouvez vous connecter.");
    }

    private void send(User user) {
        // Le jeton est placé après « # » : il n'est pas envoyé au serveur web ni écrit dans ses journaux.
        String link = frontendUrl + "/reset-password#"
                + tokens.create(user.getEmail(), user.getPassword(), Instant.now().getEpochSecond() + TTL_SECONDS);
        if (logLink) {
            LOG.warn("Mode démonstration (app.reset.log-link) : {}", link);
        }
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            LOG.warn("SMTP non configuré : e-mail de réinitialisation non envoyé.");
            return;
        }
        SimpleMailMessage mail = new SimpleMailMessage();
        if (!from.isBlank()) {
            mail.setFrom(from);
        }
        mail.setTo(user.getEmail());
        mail.setSubject("Réinitialisation de votre mot de passe LIMTIC");
        mail.setText("Pour choisir un nouveau mot de passe (lien valable 30 minutes) :\n" + link
                + "\n\nSi vous n'êtes pas à l'origine de cette demande, ignorez ce message.");
        CompletableFuture.runAsync(() -> sender.send(mail))
                .exceptionally(e -> {
                    LOG.error("Échec de l'envoi de l'e-mail de réinitialisation", e);
                    return null;
                });
    }
}
