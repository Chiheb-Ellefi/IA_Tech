package com.iatechnology.platform.controller;

import com.iatechnology.platform.entity.Parametres;
import com.iatechnology.platform.entity.User;
import com.iatechnology.platform.repository.ParametresRepository;
import com.iatechnology.platform.service.AuditLogService;
import com.iatechnology.platform.service.MailService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Paramètres globaux du site (§4.3.6). Lecture publique (sans SMTP), modification par le super-administrateur. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ParametresController {

    private static final Pattern COLOR = Pattern.compile("^#[0-9a-fA-F]{6}$");
    private static final Pattern URL = Pattern.compile("^(https?://|/|assets/).*");

    private final ParametresRepository repository;
    private final MailService mail;
    private final AuditLogService audit;

    @GetMapping("/public/parametres")
    public Map<String, Object> publics() {
        Parametres p = current();
        Map<String, Object> m = new HashMap<>();
        m.put("nomLabo", p.getNomLabo());
        m.put("description", p.getDescription());
        m.put("logoUrl", p.getLogoUrl());
        m.put("couleurPrincipale", p.getCouleurPrincipale());
        m.put("seoTitre", p.getSeoTitre());
        m.put("seoDescription", p.getSeoDescription());
        m.put("seoMotsCles", p.getSeoMotsCles());
        m.put("contactEmail", p.getContactEmail());
        m.put("contactTelephone", p.getContactTelephone());
        m.put("contactAdresse", p.getContactAdresse());
        m.put("reseaux", p.getReseaux());
        m.put("iaExterneActive", Boolean.TRUE.equals(p.getIaExterneActive()));
        return m;
    }

    @GetMapping("/admin/parametres")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> admin() {
        Parametres p = current();
        Map<String, Object> m = publics();
        m.put("smtpHost", p.getSmtpHost());
        m.put("smtpPort", p.getSmtpPort());
        m.put("smtpUtilisateur", p.getSmtpUtilisateur());
        m.put("smtpExpediteur", p.getSmtpExpediteur());
        m.put("smtpStarttls", p.getSmtpStarttls());
        m.put("smtpMotDePasseDefini", p.getSmtpMotDePasse() != null && !p.getSmtpMotDePasse().isEmpty());
        m.put("emailConfigure", mail.configured());
        return m;
    }

    @PutMapping("/admin/parametres")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, Object> save(@RequestBody Map<String, Object> body) {
        Parametres p = current();
        p.setNomLabo(text(body, "nomLabo", 150));
        p.setDescription(text(body, "description", 500));
        p.setLogoUrl(checked(text(body, "logoUrl", 500), URL, "Adresse du logo invalide."));
        p.setCouleurPrincipale(checked(text(body, "couleurPrincipale", 7), COLOR, "Couleur attendue au format #RRGGBB."));
        p.setSeoTitre(text(body, "seoTitre", 150));
        p.setSeoDescription(text(body, "seoDescription", 300));
        p.setSeoMotsCles(text(body, "seoMotsCles", 300));
        p.setContactEmail(text(body, "contactEmail", 120));
        p.setContactTelephone(text(body, "contactTelephone", 40));
        p.setContactAdresse(text(body, "contactAdresse", 300));
        p.setReseaux(text(body, "reseaux", 3000));
        p.setSmtpHost(text(body, "smtpHost", 150));
        Object port = body.get("smtpPort");
        p.setSmtpPort(port == null || port.toString().isBlank() ? null : Integer.valueOf(port.toString()));
        p.setSmtpUtilisateur(text(body, "smtpUtilisateur", 150));
        p.setSmtpExpediteur(text(body, "smtpExpediteur", 150));
        p.setSmtpStarttls(!Boolean.FALSE.equals(body.get("smtpStarttls")));
        p.setIaExterneActive(Boolean.TRUE.equals(body.get("iaExterneActive")));
        // Mot de passe : vide = inchangé ; « effacerMotDePasse » pour le supprimer.
        String password = text(body, "smtpMotDePasse", 300);
        if (password != null) {
            p.setSmtpMotDePasse(password);
        } else if (Boolean.TRUE.equals(body.get("effacerMotDePasse"))) {
            p.setSmtpMotDePasse(null);
        }
        repository.save(p);
        audit.logAction("UPDATE", "Parametres", AuditLogService.currentUser());
        return admin();
    }

    /** Envoie un e-mail de test à l'adresse du super-administrateur connecté. */
    @PostMapping("/admin/parametres/test-email")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, String> testMail(Authentication auth) {
        String to = ((User) auth.getPrincipal()).getEmail();
        try {
            mail.send(to, "Test d'envoi — site du laboratoire", "Le serveur d'e-mail est correctement configuré.", null);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Échec de l'envoi : " + e.getMessage());
        }
        return Map.of("message", "E-mail de test envoyé à " + to + ".");
    }

    private Parametres current() {
        return repository.findById(1L).orElseGet(Parametres::new);
    }

    private static String text(Map<String, Object> body, String key, int max) {
        Object v = body.get(key);
        if (v == null || v.toString().isBlank()) {
            return null;
        }
        String s = v.toString().trim();
        if (s.length() > max) {
            throw new IllegalArgumentException("Champ « " + key + " » trop long (" + max + " caractères au plus).");
        }
        return s;
    }

    private static String checked(String value, Pattern pattern, String message) {
        if (value != null && !pattern.matcher(value).matches()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}
