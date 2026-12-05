package com.iatechnology.platform.service;

import com.iatechnology.platform.entity.Campagne;
import com.iatechnology.platform.entity.Chercheur;
import com.iatechnology.platform.entity.StatutCampagne;
import com.iatechnology.platform.entity.StatutMembre;
import com.iatechnology.platform.repository.AuditLogRepository;
import com.iatechnology.platform.repository.CampagneRepository;
import com.iatechnology.platform.repository.ChercheurRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Set;

/**
 * Relances RA-17 : e-mail aux chercheurs actifs 14, 7 et 1 jours avant l'échéance de saisie d'une campagne ouverte.
 * Chaque relance est inscrite au journal d'audit, ce qui empêche un second envoi le même jour (ou après redémarrage).
 */
@Service
@RequiredArgsConstructor
public class RappelService {

    private static final Logger LOG = LoggerFactory.getLogger(RappelService.class);
    private static final Set<Long> JOURS = Set.of(14L, 7L, 1L);

    private final CampagneRepository campagnes;
    private final ChercheurRepository chercheurs;
    private final AuditLogRepository auditLogs;
    private final AuditLogService audit;
    private final MailService mail;

    @Scheduled(cron = "${app.rappels.cron:0 0 8 * * *}")
    public void quotidien() {
        executer(LocalDate.now());
    }

    /** @return nombre d'e-mails envoyés. */
    public int executer(LocalDate today) {
        int sent = 0;
        for (Campagne c : campagnes.findByStatut(StatutCampagne.SAISIE_OUVERTE)) {
            if (c.getDateEcheance() == null) {
                continue;
            }
            long days = ChronoUnit.DAYS.between(today, c.getDateEcheance());
            String marker = "J-" + days;
            if (!JOURS.contains(days)
                    || auditLogs.existsByActionAndEntityNameAndDetails("RAPPEL_RA17", "Campagne#" + c.getId(), marker)) {
                continue;
            }
            for (Chercheur ch : chercheurs.findAll()) {
                if (ch.getStatut() != StatutMembre.ACTIF || ch.getEmail() == null || ch.getEmail().isBlank()) {
                    continue;
                }
                try {
                    mail.send(ch.getEmail(), "Rapport d'activité " + c.getAnnee() + " : échéance dans " + days + " jour(s)",
                            "Bonjour " + ch.getPrenom() + " " + ch.getNom() + ",\n\nLa saisie du rapport d'activité "
                                    + c.getAnnee() + " se termine le " + c.getDateEcheance()
                                    + ". Pensez à déclarer et soumettre vos activités.\n", null);
                    sent++;
                } catch (RuntimeException e) {
                    LOG.warn("Relance non envoyée à la fiche chercheur {} : {}", ch.getId(), e.getMessage());
                }
            }
            audit.logAction("RAPPEL_RA17", "Campagne#" + c.getId(), "System", marker);
        }
        return sent;
    }
}
