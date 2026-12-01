package com.iatechnology.platform;

import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.entity.Publication.TypePublication;
import com.iatechnology.platform.repository.*;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Seeds the database on start-up. Everything is idempotent: nothing is inserted
 * when the data already exists, so restarting the application is always safe.
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final ActualiteRepository actualiteRepository;
    private final ProjetMisEnAvantRepository projetRepository;
    private final UserRepository userRepository;
    private final DomaineRepository domaineRepository;
    private final ChercheurRepository chercheurRepository;
    private final PublicationRepository publicationRepository;
    private final PasswordEncoder passwordEncoder;
    private final PlatformTransactionManager transactionManager;

    @Value("${app.seed.admin-email}")
    private String adminEmail;
    @Value("${app.seed.admin-username}")
    private String adminUsername;
    @Value("${app.seed.admin-password}")
    private String adminPassword;
    @Value("${app.seed.moderator-email}")
    private String moderatorEmail;
    @Value("${app.seed.moderator-username}")
    private String moderatorUsername;
    @Value("${app.seed.moderator-password}")
    private String moderatorPassword;
    @Value("${app.seed.sample-data:true}")
    private boolean seedSampleData;

    @Override
    public void run(String... args) throws Exception {

        createUserIfMissing(adminUsername, adminEmail, adminPassword, "Admin", "Plateforme", Role.SUPER_ADMIN);
        // Installations existantes : le compte admin initial devient super-administrateur s'il n'y en a aucun.
        if (userRepository.findAll().stream().noneMatch(u -> u.getRole() == Role.SUPER_ADMIN)) {
            userRepository.findByEmail(adminEmail).ifPresent(u -> {
                u.setRole(Role.SUPER_ADMIN);
                userRepository.save(u);
            });
        }
        createUserIfMissing(moderatorUsername, moderatorEmail, moderatorPassword, "Modérateur", "Plateforme", Role.MODERATEUR);

        if (actualiteRepository.count() == 0) {
            actualiteRepository.save(Actualite.builder().titre("Nouveau partenariat NLP").categorie(CategorieActualite.ACTUALITE).estEpingle(true).visible(true).contenu("Détails concernant notre nouveau partenariat.").auteur("moderateur").build());
            actualiteRepository.save(Actualite.builder().titre("Conférence IA 2025").categorie(CategorieActualite.ANNONCE).estEpingle(false).visible(true).contenu("Nous animerons une grande conférence cette année.").auteur("moderateur").build());
            actualiteRepository.save(Actualite.builder().titre("Projet Vision IA lancé").categorie(CategorieActualite.PROJET_RECENT).estEpingle(true).visible(true).contenu("La version beta est officiellement en ligne.").auteur("admin").build());
        }

        if (projetRepository.count() == 0) {
            projetRepository.save(ProjetMisEnAvant.builder().titre("Détection d'objets temps réel").ordre(1).actif(true).description("Test").ajoutePar("admin").build());
            projetRepository.save(ProjetMisEnAvant.builder().titre("Analyse de sentiment NLP").ordre(2).actif(true).description("Test").ajoutePar("admin").build());
        }

        boolean researchTablesEmpty = domaineRepository.count() == 0
                && chercheurRepository.count() == 0
                && publicationRepository.count() == 0;

        if (seedSampleData && researchTablesEmpty) {
            // One transaction so the entities stay managed while their many-to-many links are created
            // (saving them one by one would hit "detached entity passed to persist").
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> seedResearchData());
        } else if (domaineRepository.count() == 0) {
            seedOfficialAxes();
        }
    }

    /** Les 4 axes officiels du laboratoire, tels qu'ils figurent dans le rapport d'activité 2025. */
    private void seedOfficialAxes() {
        LocalDate today = LocalDate.now();
        String[][] axes = {
                {"Modélisation et optimisation des problèmes informatiques",
                        "Modélisation, optimisation et résolution de problèmes informatiques complexes."},
                {"Reconnaissance de la parole, imagerie et extraction des connaissances",
                        "Reconnaissance de la parole, analyse d'images (vision par ordinateur, imagerie médicale et satellitaire) et extraction de connaissances."},
                {"Indexation d'information multi-source",
                        "Structuration, description et recherche d'information visuelle et textuelle (images, vidéos, documents)."},
                {"Intelligence artificielle",
                        "Apprentissage automatique et profond, représentation des connaissances, aide à la décision."}
        };
        for (String[] a : axes) {
            domaineRepository.save(Domaine.builder().nom(a[0]).description(a[1]).dateCreation(today).build());
        }
        log.info("Axes de recherche officiels créés ({}).", axes.length);
    }

    private void createUserIfMissing(String username, String email, String rawPassword,
                                     String nom, String prenom, Role role) {
        if (userRepository.existsByEmail(email) || userRepository.existsByUsername(username)) {
            return;
        }
        userRepository.save(User.builder()
                .username(username)
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .nom(nom)
                .prenom(prenom)
                .role(role)
                .build());
        log.info("Compte {} créé : {}", role, email);
    }

    private void seedResearchData() {
        LocalDate today = LocalDate.now();

        Domaine ia = domaineRepository.save(Domaine.builder().nom("Intelligence Artificielle")
                .description("Étude et conception de systèmes intelligents.").dateCreation(today).build());
        Domaine ml = domaineRepository.save(Domaine.builder().nom("Machine Learning")
                .description("Apprentissage automatique à partir de données.").dateCreation(today).build());
        Domaine cv = domaineRepository.save(Domaine.builder().nom("Computer Vision")
                .description("Analyse et compréhension d'images numériques.").dateCreation(today).build());
        Domaine nlp = domaineRepository.save(Domaine.builder().nom("Natural Language Processing")
                .description("Traitement et compréhension du langage naturel par les machines.").dateCreation(today).build());
        domaineRepository.save(Domaine.builder().nom("Cybersécurité")
                .description("Protection des systèmes et données par l'IA.").dateCreation(today).build());

        Chercheur dupont = chercheurRepository.save(Chercheur.builder()
                .nom("Dupont").prenom("Jean").email("jean.dupont@example.com").specialite("Deep Learning")
                .biographie("Expert en réseaux de neurones profonds.")
                .domaines(new HashSet<>(List.of(ia, ml))).build());
        Chercheur martin = chercheurRepository.save(Chercheur.builder()
                .nom("Martin").prenom("Sophie").email("sophie.martin@example.com").specialite("Computer Vision")
                .biographie("Chercheuse spécialisée en analyse d'images médicales.")
                .domaines(new HashSet<>(List.of(ia, cv))).build());
        Chercheur lefebvre = chercheurRepository.save(Chercheur.builder()
                .nom("Lefebvre").prenom("Luc").email("luc.lefebvre@example.com").specialite("NLP")
                .biographie("Spécialiste en génération de texte et traduction automatique.")
                .domaines(new HashSet<>(List.of(ia, nlp))).build());

        publicationRepository.save(publication("Avancées en Deep Learning",
                "Une étude sur les nouvelles architectures de réseaux de neurones profonds, de leur entraînement et de leurs applications.",
                LocalDate.of(2025, 1, 15), TypePublication.ARTICLE, "deep learning, réseaux de neurones, architectures", ml, Set.of(dupont)));
        publicationRepository.save(publication("Reconnaissance faciale éthique",
                "Comment la vision par ordinateur peut analyser les visages en respectant la vie privée et les contraintes éthiques.",
                LocalDate.of(2025, 2, 10), TypePublication.CONFERENCE, "vision par ordinateur, reconnaissance faciale, éthique", cv, Set.of(martin)));
        publicationRepository.save(publication("Traduction automatique temps réel",
                "Modèle performant pour la traduction multilingue instantanée basé sur des transformers.",
                LocalDate.of(2025, 3, 5), TypePublication.RAPPORT, "traduction automatique, transformers, NLP", nlp, Set.of(lefebvre)));
        publicationRepository.save(publication("Segmentation d'images médicales par apprentissage profond",
                "Des réseaux convolutifs pour segmenter automatiquement des tumeurs sur des images IRM.",
                LocalDate.of(2025, 4, 22), TypePublication.ARTICLE, "segmentation, IRM, deep learning, imagerie médicale", cv, Set.of(martin, dupont)));

        log.info("Données de démonstration insérées (domaines, chercheurs, publications).");
    }

    private Publication publication(String titre, String resume, LocalDate date, TypePublication type,
                                    String motsCles, Domaine domaine, Set<Chercheur> auteurs) {
        return Publication.builder()
                .titre(titre).resume(resume).datePublication(date).type(type).motsCles(motsCles)
                .domaine(domaine).chercheurs(new HashSet<>(auteurs)).build();
    }
}
