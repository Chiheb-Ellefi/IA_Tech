package com.iatechnology.platform.controller;

import com.iatechnology.platform.repository.ParametresRepository;
import com.iatechnology.platform.security.Captcha;
import com.iatechnology.platform.service.MailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.regex.Pattern;

/** Formulaire de contact (§3.9) : captcha, champ piège, débit limité par AuthRateLimitFilter. */
@RestController
@RequestMapping("/api/public")
public class ContactController {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final Captcha captcha;
    private final MailService mail;
    private final ParametresRepository parametres;

    public ContactController(@Value("${app.jwt.secret}") String secret, MailService mail, ParametresRepository parametres) {
        this.captcha = new Captcha(secret);
        this.mail = mail;
        this.parametres = parametres;
    }

    public record Message(String nom, String email, String sujet, String message,
                          String captchaJeton, String captchaReponse, String site) {}

    @GetMapping("/captcha")
    public Captcha.Challenge nouveau() {
        return captcha.create(Instant.now().getEpochSecond() + 15 * 60);
    }

    @PostMapping("/contact")
    public Map<String, String> envoyer(@RequestBody Message m) {
        if (m.captchaJeton() == null || m.captchaReponse() == null
                || !captcha.check(m.captchaJeton(), m.captchaReponse(), Instant.now().getEpochSecond())) {
            throw new IllegalArgumentException("Réponse au calcul incorrecte ou expirée.");
        }
        String ok = "Message envoyé. Nous vous répondrons dès que possible.";
        if (m.site() != null && !m.site().isBlank()) {
            return Map.of("message", ok);   // champ invisible rempli : robot, rien n'est envoyé
        }
        String nom = required(m.nom(), 100, "nom"), sujet = required(m.sujet(), 150, "sujet");
        String email = required(m.email(), 120, "e-mail"), texte = required(m.message(), 5000, "message");
        if (!EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Adresse e-mail invalide.");
        }
        String to = parametres.findById(1L).map(p -> p.getContactEmail()).orElse(null);
        if (to == null || to.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Adresse de contact du laboratoire non renseignée.");
        }
        try {
            mail.send(to, "[Contact site] " + sujet.replaceAll("[\\r\\n]", " "),
                    "De : " + nom + " <" + email + ">\n\n" + texte, email);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Envoi impossible pour le moment. Écrivez directement à " + to + ".");
        }
        return Map.of("message", ok);
    }

    private static String required(String value, int max, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Champ obligatoire : " + field + ".");
        }
        if (value.length() > max) {
            throw new IllegalArgumentException("Champ trop long : " + field + ".");
        }
        return value.trim();
    }
}
