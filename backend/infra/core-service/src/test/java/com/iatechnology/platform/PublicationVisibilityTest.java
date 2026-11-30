package com.iatechnology.platform;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.iatechnology.platform.entity.Chercheur;
import com.iatechnology.platform.entity.Publication;
import com.iatechnology.platform.entity.StatutPublication;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PublicationVisibilityTest {

    private static Publication publication(long id, String titre, StatutPublication statut) {
        Publication p = new Publication();
        p.setId(id);
        p.setTitre(titre);
        p.setStatut(statut);
        return p;
    }

    @Test
    void draftsNeverAppearInResearcherJson() throws Exception {
        Chercheur c = new Chercheur();
        c.setNom("Exemple");
        c.setPublications(Set.of(publication(1, "TITRE_PUBLIE", StatutPublication.PUBLIE),
                publication(2, "TITRE_BROUILLON", StatutPublication.BROUILLON),
                publication(3, "TITRE_SOUMIS", StatutPublication.SOUMIS),
                publication(4, "TITRE_ANCIEN", null)));
        String json = new ObjectMapper().registerModule(new JavaTimeModule()).writeValueAsString(c);
        assertTrue(json.contains("TITRE_PUBLIE"));
        assertTrue(json.contains("TITRE_ANCIEN"));
        assertFalse(json.contains("TITRE_BROUILLON"));
        assertFalse(json.contains("TITRE_SOUMIS"));
    }
}
