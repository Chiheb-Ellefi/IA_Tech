Université de Tunis El Manar
Institut Supérieur d'Informatique d'El Manar
CAHIER DES CHARGES
Site Web du Laboratoire de Recherche
LIMTIC
Laboratoire d'Informatique, Modélisation et Traitement de l'Information et de la Connaissance
Version 3.0 – Partie 2 : rapport d'activité téléchargeable · Partie 3 : moteur de recherche documentaire
Encadrant | Mohamed Sahbi Bahroun
Destinataires | Étudiants 2e année Ingénierie des Logiciels (IDL)
Établissement | Institut Supérieur d'Informatique d'El Manar
Année univ. | 2026 – 2027
Version | 3.0
Statut | Document de référence pour la réalisation du projet
Historique des versions
Version | Date | Contenu
1.0 | Année univ. 2024 – 2025 | Cahier des charges initial du site web (Partie 1).
2.0 | Septembre 2026 | Ajout de la Partie 2 : génération automatique du rapport d'activité annuel à partir de formulaires par catégorie. La Partie 1 est reprise sans modification de fond ; ses amendements sont listés en §20.2.
3.0 | Septembre 2026 | Ajout de la Partie 3 (moteur de recherche documentaire par le contenu : extraction de résumés, indexation, recherche lexicale et sémantique) et du téléchargement du rapport d'activité dans la Partie 2 (chapitre 17). Planning et critères d'évaluation consolidés au chapitre 33.
Guide de lecture
Partie 1 (chapitres 1 à 10) : socle du site web, repris de l'année 2024 – 2025 sans modification de fond.
Partie 2 (chapitres 11 à 21) : nouveau module de rapport d'activité (formulaires, règles, génération et téléchargement du rapport).
Partie 3 (chapitres 22 à 34) : nouveau moteur de recherche documentaire par le contenu (résumés, mots-clés, recherche lexicale et sémantique).
Le chapitre 20 indique comment la Partie 2 amende la Partie 1 ; le chapitre 33 consolide les impacts, le planning et l'évaluation des trois parties.
PARTIE 1 – SOCLE DU SITE WEB (REPRIS DE L'ANNÉE 2024 – 2025)
1. Présentation générale du projet
1.1 Contexte et commanditaire
Le laboratoire LIMTIC (Laboratoire d'Informatique, Modélisation et Traitement de l'Information et de la Connaissance), rattaché à l'Institut Supérieur d'Informatique d'El Manar (ISI) de l'Université de Tunis El Manar, souhaite disposer d'un site web institutionnel moderne. Ce site a pour vocation de valoriser les activités scientifiques du laboratoire, d'assurer une visibilité internationale de ses chercheurs et de centraliser la gestion de ses ressources.
1.2 Objectifs du projet
Offrir une vitrine numérique professionnelle au laboratoire LIMTIC.
Référencer et mettre en avant les chercheurs permanents, les doctorants et les étudiants en mastère.
Publier et classer les productions scientifiques (journaux, conférences nationales et internationales) avec leur score ou classement.
Présenter les axes de recherche du laboratoire et ceux de chaque chercheur.
Gérer les événements scientifiques (journées, conférences, séminaires) avec photos et descriptions.
Fournir une interface d'administration complète et sécurisée pour la gestion de l'ensemble des contenus.
1.3 Périmètre du projet
Ce cahier des charges concerne la conception, le développement et la mise en production d'un système web complet comprenant :
Un front-office public accessible à tout visiteur.
Un back-office (interface d'administration) réservé aux administrateurs et aux chercheurs authentifiés.
Une base de données relationnelle ou non-relationnelle pour la persistance des données.
Une API back-end pour les échanges de données entre le front-end et le serveur.
2. Parties prenantes
Rôle | Nom / Entité | Responsabilités
Commanditaire / Encadrant | Mohamed Sahbi Bahroun | Validation des besoins, recette fonctionnelle
Maître d'ouvrage | Laboratoire LIMTIC – ISI El Manar | Propriétaire du système, gestion du contenu
Maîtrise d'œuvre | Étudiants 2e année IDL | Conception, développement, tests, déploiement
Administrateur système | Directeur du laboratoire | Gestion des comptes, paramétrage global
Chercheur permanent | Membres LIMTIC | Mise à jour de leur page personnelle
Visiteur public | Tout internaute | Consultation du site en lecture seule
3. Besoins fonctionnels
3.1 Page d'accueil
La page d'accueil doit présenter :
Un en-tête institutionnel avec le logo du laboratoire et celui de l'ISI.
Un résumé de présentation du laboratoire LIMTIC.
Un accès rapide aux sections principales : chercheurs, publications, événements, axes de recherche.
Un fil d'actualités montrant les dernières publications et les prochains événements.
Un compteur de statistiques (nombre de chercheurs, publications, doctorants, projets en cours).
3.2 Page personnelle du directeur du laboratoire
Une page dédiée au directeur du laboratoire doit afficher :
Photo, titre, coordonnées institutionnelles.
Message de bienvenue et mot du directeur (texte riche, éditeur WYSIWYG).
Liens vers son profil académique (Google Scholar, ResearchGate, ORCID, etc.).
Liste de ses publications récentes et ses axes de recherche prioritaires.
Gestion de cette page depuis l'interface d'administration.
3.3 Gestion des chercheurs permanents
3.3.1 Liste des chercheurs
Une page de liste présente tous les chercheurs permanents avec :
Photo de profil, nom complet, grade, spécialité.
Filtres par axe de recherche, grade, statut (actif / retraité).
Lien vers la page personnelle de chaque chercheur.
3.3.2 Page personnelle d'un chercheur
Chaque chercheur dispose d'une page individuelle contenant :
Informations biographiques : photo, grade, bureau, e-mail institutionnel, téléphone.
Axes de recherche : liste des thématiques avec descriptions.
Onglet Publications, similaire à Google Scholar, affichant :
Titre, auteurs, venue (journal / conférence), année, DOI/lien PDF.
Score d'impact ou classement de la venue (IF, SNIP, Scimago Q1-Q4, CORE A*/A/B/C).
Nombre de citations (si renseigné manuellement ou via API externe).
Filtre par type (journal, conférence nat., conférence int.), par année.
Onglet Encadrements : doctorants et étudiants en mastère encadrés.
Liens vers profils externes (Google Scholar, ResearchGate, ORCID, LinkedIn).
Chaque chercheur peut modifier sa propre page après authentification.
3.4 Gestion des doctorants
Fiche : photo, nom, sujet de thèse, directeur(s) de thèse, date de début, état d'avancement.
Filtres par directeur de thèse, axe de recherche, année d'inscription.
Liste des publications associées au doctorant.
Statut : en cours / soutenu (avec date de soutenance et mention).
3.5 Gestion des étudiants en mastère
Fiche : photo, nom, sujet de mémoire, encadrant, promotion (année académique).
Statut : en cours / diplômé.
Affichage en liste avec filtres par encadrant et par promotion.
3.6 Axes de recherche du laboratoire
Page dédiée listant tous les axes de recherche officiels du laboratoire.
Chaque axe possède : intitulé, description détaillée, responsable(s), chercheurs membres.
Lien automatique vers les publications classées par axe.
Possibilité d'ajouter des projets de recherche associés à chaque axe.
3.7 Gestion des publications
3.7.1 Types de publications gérés
Type | Informations spécifiques
Article de journal | Nom du journal, volume, numéro, pages, DOI, facteur d'impact (IF), Scimago Quartile (Q1–Q4), SNIP
Conférence internationale | Nom de la conférence, lieu, pays, année, classement CORE (A*/A/B/C), indexation (IEEE, ACM, Scopus…)
Conférence nationale | Nom, lieu, année, comité d'organisation
Chapitre d'ouvrage | Titre de l'ouvrage, éditeur, ISBN, pages
Rapport technique | Numéro de rapport, institution
3.7.2 Champs communs à toutes les publications
Titre, liste des auteurs (internes et/ou externes), année, résumé (abstract).
Fichier PDF (upload), lien DOI ou URL externe.
Mots-clés, axes de recherche associés.
Score / classement de la venue : champ dédié avec source de référence (Scimago, CORE, etc.).
3.7.3 Page publications du site
Liste complète avec tri par année (décroissant par défaut), type, auteur, axe.
Recherche plein texte (titre, auteurs, mots-clés).
Affichage du classement de la venue sous forme de badge coloré (ex. Q1 en vert, CORE A* en or).
Export de la liste en BibTeX et en CSV.
3.8 Gestion des événements
Chaque événement contient : titre, type (conférence, journée de recherche, séminaire, atelier), date(s), lieu, description complète.
Galerie de photos avec légendes pour chaque événement.
Programme scientifique (texte riche ou fichier PDF téléchargeable).
Intervenants invités : nom, affiliation, titre de l'intervention.
Statut : à venir / passé (avec archivage automatique à la date d'échéance).
Page d'accueil affichant les prochains événements dans un widget « Agenda ».
3.9 Page de contact
Formulaire de contact avec champs : nom, e-mail, sujet, message, captcha.
Adresse postale, numéro de téléphone, carte Google Maps intégrée.
Liens vers les réseaux sociaux institutionnels du laboratoire.
4. Interface d'administration (Back-office)
4.1 Accès et sécurité
Authentification sécurisée par identifiant / mot de passe avec hachage bcrypt ou équivalent.
Mécanisme de réinitialisation de mot de passe par e-mail.
Protection contre les attaques CSRF et injection SQL / NoSQL.
Sessions avec expiration automatique configurable.
Journal d'audit (log des actions critiques : ajout, modification, suppression).
4.2 Gestion des rôles
Rôle | Permissions
Super-administrateur | Accès total : gestion des utilisateurs, paramètres globaux, toutes les entités
Administrateur | Gestion des chercheurs, publications, événements, doctorants, mastériens
Chercheur | Modification de sa propre fiche, ajout de ses publications et de ses encadrements
Visiteur authentifié | Lecture seule des contenus privés (usage futur)
4.3 Modules du back-office
4.3.1 Tableau de bord
Statistiques globales en temps réel : publications (par type), chercheurs, doctorants, mastériens, événements.
Alertes pour les contenus en attente de validation ou les événements prochains.
Accès rapide aux dernières modifications.
4.3.2 Gestion des membres
CRUD complet pour chercheurs permanents, doctorants et étudiants en mastère.
Import / export en CSV des listes de membres.
Activation / désactivation des comptes.
Affectation d'un rôle à chaque utilisateur.
4.3.3 Gestion des publications
Formulaire de saisie avec contrôle de saisie (validation côté client et serveur).
Champ de classement avec liste de référence (Scimago, CORE) ou saisie manuelle.
Upload de fichiers PDF avec aperçu.
Association à un ou plusieurs auteurs internes via liste déroulante.
Workflow de modération : brouillon → soumis → publié.
4.3.4 Gestion des événements
Formulaire de création avec éditeur de texte riche (TinyMCE ou Quill).
Galerie d'images : upload multiple, tri par glisser-déposer, légende par image.
Gestion du statut (à venir / en cours / terminé) avec mise à jour automatique selon la date.
4.3.5 Gestion des axes de recherche
Ajout, modification, suppression des axes de recherche.
Association de chercheurs à un axe.
4.3.6 Paramètres généraux
Configuration du nom du laboratoire, logo, couleurs du thème.
Gestion des métadonnées SEO (titre, description, mots-clés par page).
Paramétrage SMTP pour l'envoi de courriels.
5. Contraintes techniques
5.1 Liberté de choix technologique
Conformément à la consigne de l'encadrant, le choix des langages et frameworks est libre. Le tableau ci-dessous présente des options recommandées à titre indicatif, sans imposer un stack particulier.
Couche | Options possibles (non exhaustif)
Front-end | React.js, Vue.js, Angular, Next.js, HTML/CSS/JS vanilla
Back-end | Node.js (Express/NestJS), Python (Django/FastAPI/Flask), PHP (Laravel), Java (Spring Boot)
Base de données | PostgreSQL, MySQL, MongoDB, SQLite (développement)
Authentification | JWT, sessions serveur, OAuth2 (Google/GitHub) pour les chercheurs
Upload fichiers | Multer (Node), Django-storages, Amazon S3, stockage local
Éditeur riche | TinyMCE, Quill, CKEditor
Déploiement | Docker + Docker Compose, VPS institutionnel, Nginx / Apache
5.2 Exigences non fonctionnelles
5.2.1 Performance
Temps de chargement de la page d'accueil < 3 secondes sur connexion standard.
Pagination des listes (publications, membres) avec chargement côté serveur.
Mise en cache des contenus statiques (images, CSS, JS) avec en-têtes HTTP appropriés.
5.2.2 Sécurité
Communication HTTPS obligatoire en production (certificat SSL/TLS).
Validation et assainissement (sanitization) de toutes les entrées utilisateur.
Protection XSS, injection SQL/NoSQL, CSRF.
Stockage des mots de passe avec hachage fort (bcrypt, Argon2).
Limitation du débit (rate limiting) sur les routes d'authentification.
5.2.3 Accessibilité et compatibilité
Conformité WCAG 2.1 niveau AA (attributs alt, contrastes, navigation clavier).
Responsive Design : compatibilité mobile, tablette, desktop.
Support des navigateurs modernes : Chrome, Firefox, Edge, Safari (2 dernières versions majeures).
5.2.4 Internationalisation
Le site doit être disponible en français (langue principale).
Architecture i18n préparée pour un ajout ultérieur de l'anglais (chaînes de traduction externalisées).
6. Architecture logicielle recommandée
6.1 Architecture générale
L'architecture recommandée est une architecture trois tiers classique :
Couche présentation (front-end) : rendu de l'interface utilisateur, appels API REST.
Couche applicative (back-end / API) : logique métier, authentification, validation.
Couche données (base de données) : persistance, intégrité référentielle.
6.2 Modèle de données — Entités principales
Entité | Attributs principaux
User | id, nom, prénom, email, motDePasse, rôle, avatar, actif, créé_le
Chercheur | id (FK User), grade, spécialité, bureau, téléphone, orcid, googleScholarUrl, biographie
Doctorant | id, nom, prénom, sujet, directeurId (FK Chercheur), dateInscription, statut, mention
Masterien | id, nom, prénom, sujet, encadrantId (FK Chercheur), promotion, statut
AxeRecherche | id, intitulé, description, responsableId (FK Chercheur)
Publication | id, titre, type, année, résumé, doi, urlPdf, classement, source_classement
Auteur_Pub | publicationId, auteurInterne (FK Chercheur), auteurExterne (texte libre)
Journal | id, nom, facteurImpact, scimago_quartile, snip, issn
Conference | id, nom, acronyme, lieu, pays, année, classementCORE, indexation
Evenement | id, titre, type, dateDebut, dateFin, lieu, description, statut
Photo | id, événementId, url, légende, ordre
Contact_Message | id, nom, email, sujet, message, lu, créé_le
7. Maquettes fonctionnelles et parcours utilisateur
7.1 Parcours visiteur public
1.  Accueil → fil d'actualités, statistiques, prochains événements.
2.  Menu « Chercheurs » → liste filtrée → page personnelle du chercheur → liste de publications avec classements.
3.  Menu « Publications » → liste paginée, triable, exportable en BibTeX/CSV.
4.  Menu « Axes de recherche » → détail d'un axe → publications et membres associés.
5.  Menu « Événements » → calendrier / liste → détail d'un événement avec galerie photos.
6.  Menu « Contact » → formulaire sécurisé.
7.2 Parcours administrateur
1.  Connexion → tableau de bord (statistiques, alertes).
2.  Gestion membres : chercheurs / doctorants / mastériens → CRUD + import CSV.
3.  Gestion publications → saisie, classement, upload PDF, workflow brouillon → publié.
4.  Gestion événements → création, upload photos, programme.
5.  Gestion axes de recherche → CRUD, affectation des membres.
6.  Paramètres → identité, SEO, SMTP.
7.3 Parcours chercheur (accès partiel)
1.  Connexion → redirection vers sa propre fiche.
2.  Modification de ses informations biographiques.
3.  Ajout / modification de ses publications (soumission pour validation).
4.  Ajout d'encadrements (doctorants, mastériens).
8. Plan de travail et livrables
8.1 Phases du projet
Phase | Description | Durée estimée
1 – Analyse & Conception | Diagrammes UML (use cases, classes, séquences), wireframes, choix du stack | 2 semaines
2 – Mise en place | Initialisation du projet, configuration environnement, CI/CD basique, base de données | 1 semaine
3 – Développement back-end | API REST, authentification, CRUD toutes entités, sécurité | 4 semaines
4 – Développement front-end | Interface publique, pages chercheurs, publications, événements | 4 semaines
5 – Interface d'admin | Back-office complet, gestion des rôles, formulaires, dashboard | 3 semaines
6 – Intégration & Tests | Tests unitaires, tests d'intégration, tests de charge, correction des bugs | 2 semaines
7 – Déploiement & Recette | Mise en production, documentation, présentation au commanditaire | 1 semaine
8.2 Livrables attendus
Rapport d'analyse et de conception (UML complet, dictionnaire de données, wireframes).
Code source versionné (dépôt Git public ou privé, README détaillé).
Application déployée et accessible via URL.
Documentation technique (API, schéma de base de données, guide de déploiement).
Guide d'utilisation de l'interface d'administration.
Rapport de tests (cas de tests, résultats, taux de couverture).
Présentation finale (soutenance).
9. Critères d'évaluation
Critère | Pondération | Éléments évalués
Complétude fonctionnelle | 30 % | Toutes les fonctionnalités du cahier des charges sont implémentées et opérationnelles
Qualité technique | 25 % | Architecture propre, code lisible, sécurité, gestion des erreurs, tests
Interface utilisateur | 15 % | Ergonomie, responsive design, accessibilité, esthétique
Interface d'administration | 15 % | Complétude, intuitivité, gestion des rôles, journal d'audit
Documentation | 10 % | Rapport de conception, guide utilisateur, README
Présentation / Soutenance | 5 % | Clarté de l'exposé, démonstration, réponses aux questions
10. Annexes
Annexe A – Glossaire
Terme | Définition
LIMTIC | Laboratoire d'Informatique, Modélisation et Traitement de l'Information et de la Connaissance
ISI | Institut Supérieur d'Informatique d'El Manar
IDL | Ingénierie des Logiciels — spécialité de 2e cycle à l'ISI
CRUD | Create, Read, Update, Delete — opérations de base sur les données
API REST | Interface de programmation applicative respectant les contraintes REST
IF | Impact Factor — indicateur d'influence d'un journal scientifique
Scimago Q | Classement trimestriel (Q1–Q4) des journaux selon la base Scimago/Scopus
CORE | Computing Research & Education — classement des conférences en informatique (A*, A, B, C)
ORCID | Open Researcher and Contributor ID — identifiant unique de chercheur
WYSIWYG | What You See Is What You Get — éditeur visuel de texte riche
JWT | JSON Web Token — mécanisme d'authentification stateless
CSRF | Cross-Site Request Forgery — type d'attaque web
XSS | Cross-Site Scripting — type d'attaque web
SEO | Search Engine Optimization — optimisation pour les moteurs de recherche
Annexe B – Sources de classement des publications
Scimago Journal & Country Rank : https://www.scimagojr.com
CORE Conference Ranking : https://portal.core.edu.au/conf-ranks
Clarivate Web of Science (facteur d'impact) : https://jcr.clarivate.com
Scopus Source List : https://www.scopus.com/sources
Annexe C – Outils recommandés
Outil | Usage
Visual Studio Code / IntelliJ IDEA | Environnement de développement intégré
Git + GitHub / GitLab | Gestion de version et collaboration
Postman / Insomnia | Test des API REST
Figma / Balsamiq | Maquettes et wireframes
Docker + Docker Compose | Containerisation et déploiement reproductible
Jest / Pytest / JUnit | Tests unitaires et d'intégration
Swagger / OpenAPI | Documentation interactive de l'API
PARTIE 2 – MODULE « RAPPORT D'ACTIVITÉ ANNUEL » (SAISIE, GÉNÉRATION ET TÉLÉCHARGEMENT)
Cette partie complète le cahier des charges du site LIMTIC par une nouvelle fonctionnalité : la génération automatique du rapport d'activité annuel du laboratoire à partir des données saisies dans le site, au moyen de formulaires par catégorie. Elle s'appuie sur le rapport d'activité 2025 fourni par l'encadrant, dont chaque tableau devient la sortie d'un ou plusieurs formulaires. Le rapport produit est téléchargeable depuis le site (chapitre 17).
11. Présentation du module
11.1 Contexte et problème actuel
Chaque année, le laboratoire remet à la Direction Générale de la Recherche Scientifique (DGRS) du Ministère de l'Enseignement Supérieur et de la Recherche Scientifique un rapport d'activité normalisé, désigné ici « le rapport annuel ». Le rapport 2025 comprend une page d'identification de la structure, un résumé narratif, un tableau récapitulatif chiffré, puis des tableaux détaillés : composition de l'équipe, production scientifique, ouverture sur l'environnement et situation du budget.
Ces tableaux sont aujourd'hui remplis à la main à partir d'informations dispersées. Le travail est long et produit des incohérences, par exemple un total de publications qui diffère entre le récapitulatif et le bilan, ou une numérotation de rubriques qui change entre le résumé et le détail (voir l'Annexe D).
11.2 Objectifs
Remplacer la saisie manuelle du rapport par des formulaires du site, un par catégorie de tableau (membres, publications, thèses, conventions, budget, etc.).
Générer automatiquement, pour une année choisie, le rapport complet : tableaux détaillés, récapitulatif et totaux calculés à partir des mêmes données.
Saisir chaque donnée une seule fois : une publication, un événement ou un doctorant déjà présents dans le site alimentent le rapport sans ressaisie.
Garantir la cohérence : aucun total n'est saisi à la main et des contrôles de complétude s'exécutent avant la génération.
Mettre le rapport à disposition en téléchargement depuis le site (Word modifiable, PDF, Excel par tableau), en version provisoire à tout moment et en version finale à la clôture.
Conserver l'historique : chaque rapport clôturé est archivé et reproductible à l'identique.
11.3 Principe de fonctionnement
Figure 1 – Principe du module : formulaires par catégorie, données centralisées, génération du rapport.
Le déroulement d'une campagne annuelle comprend quatre étapes :
1.  Ouverture de la campagne par le super-administrateur pour une année de référence, avec une échéance de saisie et la date d'arrêté du budget.
2.  Saisie et validation : chaque acteur remplit les formulaires de sa catégorie ; l'administrateur valide ou rejette les enregistrements soumis.
3.  Contrôles et aperçu : le site signale les données manquantes ou incohérentes et affiche un aperçu du rapport, récapitulatif compris.
4.  Clôture, génération et archivage : le directeur verrouille la campagne, génère la version finale, la télécharge (Word modifiable, PDF) et en archive une copie immuable.
11.4 Périmètre
Inclus : les 18 formulaires du chapitre 14, les règles de calcul et de contrôle, la gestion des campagnes, la génération et le téléchargement du rapport en Word, PDF et Excel, l'import des données historiques (rapport 2025) et l'archivage des versions.
Exclus : le dépôt électronique du rapport auprès de la DGRS (le fichier est téléchargé puis transmis par la voie habituelle), la comptabilité budgétaire détaillée (le module ne stocke que les crédits disponibles et engagés par rubrique), la reconnaissance automatique de documents papier, et le calcul automatique des facteurs d'impact (traité en Partie 1, §3.7).
12. Acteurs et droits d'accès
Le module étend la gestion des rôles de la Partie 1 (§4.2). Le rapport contient des données personnelles (numéros de CIN) : il n'est jamais accessible aux visiteurs.
Rôle | Droits sur le module Rapport d'activité
Chercheur | Saisit et modifie ses propres enregistrements (publications, ouvrages, chapitres, brevets, encadrements de thèses et de mastères, projets qu'il coordonne), les soumet pour validation et suit leur statut. Ne voit pas les numéros de CIN des autres membres ; télécharge sa fiche d'activité individuelle (§17.6).
Administrateur | Crée et modifie les membres (CIN compris), les conventions et les événements organisés ; valide ou rejette les enregistrements soumis ; consulte l'aperçu global et les contrôles ; exporte les tableaux en CSV/Excel ; télécharge la version du rapport sans numéros de CIN (§17.4).
Super-administrateur / Directeur | Renseigne l'identité de la structure (F1), le résumé (F2) et le budget (F18) ; ouvre et clôture les campagnes ; verrouille les données ; génère et télécharge le rapport (versions provisoires et finales, avec ou sans CIN, §17.4) ; gère les gabarits, référentiels et tables de correspondance.
Visiteur | Aucun accès au module.
13. Structure du rapport et correspondance avec les formulaires
Le tableau suivant fait correspondre chaque rubrique du rapport 2025 au formulaire qui l'alimente. Les numéros sont ceux de la partie détaillée du rapport 2025 ; le module ne les code pas en dur (voir §17.1).
N° (détail 2025) | Rubrique du rapport | Formulaire | Mode de remplissage
— | Page de garde : identification de la structure | F1 | Automatique, pré-remplie
— | Résumé : historique du LR/UR (500 car. max) | F2 | Texte saisi
— | Résumé : thématiques essentielles de recherche | F2 + axes (§3.6) | Automatique depuis les axes, modifiable
— | Résumé : bilan global des activités (500 car. max) | F2 | Proposition automatique, modifiable
— | Tableau récapitulatif chiffré (rubriques I à IV) | Tous | Entièrement calculé
I-1 | Enseignants-chercheurs permanents, corps A | F3 | Liste calculée + total
I-1 | Enseignants-chercheurs permanents, corps B | F3 | Liste calculée + total
I-1 | Doctorants | F4 | Liste calculée + total
I-2 | Cadres équivalents au grade d'assistant | F5 | Liste calculée + total
I-3 | Étudiants en mastère de recherche | F6 | Liste calculée + total
II-1 | Publications impactées (JCR) | F7 | Liste calculée
II-2 | Ouvrages scientifiques | F8 | Liste calculée
II-3 | Chapitres d'ouvrage | F9 | Liste calculée
II-5 | Brevets d'invention | F10 | Liste calculée
II-6 | Obtentions végétales | F11 | Liste calculée
II-7 | Habilitations universitaires et agrégations HU | F12 | Liste calculée
II-8 | Thèses de doctorat soutenues | F13 | Générée depuis F4
II-9 | Mastères de recherche soutenus | F14 | Générée depuis F6
III-1 | Séminaires, journées et ateliers organisés | F15 | Depuis le module Événements
III-2 | Conventions avec des partenaires socio-économiques | F16 | Liste calculée
III-3 | Projets | F17 | Liste calculée
IV | Reliquat du budget arrêté au 31 octobre | F18 | Calculs par rubrique et total
14. Spécification des formulaires par catégorie
Chaque formulaire alimente un tableau du rapport. Les fiches ci-dessous précisent le tableau cible, les colonnes restituées, les acteurs et les champs. Légende de la colonne « Obl. » : O = obligatoire, N = facultatif, — = calculé par le système.
14.1 Champs communs à tous les formulaires
Champ | Type | Description
anneeReference | Entier | Année du rapport concerné ; par défaut celle de la campagne ouverte.
statut | Énumération | brouillon, soumis, validé, verrouillé (cycle de vie au chapitre 16).
creePar, creeLe, modifieLe | Référence, dates | Traçabilité de la saisie (journal d'audit, Partie 1 §4.1).
validePar, valideLe | Référence, date | Renseignés à la validation par l'administrateur.
motifRejet | Texte | Obligatoire en cas de rejet ; visible du déclarant.
14.2 Fiches des formulaires
F1 – Identité de la structure (page de garde)
Tableau cible | Page de garde du rapport
Colonnes du rapport | Université / Centre / EPS ; Établissement ; Dénomination LR/UR ; Code structure ; Chef LR/UR (nom, grade, fonction administrative) ; téléphone ; fax ; e-mail ; site web
Saisi par | Super-administrateur
Validé par | Directeur du laboratoire
Cardinalité | Enregistrement unique, revu à chaque campagne
Champ | Type | Obl. | Règles et remarques
Université / Centre de recherche / EPS | Liste (référentiel) | O | Pré-rempli : Université de Tunis El Manar.
Établissement | Liste (référentiel) | O | Libellé à harmoniser avec le référentiel officiel (cf. Annexe D, point 10).
Dénomination du LR/UR | Texte | O | Informatique, modélisation et traitement de l'information et de la connaissance.
Code de la structure | Texte | O | Format alphanumérique du type LRnnESnn.
Chef du LR/UR | Lien vers un membre | O | Par défaut le directeur du laboratoire (Partie 1, §3.2) ; grade et coordonnées repris de sa fiche.
Fonction administrative | Texte | N | 
Téléphone fixe / Fax | Texte | N | Format international (+216…).
E-mail | E-mail | O | Validation du format.
Site web du LR/UR | URL | O | Par défaut l'adresse publique du site LIMTIC (le rapport 2025 renvoie au site de l'institut).
F2 – Résumé des activités
Tableau cible | Résumé des activités du LR/UR
Colonnes du rapport | Historique ; Thématiques essentielles de recherche ; Bilan global des activités
Saisi par | Directeur du laboratoire
Validé par | Directeur du laboratoire
Cardinalité | Un enregistrement par campagne (reconduit de l'année précédente)
Champ | Type | Obl. | Règles et remarques
Historique du LR/UR | Texte long (500 car. max) | O | Compteur de caractères en direct, saisie bloquée au-delà de 500 ; texte reconduit d'une année sur l'autre, modifiable.
Thématiques essentielles | Axes (Partie 1, §3.6) + texte libre | O | Pré-rempli avec les intitulés des axes actifs ; restitué sous forme de liste.
Bilan global des activités | Texte long (500 car. max) | O | Proposition automatique reprenant les chiffres de l'année (thèses et mastères soutenus, publications impactées) ; modifiable ; avertissement si le texte contredit le récapitulatif (§15.3).
F3 – Enseignant-chercheur permanent (corps A et B)
Tableau cible | I-1 Enseignants-chercheurs permanents — Corps A et Corps B
Colonnes du rapport | Grade ; Nom et prénom ; N° CIN ; Établissement ; Université
Saisi par | Administrateur
Validé par | Administrateur
Cardinalité | Un enregistrement par membre (extension de la fiche Chercheur, Partie 1 §3.3)
Champ | Type | Obl. | Règles et remarques
Nom, prénom | Texte | O | Restitué sous la forme « NOM Prénom ».
N° CIN | Texte (8 chiffres) | O | Unique ; chiffré au repos ; jamais affiché sur le site public ni dans l'API publique (§18).
Grade | Liste (référentiel) | O | Ex. Professeur d'Enseignement Supérieur, Maître de Conférences, Maître Technologue, Maître Assistant, Technologue, Assistant Technologue.
Corps (A ou B) | Calculé | — | Déduit du grade par la table de correspondance modifiable (§15.4).
Établissement d'affectation | Liste (création possible) | O | Les membres viennent de nombreux établissements et universités (référentiel Etablissement).
Université | Calculé | — | Déduite de l'établissement.
Date d'entrée / Date de sortie | Date | O / N | Le membre figure au rapport de l'année N s'il est actif au moins un jour de l'année N.
Statut | Liste (actif, retraité…) | O | Repris de la Partie 1, §3.3.1.
F4 – Doctorant
Tableau cible | I-1 Doctorants (liste de la composition de l'équipe)
Colonnes du rapport | Nom et prénom ; N° CIN ; Établissement ; Université
Saisi par | Chercheur (directeur de thèse) ou Administrateur
Validé par | Administrateur
Cardinalité | Un enregistrement par doctorant (extension de la Partie 1, §3.4)
Champ | Type | Obl. | Règles et remarques
Nom, prénom | Texte | O | 
N° CIN | Texte (8 chiffres) | O | Mêmes règles de protection que F3.
Établissement d'inscription / Université | Liste (référentiel) | O | 
Sujet de thèse | Texte | O | 
Directeur(s) de thèse | Liens vers des membres (1 à n) | O | 
Année de première inscription | Année | O | Doit être inférieure ou égale à l'année de référence.
Statut | en cours / soutenu / abandon | O | Le passage à « soutenu » propose automatiquement la création de la fiche F13 (§15.5).
Date de soutenance, mention | Date, liste | Si soutenu | 
F5 – Cadre équivalent au grade d'assistant de l'enseignement supérieur
Tableau cible | I-2 Cadres ayant un grade équivalent au grade d'assistant
Colonnes du rapport | Grade ; Nom et prénom ; N° CIN ; Établissement ; Université
Saisi par | Administrateur
Validé par | Administrateur
Cardinalité | Un enregistrement par cadre (nouvelle catégorie de membre)
Champ | Type | Obl. | Règles et remarques
Nom, prénom | Texte | O | 
N° CIN | Texte (8 chiffres) | O | Mêmes règles de protection que F3.
Grade | Liste (référentiel) | O | 
Établissement / Université | Liste (référentiel) | O | 
Date d'entrée / Date de sortie | Date | O / N | Même règle d'activité que F3.
F6 – Étudiant en mastère de recherche
Tableau cible | I-3 Étudiants en mastère de recherche
Colonnes du rapport | Nom et prénom ; N° CIN ; Établissement ; Université
Saisi par | Chercheur (encadrant) ou Administrateur
Validé par | Administrateur
Cardinalité | Un enregistrement par étudiant (extension de la Partie 1, §3.5)
Champ | Type | Obl. | Règles et remarques
Nom, prénom | Texte | O | 
N° CIN | Texte (8 chiffres) | O | Mêmes règles de protection que F3.
Établissement d'inscription / Université | Liste (référentiel) | O | 
Sujet de mémoire | Texte | O | 
Encadrant(s) | Liens vers des membres | O | 
Année de première inscription, promotion | Année | O | 
Statut | en cours / diplômé | O | Le passage à « diplômé » propose la création de la fiche F14.
Date de soutenance | Date | Si diplômé | 
F7 – Publication impactée (JCR) et publication indexée
Tableau cible | II-1 Publications impactées (JCR)
Colonnes du rapport | Titre ; Titre du journal ; Année ; Indexation ; Auteurs
Saisi par | Chercheur
Validé par | Administrateur
Cardinalité | Même entité que la Partie 1, §3.7 (aucune double saisie)
Champ | Type | Obl. | Règles et remarques
Type de publication | Liste (Partie 1, §3.7.1) | O | 
Titre | Texte | O | 
Titre du journal ou de la conférence | Texte | O | Affiché sans troncature dans le rapport.
Année | Année | O | Bloquant si vide (cf. Annexe D, point 4).
Indexation | Liste (WOS/JCR, Scopus, Autres, Aucune) | O | Bloquant si vide.
Auteurs | Liste ordonnée (membre ou auteur externe) | O | Au moins un auteur interne ; détection d'un même auteur répété dans la liste.
DOI / URL / PDF | Texte / fichier | N | Le DOI sert à détecter les doublons.
Comptée comme publication impactée | Booléen | O | Proposée automatiquement selon la table de correspondance (§15.4) ; modifiable par l'administrateur.
F8 – Ouvrage scientifique
Tableau cible | II-2 Ouvrages scientifiques édités
Colonnes du rapport | Titre ; Année ; Éditeur ; Édition ; Auteurs
Saisi par | Chercheur
Validé par | Administrateur
Cardinalité | Un enregistrement par ouvrage
Champ | Type | Obl. | Règles et remarques
Titre | Texte | O | 
Année | Année | O | 
Éditeur | Texte | O | 
Édition (collection, numéro) | Texte | N | 
Auteurs | Liste ordonnée | O | Au moins un auteur interne.
ISBN | Texte | N | Contrôle de format.
F9 – Chapitre d'ouvrage
Tableau cible | II-3 Chapitres d'ouvrage édités
Colonnes du rapport | Titre ; Année ; Éditeur ; Édition ; Auteurs
Saisi par | Chercheur
Validé par | Administrateur
Cardinalité | Un enregistrement par chapitre (type déjà prévu en Partie 1, §3.7.1)
Champ | Type | Obl. | Règles et remarques
Titre du chapitre | Texte | O | 
Année | Année | O | 
Éditeur | Texte | O | 
Ouvrage / collection (colonne « Édition ») | Texte | O | 
Auteurs | Liste ordonnée | O | Au moins un auteur interne.
ISBN, pages | Texte | N | 
F10 – Brevet d'invention
Tableau cible | II-5 Brevets d'invention (INNORPI, PCT et autres) déposés
Colonnes du rapport | Type ; Année ; Référence
Saisi par | Chercheur
Validé par | Administrateur
Cardinalité | Un enregistrement par brevet
Champ | Type | Obl. | Règles et remarques
Type | Liste (INNORPI, PCT, Autre) | O | 
Année de dépôt | Année | O | 
Référence (n° de dépôt) | Texte | O | Unique.
Intitulé | Texte | O | 
Inventeurs | Liste ordonnée | O | 
Statut | Liste (déposé, délivré) | N | 
F11 – Obtention végétale
Tableau cible | II-6 Obtentions végétales enregistrées
Colonnes du rapport | Titre ; Année ; Référence
Saisi par | Chercheur
Validé par | Administrateur
Cardinalité | Un enregistrement par obtention
Champ | Type | Obl. | Règles et remarques
Titre | Texte | O | 
Année | Année | O | 
Référence | Texte | O | 
Obtenteurs | Liste ordonnée | N | 
F12 – Habilitation universitaire / agrégation hospitalo-universitaire
Tableau cible | II-7 Habilitations universitaires et agrégations HU soutenues
Colonnes du rapport | Titre ; Nom et prénom du titulaire ; Année ; Encadreur
Saisi par | Chercheur ou Administrateur
Validé par | Administrateur
Cardinalité | Un enregistrement par soutenance
Champ | Type | Obl. | Règles et remarques
Titre | Texte | O | 
Titulaire | Lien vers un membre | O | 
Année de soutenance | Année | O | 
Encadreur | Lien vers un membre | O | 
Nature | Liste (habilitation, agrégation HU) | O | 
F13 – Thèse de doctorat soutenue
Tableau cible | II-8 Thèses de doctorat soutenues
Colonnes du rapport | Titre ; Année ; Année de la première inscription ; Sujet ; Encadrant
Saisi par | Généré depuis F4, complété par le chercheur
Validé par | Administrateur
Cardinalité | Un enregistrement par thèse, lié à un doctorant (F4)
Champ | Type | Obl. | Règles et remarques
Titre de la thèse | Texte | O | 
Année de soutenance | Année | O | Détermine l'appartenance à l'année de référence.
Année de première inscription | Année | O | Reprise de F4.
Sujet (résumé) | Texte long | O | Affiché sans troncature.
Encadrant(s) | Liens vers des membres | O | Reprise de F4 (directeurs de thèse).
Doctorant | Lien vers F4 | O | 
Date de soutenance, mention | Date, liste | N | 
F14 – Mastère de recherche soutenu
Tableau cible | II-9 Mastères de recherche soutenus
Colonnes du rapport | Année ; Année de la première inscription ; Sujet ; Encadrant
Saisi par | Généré depuis F6, complété par le chercheur
Validé par | Administrateur
Cardinalité | Un enregistrement par mastère, lié à un étudiant (F6)
Champ | Type | Obl. | Règles et remarques
Année de soutenance | Année | O | 
Année de première inscription | Année | O | Reprise de F6.
Sujet | Texte | O | 
Encadrant(s) | Liens vers des membres | O | Reprise de F6.
Étudiant | Lien vers F6 | O | 
Mention | Liste | N | 
F15 – Séminaire, journée, atelier scientifique organisé
Tableau cible | III-1 Séminaires, journées et ateliers scientifiques organisés
Colonnes du rapport | Titre ; Année ; Organisateurs ; Lieu
Saisi par | Administrateur (via le module Événements)
Validé par | Administrateur
Cardinalité | Aucune double saisie : réutilise l'entité Événement (Partie 1, §3.8)
Champ | Type | Obl. | Règles et remarques
Événement | Lien vers un événement | O | Seuls les événements marqués « organisé par le laboratoire » alimentent la rubrique.
Organisé par le laboratoire | Booléen | O | Nouveau champ ajouté à l'entité Événement.
Organisateurs | Texte | O | Par défaut « LIMTIC » ; modifiable.
Type | Liste (séminaire, journée de recherche, atelier, conférence) | O | Titre, année (déduite des dates) et lieu sont repris de l'événement.
F16 – Convention avec un partenaire
Tableau cible | III-2 Conventions signées avec des entreprises et partenaires socio-économiques
Colonnes du rapport | Année ; Référence ; Type
Saisi par | Administrateur
Validé par | Directeur du laboratoire
Cardinalité | Un enregistrement par convention
Champ | Type | Obl. | Règles et remarques
Année de signature | Année | O | 
Référence (partenaire ou intitulé) | Texte | O | 
Type | Liste (milieu socio-économique, coopération scientifique internationale, autre) | O | Détermine la rubrique du rapport.
Partenaire (nom, pays, secteur) | Texte | N | 
Objet | Texte long | N | 
Dates de début et de fin | Date | N | 
Responsable scientifique | Lien vers un membre | N | 
Document de la convention | Fichier PDF | N | Accès restreint aux administrateurs.
F17 – Projet de recherche
Tableau cible | III-3 Projets
Colonnes du rapport | Intitulé ; Coordinateur du projet
Saisi par | Chercheur (coordinateur) ou Administrateur
Validé par | Administrateur
Cardinalité | Un enregistrement par projet (relié aux axes de recherche, Partie 1 §3.6)
Champ | Type | Obl. | Règles et remarques
Intitulé | Texte | O | 
Coordinateur | Membre ou nom externe | O | Le coordinateur peut être extérieur au laboratoire.
Type | Liste (national, international, contrat) | O | 
Programme / financeur | Texte | N | 
Dates de début et de fin | Date | N | Un projet apparaît au rapport de l'année N s'il est en cours pendant N.
Membres LIMTIC impliqués | Liens vers des membres | N | 
Axe de recherche | Lien vers un axe | N | 
F18 – Situation du reliquat de budget
Tableau cible | IV Reliquat du budget arrêté au 31 octobre (hors crédit alloué au titre de l'année)
Colonnes du rapport | Rubrique ; Crédits disponibles (1) ; Crédits engagés (2) ; Reliquat (3 = 1 − 2)
Saisi par | Directeur du laboratoire (ou gestionnaire délégué)
Validé par | Directeur du laboratoire
Cardinalité | Un enregistrement par campagne, avec 10 lignes de rubriques
Champ | Type | Obl. | Règles et remarques
Date d'arrêté | Date | O | Par défaut le 31 octobre de l'année ; paramétrable dans la campagne.
Rubriques (10 lignes) | Liste fixe | O | Équipements ; Sous-traitance ; Consommables et petits matériels ; Missions ; Stages ; Déplacement et hébergement ; Manifestations scientifiques ; Vacations ; Documentation et réseaux ; Maintenance et divers.
Crédits disponibles (1) | Montant en dinars | O | Positif ou nul.
Crédits engagés (2) | Montant en dinars | O | Positif ou nul ; avertissement si supérieur aux crédits disponibles.
Reliquat (3) | Calculé | — | 3 = 1 − 2, par rubrique ; ligne Total calculée automatiquement.
15. Règles de calcul et de cohérence
15.1 Calcul du tableau récapitulatif
Le récapitulatif n'est jamais saisi : chaque nombre est calculé à partir des enregistrements validés, pour l'année de référence N. Le bilan textuel (F2) et le récapitulatif ne peuvent donc plus diverger silencieusement.
Rubrique du récapitulatif | Règle de calcul (année N)
I-1 Enseignants-chercheurs corps A | Membres F3 actifs au moins un jour de N, dont le corps déduit du grade est A.
I-2 Enseignants-chercheurs corps B | Idem, pour le corps B.
I-3 Doctorants | Fiches F4 inscrites en N (en cours, ou soutenues en N selon le paramètre de la campagne).
I-4 Étudiants | Fiches F6 actives en N.
I-5 Cadres équivalents assistant | Fiches F5 actives en N.
II-1 Publications impactées (JCR) | Publications F7 d'année N, validées, marquées « comptée comme impactée ».
II-2 Ouvrages scientifiques | Fiches F8 d'année N.
II-3 Articles et chapitres d'ouvrage | Fiches F9 d'année N, plus les publications F7 indexées ou nationales non impactées (à confirmer, §15.6).
II-4 Brevets d'invention | Fiches F10 déposées en N.
II-5 Obtentions végétales | Fiches F11 enregistrées en N.
II-6 Habilitations et agrégations HU | Fiches F12 soutenues en N.
II-7 Thèses soutenues | Fiches F13 dont l'année de soutenance est N.
II-8 Mastères soutenus | Fiches F14 dont l'année de soutenance est N.
III-1 Séminaires, journées, ateliers | Événements marqués « organisé par le laboratoire » et datés de N (F15).
III-2 Conventions socio-économiques | Fiches F16 de type « milieu socio-économique » signées en N.
III-3 Coopération internationale et projets | Conventions F16 de type « coopération internationale » signées en N et projets F17 en cours en N (à confirmer, §15.6).
IV Reliquat du budget | Total de la colonne Reliquat de F18.
15.2 Validation d'un enregistrement
Un enregistrement ne peut être soumis que si tous ses champs obligatoires sont renseignés et valides. Les contrôles s'appliquent côté client et côté serveur : format du CIN (8 chiffres), unicité du CIN, année plausible, montants positifs, limite de 500 caractères pour l'historique et le bilan.
15.3 Contrôles avant génération
Avant toute génération finale, le site exécute une série de contrôles affichés dans un écran dédié.
Niveau | Contrôle
Bloquant | Champ obligatoire manquant dans un enregistrement validé ; CIN invalide ou en double ; publication sans auteur interne ; texte de F2 supérieur à 500 caractères ; identité de la structure (F1) incomplète.
Bloquant (paramétrable) | Présence d'enregistrements encore au statut « soumis » ou « brouillon » pour l'année N.
Avertissement | Bilan textuel contredisant le récapitulatif (ex. nombre de thèses cité différent du nombre calculé) ; doublon probable de publication (DOI identique ou titre normalisé identique) ; crédits engagés supérieurs aux crédits disponibles ; doctorant soutenu sans thèse liée ; thèse sans encadrant membre du laboratoire ; budget non renseigné.
15.4 Tables de correspondance configurables
Trois règles métier sont stockées dans des tables modifiables par le super-administrateur plutôt que codées en dur, car le modèle officiel peut évoluer. Les valeurs initiales ci-dessous sont déduites du rapport 2025 et doivent être validées par l'encadrant.
Table | Valeurs initiales
Grade vers corps | Corps A : Professeur d'Enseignement Supérieur, Maître de Conférences, Maître Technologue. Corps B : Maître Assistant, Technologue, Assistant Technologue, Assistant.
Indexation vers « publication impactée » | WOS / JCR : impactée. Scopus, Autres, Aucune : non impactée (à confirmer, §15.6).
Type de convention vers rubrique | Milieu socio-économique : III-2. Coopération scientifique internationale : III-3.
15.5 Réutilisation automatique des données
Un doctorant passé au statut « soutenu » (F4) crée une thèse pré-remplie (F13) : titre à compléter, année de première inscription, sujet et encadrants repris.
Un étudiant « diplômé » (F6) crée un mastère pré-rempli (F14).
Un événement marqué « organisé par le laboratoire » (Partie 1, §3.8) alimente la rubrique III-1 sans ressaisie.
Les axes de recherche actifs (Partie 1, §3.6) alimentent les thématiques essentielles du résumé.
Le directeur du laboratoire (Partie 1, §3.2) alimente le champ « Chef du LR/UR » de la page de garde.
Les publications de la Partie 1 (§3.7) sont la même entité que F7 : une publication saisie une fois apparaît sur le site public et dans le rapport.
15.6 Points à valider avec l'encadrant
L'analyse du rapport 2025 laisse plusieurs règles ambiguës. Les valeurs proposées ci-dessus sont des hypothèses de travail :
II-1 : la rubrique s'intitule « publications impactées (JCR) » mais liste aussi des conférences indexées WOS ou « Autres ». Quelle règle exacte d'inclusion appliquer ?
II-3 : le récapitulatif regroupe « articles (indexés ou nationaux) et chapitres d'ouvrage », alors que le détail ne liste que les chapitres. Où placer les articles indexés ou nationaux ?
I-3 : les doctorants soutenus dans l'année sont-ils comptés dans l'effectif des doctorants ?
III-3 : le récapitulatif indique 0 « conventions et projets de coopération internationale », alors que le détail liste 5 projets. Quels projets relèvent de la coopération internationale ?
Numérotation : les numéros diffèrent entre récapitulatif et détail (Annexe D, point 2). Quel gabarit officiel de la DGRS faut-il suivre pour 2026 ?
16. Campagne annuelle et cycle de vie des données
16.1 Campagne de rapport
Une campagne correspond à une année de référence. Elle passe par les états Préparation, Saisie ouverte, Revue puis Clôturée. Le super-administrateur la crée avec trois dates : début de saisie, échéance de saisie, date d'arrêté du budget (par défaut le 31 octobre). Des relances par courriel (SMTP, Partie 1 §4.3.6) sont envoyées automatiquement 14, 7 et 1 jours avant l'échéance aux chercheurs qui ont des brouillons non soumis ou n'ont rien déclaré.
16.2 Statuts d'un enregistrement
Figure 2 – Cycle de vie d'un enregistrement dans une campagne.
Brouillon : modifiable librement par son auteur.
Soumis : en attente de revue ; l'administrateur peut le valider ou le rejeter avec un motif obligatoire, ce qui le renvoie en brouillon.
Validé : pris en compte dans l'aperçu et les calculs du rapport.
Verrouillé : figé à la clôture ; toute modification exige la réouverture de la campagne par le super-administrateur, journalisée.
16.3 Archivage et versions
À la clôture, le site enregistre une copie immuable des données de l'année, du gabarit utilisé et des fichiers générés. Une réouverture suivie d'une nouvelle clôture crée une version supplémentaire (v2, v3…). Les modifications ultérieures des fiches membres n'altèrent donc jamais un rapport déjà archivé.
17. Génération et téléchargement du rapport
17.1 Gabarit du rapport
La structure du rapport est décrite par un gabarit configurable : liste ordonnée des sections, libellés, colonnes de chaque tableau, textes fixes de l'en-tête (République Tunisienne, Ministère, DGRS). Les numéros de rubriques sont générés dynamiquement à partir de l'ordre des sections, ce qui supprime les décalages de numérotation. Le gabarit porte une version (« Modèle 2025 ») et peut être dupliqué pour l'année suivante si le modèle officiel évolue.
17.2 Formats de sortie
Aperçu web : rapport complet paginé à l'écran, avec les avertissements de cohérence signalés en marge.
Word (.docx) : mise en page fidèle au modèle, tableaux avec en-têtes répétés d'une page à l'autre, phrases de totaux du type « Nombre total des enseignants-chercheurs corps A : n ».
PDF : même rendu que le fichier Word.
Excel / CSV : un fichier par tableau, pour réutilisation.
17.3 Règles de mise en forme
Tri configurable par tableau : alphabétique pour les personnes, chronologique pour les productions.
Aucune troncature de texte : les titres de revues ou de conférences longs sont restitués en entier (voir Annexe D, point 5).
Les libellés des colonnes et des rubriques proviennent du gabarit, modifiables une seule fois pour toutes les sorties.
17.4 Page « Rapports » et téléchargement du rapport
Le rapport généré est téléchargeable depuis le site. Le back-office comporte une page « Rapports », accessible depuis le tableau de bord (bouton « Télécharger le rapport » de l'année en cours) et depuis le menu du module. Elle liste, pour chaque année, toutes les versions générées et permet de les télécharger.
Élément de la page | Description
Liste des versions | Une ligne par version : année, numéro de version (v1, v2…), nature (provisoire ou finale), date et auteur de la génération, formats disponibles, taille du fichier, empreinte SHA-256.
Boutons de téléchargement | Word (.docx, modifiable), PDF, Excel ou CSV pour chaque tableau, et archive ZIP regroupant tous les fichiers d'une version.
Bouton « Générer un rapport » | Réservé au directeur et au super-administrateur : lance la génération d'une version provisoire (à tout moment) ou finale (à la clôture de la campagne).
Options de génération | Année de référence ; inclusion ou non des numéros de CIN ; gabarit utilisé ; inclusion ou non des enregistrements encore « soumis » (version provisoire uniquement).
Suivi de la génération | Indicateur de progression et message d'erreur explicite ; le fichier apparaît dans la liste dès qu'il est prêt, sans rechargement de la page.
Historique des téléchargements | Qui a téléchargé quelle version, quand et dans quel format (visible du super-administrateur).
Règles applicables au téléchargement :
Nom du fichier : LIMTIC_Rapport_activite_{année}_v{n}_{provisoire|final}.{extension}, par exemple LIMTIC_Rapport_activite_2025_v2_final.docx.
Accès contrôlé : le téléchargement exige d'être authentifié. Le fichier n'est jamais servi par une adresse publique permanente, mais par un lien signé à durée limitée (10 minutes, paramétrable) généré à la demande.
Qui peut télécharger : la version complète, qui contient les numéros de CIN, est réservée au directeur et au super-administrateur ; la version sans CIN peut être téléchargée par les administrateurs ; le chercheur ne télécharge que sa propre fiche d'activité (§17.6) ; le visiteur n'a aucun accès.
Intégrité : le fichier téléchargé est identique à l'exemplaire archivé ; son empreinte SHA-256, affichée dans la liste, permet de le vérifier.
Compatibilité : le fichier Word s'ouvre sans erreur dans Microsoft Word 2016 et versions ultérieures et dans LibreOffice ; les en-têtes de tableaux se répètent d'une page à l'autre.
Traçabilité : chaque téléchargement est inscrit au journal d'audit, avec l'utilisateur, la version, le format et l'horodatage.
Disponibilité : un rapport provisoire peut être téléchargé à tout moment, sans attendre la clôture de la campagne.
17.5 Versions provisoires et versions finales
 | Version provisoire | Version finale
Quand ? | À tout moment de la campagne. | Uniquement après levée des contrôles bloquants et verrouillage de la campagne.
Contenu | Enregistrements validés ; option d'inclure les enregistrements « soumis ». Une annexe finale liste les points à corriger (contrôles bloquants et avertissements). | Enregistrements validés et verrouillés ; aucun point bloquant.
Marquage | Filigrane « PROVISOIRE – NON VALIDÉ » sur chaque page et mention dans l'en-tête. | Aucun filigrane.
Archivage | Conservée dans la liste des versions, sans copie immuable des données. | Copie immuable des données, du gabarit et des fichiers (§16.3).
Réouverture | Sans objet. | La réouverture puis une nouvelle clôture produit la version suivante ; la précédente reste téléchargeable, marquée « remplacée ».
17.6 Fiche d'activité individuelle (optionnelle)
Depuis une page « Mon activité », chaque chercheur peut télécharger, au format PDF ou Word, la liste de ses propres contributions validées pour l'année choisie : publications, ouvrages, chapitres, brevets, encadrements de thèses et de mastères, projets coordonnés. Ce document sert à son dossier personnel. Il ne contient aucun numéro de CIN et ne fait pas partie du rapport officiel.
17.7 Interfaces de programmation (API)
Méthode et chemin | Rôle | Description
GET /api/report/campaigns | Admin | Liste des campagnes.
POST /api/report/campaigns | Super-admin | Ouvre une campagne pour une année.
PATCH /api/report/campaigns/{year}/status | Super-admin | Clôture ou rouvre la campagne.
GET /api/report/{year}/summary | Admin | Récapitulatif calculé.
GET /api/report/{year}/checks | Admin | Résultat des contrôles (bloquants et avertissements).
GET /api/report/{year}/preview | Admin | Aperçu du rapport.
POST /api/report/{year}/generate?format=docx|pdf&final=true|false&withCin=true|false | Super-admin | Génère et archive une version provisoire ou finale du rapport.
GET /api/report/{year}/versions | Admin | Liste des versions générées, avec nature, taille et empreinte.
GET /api/report/files/{versionId}/download?format=docx|pdf|zip | Selon le rôle | Retourne un lien signé à durée limitée ; refuse (403) si le rôle n'autorise pas la version demandée ; journalise le téléchargement.
GET /api/report/{year}/tables/{code}.csv | Admin | Export d'un tableau.
GET /api/me/activity?year={year}&format=pdf|docx | Chercheur | Fiche d'activité individuelle.
CRUD /api/forms/{categorie} | Selon le rôle | Opérations sur les formulaires F3 à F18.
POST /api/import/{categorie} | Admin | Import CSV ou Excel avec rapport d'erreurs ligne par ligne.
17.8 Import des données historiques
Une fonction d'import charge des fichiers CSV ou Excel dont les colonnes reprennent celles des tableaux du rapport. Elle affiche un compte rendu ligne par ligne (importée, rejetée avec motif, doublon). Elle permet de reprendre le rapport 2025, qui sert de jeu d'essai (Annexe E).
18. Exigences transverses du module
Données personnelles : les numéros de CIN sont chiffrés au repos, jamais exposés par le front-office ni par l'API publique, et réservés aux administrateurs. La version complète du rapport, qui les contient, est un document confidentiel téléchargeable par le directeur et le super-administrateur seulement ; la version sans CIN peut être téléchargée par les administrateurs (§17.4). Le traitement respecte la loi organique n° 2004-63 du 27 juillet 2004 relative à la protection des données à caractère personnel ; les membres sont informés de l'usage de leurs données.
Traçabilité : chaque génération, export et réouverture de campagne est inscrit au journal d'audit (Partie 1, §4.1) avec l'utilisateur et l'horodatage.
Performance : aperçu en moins de 5 secondes et génération Word ou PDF en moins de 30 secondes pour un rapport de la taille de celui de 2025.
Ergonomie : autocomplétion des membres, établissements, revues et conférences déjà saisis ; enregistrement automatique des brouillons ; saisie en lot dans un tableau éditable pour les listes longues.
Accessibilité et langue : WCAG 2.1 AA (Partie 1, §5.2.3) ; rapport en français, libellés externalisés pour un ajout ultérieur de l'anglais.
19. Récapitulatif des exigences du module
Priorités : M = indispensable, S = souhaitable, C = optionnelle.
ID | Exigence | Priorité
RA-01 | Ouvrir et clôturer une campagne pour une année de référence. | M
RA-02 | Formulaires F1 à F18 avec contrôle de saisie côté client et serveur. | M
RA-03 | Workflow brouillon, soumis, validé, verrouillé avec rejet motivé. | M
RA-04 | Récapitulatif calculé automatiquement, aucun total saisi à la main. | M
RA-05 | Génération et téléchargement du rapport au format Word conforme au modèle. | M
RA-06 | Aperçu web du rapport avant génération. | M
RA-07 | Contrôles bloquants et avertissements avant génération. | M
RA-08 | Protection des CIN (chiffrement, aucune exposition publique). | M
RA-09 | Compteur et limite de 500 caractères pour le résumé. | M
RA-10 | Journal d'audit des générations, exports et réouvertures. | M
RA-11 | Numérotation et libellés issus d'un gabarit unique modifiable. | S
RA-12 | Réutilisation automatique (doctorant vers thèse, événement vers séminaire, axes vers thématiques). | S
RA-13 | Génération et téléchargement du rapport au format PDF. | S
RA-14 | Export Excel ou CSV de chaque tableau. | S
RA-15 | Import CSV ou Excel des données historiques avec compte rendu d'erreurs. | S
RA-16 | Copie immuable à la clôture et archivage des versions. | S
RA-17 | Relances automatiques par courriel avant l'échéance. | S
RA-18 | Détection des doublons (DOI, titre normalisé, CIN). | S
RA-19 | Tableau de bord de complétude par catégorie et par chercheur. | S
RA-20 | Saisie en lot dans un tableau éditable. | C
RA-21 | Comparaison avec l'année précédente (effectifs et production). | C
RA-22 | Gestion de plusieurs gabarits (modèles DGRS successifs). | C
RA-23 | Page « Rapports » listant les versions générées, avec boutons de téléchargement (Word, PDF, tableaux, ZIP). | M
RA-24 | Téléchargement authentifié par lien signé à durée limitée, refusé (403) aux rôles non autorisés, journalisé. | M
RA-25 | Versions provisoires (filigrane « PROVISOIRE – NON VALIDÉ ») téléchargeables à tout moment. | S
RA-26 | Version du rapport sans numéros de CIN, téléchargeable par les administrateurs. | S
RA-27 | Empreinte SHA-256 affichée et identique à l'exemplaire archivé. | S
RA-28 | Fiche d'activité individuelle téléchargeable par le chercheur. | C
RA-29 | Téléchargement groupé (ZIP) de tous les fichiers d'une version. | C
20. Impacts sur la Partie 1 et plan de travail révisé
20.1 Modèle de données étendu
Le modèle de la Partie 1 (§6.2) est complété comme suit.
Entité | Modification
Chercheur | Ajout : cin, categorie (enseignant-chercheur ou cadre assimilé), etablissementId, dateEntree, dateSortie. Le corps A ou B est calculé à partir du grade.
Doctorant | Ajout : cin, etablissementId, anneePremiereInscription, dateSoutenance.
Masterien | Ajout : cin, etablissementId, anneePremiereInscription, dateSoutenance.
Publication | Ajout : indexation, estImpactee.
Evenement | Ajout : organiseParLabo (booléen), organisateurs.
Nouvelles entités :
Entité | Attributs principaux
Etablissement | id, nom, universite, ville
Ouvrage, ChapitreOuvrage | id, titre, annee, editeur, edition, isbn, auteurs
Brevet, ObtentionVegetale | id, type, annee, reference, intitule, inventeurs
Habilitation | id, titre, titulaireId, annee, encadreurId, nature
These, MasterSoutenu | id, doctorantId ou etudiantId, titre, anneeSoutenance, anneePremiereInscription, sujet, encadrants, mention
Convention | id, annee, reference, type, partenaire, objet, dateDebut, dateFin, responsableId, fichier
Projet | id, intitule, coordinateurId ou coordinateurExterne, type, financeur, dateDebut, dateFin, axeId
StructureIdentite | id, universite, etablissement, denomination, code, chefId, fonction, telephone, fax, email, siteWeb
Campagne | id, annee, statut, dateDebutSaisie, dateEcheance, dateArreteBudget
TexteRapport | campagneId, cle (historique, thematiques, bilan), valeur
LigneBudget | campagneId, rubrique, creditsDisponibles, creditsEngages
GabaritRapport | id, version, structure (JSON : sections, libellés, colonnes)
RapportGenere | id, campagneId, version, nature (provisoire ou finale), format, fichierUrl, tailleOctets, empreinteSha256, avecCin, filigrane, genereLe, generePar, snapshot
TelechargementRapport | id, rapportId, utilisateurId, format, telechargeLe
20.2 Sections de la Partie 1 amendées
Section | Amendement
§3.3, §3.4, §3.5 | Les fiches des chercheurs, doctorants et mastériens intègrent les champs du chapitre 14 (CIN, établissement, année de première inscription…). Une catégorie « cadre équivalent assistant » est ajoutée.
§3.7 | Les publications portent les champs d'indexation et d'appartenance à la rubrique impactée (F7).
§3.8 | Les événements portent l'indicateur « organisé par le laboratoire ».
§4.2 | Les droits du chapitre 12 s'ajoutent à la matrice des rôles.
§4.3 | Nouveau module 4.3.7 « Rapport d'activité annuel » (campagnes, formulaires, contrôles, génération et téléchargement).
§6.2 | Modèle de données étendu (§20.1).
§7 | Nouveau parcours 7.4 : le directeur ouvre la campagne, relance les chercheurs, contrôle, verrouille, génère et télécharge le rapport.
§8 et §9 | Plan de travail et critères d'évaluation révisés (§20.3, §33.3 et §33.4).
20.3 Plan de travail révisé
Deux phases s'ajoutent aux sept phases de la Partie 1 (§8.1). La phase 8 peut démarrer en parallèle de la phase 5. La durée passe de 17 à 22 semaines pour les Parties 1 et 2 (planning consolidé au §33.3).
Phase | Description | Durée estimée
8 – Module Rapport d'activité | Formulaires F1 à F18, référentiels, règles de calcul et de contrôle, campagnes et workflow de validation | 3 semaines
9 – Génération, import et recette | Gabarit, génération et téléchargement Word/PDF/Excel, page « Rapports », import du rapport 2025, tests de recette sur le jeu d'essai (Annexe E) | 2 semaines
20.4 Livrables additionnels
Spécification détaillée des formulaires et maquettes des écrans du module (campagne, saisie, contrôles, aperçu).
Gabarit du rapport conforme au modèle 2025 et rapport 2025 régénéré à partir des données importées.
Jeu de données d'essai (fichiers CSV du rapport 2025, sans données personnelles réelles dans le dépôt public).
Guide d'utilisation du module pour le chercheur, l'administrateur et le directeur.
Rapport de tests spécifique au module (cas de l'Annexe E).
20.5 Critères d'évaluation
Les critères d'évaluation définitifs, qui couvrent l'ensemble des Parties 1, 2 et 3, sont donnés au §33.4.
21. Annexes de la Partie 2
Annexe D – Anomalies constatées dans le rapport 2025
La lecture du rapport 2025 met en évidence des points que le module doit éviter par construction. Ils ne mettent pas en cause les auteurs du rapport : ils découlent de la saisie manuelle.
N° | Constat | Traitement dans le module
1 | Le récapitulatif indique 47 publications impactées, alors que le bilan textuel en mentionne 46. | Récapitulatif calculé ; avertissement si le bilan cite un autre nombre (§15.3).
2 | La numérotation diffère entre le récapitulatif et le détail (ex. brevets II-4 puis II-5 ; habilitations II-6 puis II-7 ; thèses II-7 puis II-8 ; « I-8 » pour les mastères). | Numéros générés depuis un gabarit unique (§17.1).
3 | Fautes de frappe dans plusieurs libellés (ex. « Haumaines », « Séminiares », « sicntifiques », « Situaion », « Rliquat », « hébérgement », « Mastères de doctorat »). | Libellés centralisés dans le gabarit ; à corriger si absents du modèle officiel.
4 | Au moins une publication listée sans année, ni indexation, ni auteurs. | Champs obligatoires bloquants (F7).
5 | Titres de revues ou de conférences coupés en fin de cellule. | Aucune troncature dans les tableaux générés (§17.3).
6 | Listes d'auteurs incohérentes : un même auteur répété plusieurs fois, formats de noms variables, numéros de CIN parfois accolés. | Auteurs liés à des fiches membres, nom normalisé, détection des répétitions (F7).
7 | Des conférences figurent sous « publications impactées (JCR) » avec l'indexation WOS ou « Autres ». | Règle d'inclusion explicite et modifiable (§15.4 et §15.6).
8 | Le récapitulatif indique 0 pour « conventions et projets de coopération internationale », alors que la liste III-3 contient 5 projets. | Règle de rubrique explicite par type (§15.4) ; point à valider (§15.6).
9 | La rubrique « Étudiants » (I-4 du récapitulatif) et la liste « Étudiants en mastère de recherche » (I-3 du détail) portent des numéros différents. | Un seul formulaire F6 et une seule numérotation.
10 | L'établissement est nommé « Institut Supérieur d'Informatique à l'Ariana » dans le rapport et « d'El Manar » dans le cahier des charges initial. | Référentiel unique des établissements (F1, F3).
11 | Le champ « Site Web du LR/UR » renvoie au site de l'institut et non à celui du laboratoire. | Pré-rempli avec l'adresse du site LIMTIC (F1).
Annexe E – Jeu d'essai et critères de recette
Le rapport 2025 sert de jeu d'essai. Après import des tableaux détaillés, le récapitulatif généré doit retrouver les valeurs suivantes, sauf sur les points signalés qui relèvent des anomalies de l'Annexe D.
Rubrique du récapitulatif 2025 | Valeur du rapport 2025 | Attendu après import
Enseignants-chercheurs corps A | 12 | 12
Enseignants-chercheurs corps B | 30 | 30
Doctorants | 27 | 27
Étudiants (mastère de recherche) | 15 | 15
Cadres équivalents assistant | 15 | 15
Publications impactées (JCR) | 47 (46 dans le bilan) | Nombre exact de la liste importée ; écart à expliquer
Ouvrages scientifiques | 0 | 0
Articles et chapitres d'ouvrage | 3 | 3
Brevets, obtentions végétales, habilitations | 0, 0, 0 | 0, 0, 0
Thèses soutenues | 7 | 7
Mastères soutenus | 14 | 14
Séminaires, journées, ateliers | 1 | 1
Conventions socio-économiques | 5 | 5
Coopération internationale et projets | 0 (5 projets listés) | À trancher (§15.6)
Critères de recette complémentaires :
Le rapport Word généré reprend toutes les sections du rapport 2025, dans le même ordre, avec des numéros cohérents entre récapitulatif et détail.
Aucune cellule tronquée ; les totaux affichés sous chaque tableau correspondent au nombre de lignes.
La génération est refusée tant qu'un contrôle bloquant est actif, et autorisée dès sa correction.
Un utilisateur non administrateur ne peut ni voir un CIN, ni télécharger le rapport.
Après verrouillage, la modification d'une fiche membre ne change pas le rapport archivé.
Le rapport Word téléchargé depuis la page « Rapports » s'ouvre sans erreur dans Word et LibreOffice, et son empreinte SHA-256 est identique à celle de la liste des versions.
Un utilisateur non autorisé reçoit une erreur 403 sur le lien de téléchargement, et un lien signé expiré est refusé.
Chaque téléchargement apparaît dans l'historique avec l'utilisateur, la version et le format.
La version provisoire porte le filigrane « PROVISOIRE – NON VALIDÉ » sur chaque page ; la version finale n'en porte pas.
Annexe F – Glossaire complémentaire
Terme | Définition
DGRS | Direction Générale de la Recherche Scientifique, au sein du Ministère de l'Enseignement Supérieur et de la Recherche Scientifique.
LR/UR | Laboratoire de recherche / Unité de recherche.
CIN | Carte d'identité nationale ; son numéro est une donnée personnelle sensible.
Corps A / Corps B | Catégories des enseignants-chercheurs : le corps A regroupe les grades supérieurs (professeurs, maîtres de conférences), le corps B les maîtres assistants et assimilés.
JCR | Journal Citation Reports, base des facteurs d'impact de Clarivate.
WOS | Web of Science, base d'indexation bibliographique.
INNORPI | Institut National de la Normalisation et de la Propriété Industrielle (Tunisie).
PCT | Patent Cooperation Treaty, traité de coopération en matière de brevets.
HU | Hospitalo-universitaire (agrégation).
Campagne | Période de saisie et de clôture des données d'une année de référence.
Snapshot | Copie immuable des données et du rapport à la clôture d'une campagne.
Reliquat | Crédits disponibles moins crédits engagés, par rubrique budgétaire.
PARTIE 3 – MOTEUR DE RECHERCHE DOCUMENTAIRE PAR LE CONTENU
Cette partie ajoute au site une composante de recherche par le contenu. Les articles, thèses et mémoires du laboratoire, téléversés depuis l'interface d'administration, sont analysés automatiquement (extraction du texte, du résumé, des mots-clés et des thèmes) puis indexés. Le visiteur, le chercheur ou l'étudiant peut alors retrouver les documents du laboratoire sur une thématique de recherche donnée.
22. Présentation du module
22.1 Contexte et besoin
Le site décrit dans la Partie 1 référence les publications par leurs métadonnées (titre, auteurs, revue ou conférence, mots-clés saisis à la main) et propose une recherche plein texte sur ces champs. Cette recherche ne permet pas de retrouver un document par son contenu : un terme présent dans le corps du texte, mais absent du titre et des mots-clés, reste introuvable. Elle échoue aussi quand les mots employés diffèrent (synonymes, sigles, français contre anglais) et n'aide pas à explorer les thèses et mémoires, dont le manuscrit compte plusieurs centaines de pages.
Le corpus concerné est volumineux et hétérogène. Selon le rapport d'activité 2025, le laboratoire a produit cette année-là 47 publications impactées, 7 thèses et 14 mastères soutenus ; les textes sont rédigés en anglais (articles de conférences et de revues) ou en français (thèses et mémoires). Ce cumul, année après année, forme le fonds documentaire du laboratoire.
22.2 Objectifs
Permettre de trouver les documents du laboratoire sur une thématique donnée, par mots-clés ou par une question en langage naturel.
Extraire automatiquement de chaque document un résumé, des mots-clés et des thèmes qui enrichissent sa fiche et son référencement.
Indexer le texte intégral, y compris celui de manuscrits de thèse de plusieurs centaines de pages, et renvoyer à la page pertinente.
Combiner recherche lexicale (mots exacts) et recherche sémantique (sens), y compris entre le français et l'anglais.
Garantir la confidentialité : un document non public n'apparaît nulle part, ni dans les résultats, ni dans les compteurs, ni dans les suggestions, pour un utilisateur non autorisé.
Mesurer la qualité du moteur avec un jeu d'essai, des métriques et des seuils de recette.
22.3 Principe de fonctionnement
Le module s'organise en trois temps : l'ingestion (téléversement, extraction, enrichissement), l'indexation (construction d'un index lexical et d'un index vectoriel) et la recherche (interrogation, fusion des résultats, affichage). L'ingestion s'exécute en tâche de fond ; un humain valide chaque document avant sa publication.
Figure 3 – Pipeline d'ingestion et d'indexation d'un document.
Le sujet autorise deux familles de techniques, seules ou combinées : l'indexation par métadonnées et la recherche lexicale, d'une part ; le traitement automatique du langage naturel (NLP), d'autre part. Pour sécuriser la réalisation, le module est découpé en trois niveaux, à livrer dans l'ordre.
Niveau | Contenu | Priorité
1 – Socle lexical | Téléversement, extraction du texte, métadonnées, résumé de l'auteur, mots-clés de l'auteur, index plein texte (BM25) avec facettes, page de recherche, fiche de document. | Indispensable
2 – NLP avancé | OCR, résumé automatique extractif, mots-clés automatiques, lexique thématique, classification par axe de recherche, recherche sémantique multilingue, recherche hybride, documents similaires. | Souhaitable
3 – Fonctions optionnelles | Questions-réponses avec citations, carte thématique, alertes par courriel, reclassement par modèle, résumé génératif. | Optionnelle
22.4 Périmètre
Inclus : téléversement et gestion des documents, pipeline d'extraction et d'enrichissement, index lexical et vectoriel, pages publiques (recherche, fiche, thématiques), écrans de back-office, statistiques de recherche, évaluation de la qualité.
Exclus : exploration du web ou aspiration automatique de sites d'éditeurs, extraction du contenu des figures, formules et tableaux, détection de plagiat, traduction automatique des documents, entraînement de nouveaux modèles de langage (seuls des modèles pré-entraînés sont utilisés).
23. Acteurs, droits et confidentialité
23.1 Droits par rôle
Le module étend la matrice des rôles de la Partie 1 (§4.2) et celle de la Partie 2 (chapitre 12).
Rôle | Droits sur le moteur de recherche documentaire
Visiteur | Recherche dans les documents publics, consultation des fiches, téléchargement des PDF au niveau de visibilité « Public ».
Visiteur authentifié (membre) | Idem, plus les documents de niveau « Interne ».
Chercheur | Téléverse ses propres documents (statut « À vérifier »), corrige leurs métadonnées, demande une visibilité, suit l'état du traitement. Ne publie pas seul.
Administrateur | Téléverse tout document, valide et publie, fixe la visibilité, relance un traitement, gère le lexique thématique, consulte les statistiques.
Super-administrateur | Règle les paramètres du moteur (pondérations, seuils, modèles), reconstruit les index, active les fonctions optionnelles.
23.2 Niveaux de visibilité
Niveau | Ce que voit et peut faire l'utilisateur autorisé
Public | Métadonnées, résumé et extraits du texte affichés ; PDF téléchargeable par tous.
Public – résumé seul | Métadonnées et résumé visibles. Le texte intégral est indexé pour le classement, mais les extraits affichés se limitent au résumé ; PDF non téléchargeable (accès sur demande).
Interne | Visible et téléchargeable par les membres authentifiés du laboratoire.
Privé / embargo | Visible des auteurs et des administrateurs seulement. À la date de fin d'embargo, le document passe automatiquement au niveau prévu.
23.3 Règles de confidentialité
Niveau par défaut : tout nouveau document est « Privé » jusqu'à sa validation par un administrateur.
Filtrage à la source : le filtre de visibilité est appliqué par le moteur lui-même, dans l'index, à chaque requête, avant le classement, le calcul des facettes, les suggestions et les documents similaires. Un simple masquage à l'affichage ne suffit pas, car il laisserait fuiter les compteurs et les extraits.
Droits d'auteur : un fichier n'est diffusé publiquement que si l'éditeur l'autorise (préprint, postprint, version auteur). Le déposant coche une attestation « J'ai le droit de diffuser ce fichier », conservée avec la date ; à défaut, le niveau est limité à « Public – résumé seul » ou « Interne ».
Thèses et mémoires : un embargo peut être fixé jusqu'à la soutenance ou selon la règle de l'établissement.
Traitement local : aucun document non public n'est envoyé à un service externe (API d'intelligence artificielle en ligne). Les modèles d'extraction, de résumé et de représentation vectorielle s'exécutent sur les serveurs du laboratoire. Un service externe n'est admis que pour des documents publics, après activation explicite par le super-administrateur.
Données personnelles : un manuscrit peut contenir des données personnelles (remerciements, coordonnées). Le traitement respecte la loi organique n° 2004-63 du 27 juillet 2004 ; les auteurs sont informés de l'indexation de leur document.
24. Corpus et cycle de vie d'un document
24.1 Types de documents et formats
Type | Description
Article de journal ou de conférence | Version PDF de l'article (préprint, postprint ou version éditeur selon les droits), de 4 à 40 pages.
Chapitre d'ouvrage | Chapitre seul, au format PDF.
Thèse de doctorat | Manuscrit complet, de 100 à 400 pages, avec table des matières, résumés et bibliographie.
Mémoire de mastère de recherche | Manuscrit complet, de 40 à 150 pages.
Rapport technique | Rapport de projet ou de contrat, au format PDF.
Le format PDF est obligatoire (texte natif ou document scanné). Le format DOCX est souhaitable. La taille maximale par fichier est de 100 Mo (paramétrable). Un document peut avoir des fichiers annexes facultatifs.
24.2 Rattachement aux autres modules
Un document est rattaché à une fiche existante : Publication (Partie 1, §3.7), Thèse (F13) ou Mastère soutenu (F14). À défaut, une fiche est créée à partir des métadonnées extraites. Ce rattachement supprime la double saisie : le titre, les auteurs et l'année sont repris de la fiche, et le champ « Fichier PDF » de la Partie 1 est remplacé par la relation vers le document.
24.3 Statuts de traitement
Statut | Signification | Suite
Téléversé | Fichier reçu et contrôlé. | Mise en file de traitement.
En traitement | Le pipeline s'exécute (extraction, enrichissement, indexation préparatoire). | Passage à « À vérifier » ou « Échec ».
À vérifier | Données extraites prêtes ; un humain doit les contrôler. | Correction puis publication par un administrateur.
Publié | Document présent dans les index selon sa visibilité. | Modification, nouvelle version ou retrait.
Échec de traitement | Une étape a échoué (fichier protégé, corrompu, illisible). | Message explicite, relance après correction.
Retiré | Document dépublié, exclu des index en moins d'une minute. | Archivé ; republication possible.
24.4 Versions d'un document
Le dépôt d'un nouveau fichier crée une nouvelle version ; les versions antérieures sont conservées. Seule la version courante est indexée. Le retrait d'un document le supprime des index immédiatement.
25. Ingestion et extraction
25.1 Téléversement
Glisser-déposer d'un ou plusieurs fichiers (20 au plus par lot), avec barre de progression.
Choix facultatif du type de document et de la fiche de rattachement au moment du dépôt.
Rejet motivé en cas de format non accepté, de fichier trop lourd ou de virus détecté.
Détection de doublons par empreinte SHA-256, puis par DOI ou titre normalisé, avec message d'avertissement.
Traitement asynchrone dans une file de tâches : le déposant peut quitter la page et reçoit un courriel à la fin du traitement.
25.2 Extraction du texte
PDF natif : extraction du texte page par page, en conservant le numéro de page de chaque bloc.
OCR : si la densité de texte est inférieure à un seuil (par exemple moins de 200 caractères par page en moyenne), le document est traité par reconnaissance optique de caractères, en français et en anglais.
Nettoyage : suppression des en-têtes et pieds de page répétés et des numéros de page, recollage des mots coupés en fin de ligne, normalisation Unicode (ligatures, accents), lecture correcte des articles en deux colonnes.
Bibliographie : détectée et indexée à part, avec un poids réduit, pour ne pas polluer les résultats.
Langue : détection par document et par passage (français, anglais ; arabe optionnel).
25.3 Extraction des métadonnées
Métadonnée | Méthode | Validation
Titre | Texte de plus grande taille en première page, ou outil d'analyse d'articles scientifiques. | Proposé, modifiable ; indicateur orange si plusieurs candidats.
Auteurs | Lignes suivant le titre ; rapprochement avec les fiches membres par nom normalisé (accents, ordre nom/prénom, initiales). | Lien automatique si le score dépasse un seuil, sinon choix manuel.
Année | Date de première page, métadonnées du PDF ou DOI. | Proposée, modifiable.
DOI | Expression régulière de format 10.xxxx/… | Contrôle de format.
Mots-clés de l'auteur | Section « Mots-clés », « Keywords » ou « Index Terms ». | Modifiables.
Établissement, directeur de thèse | Page de garde (thèses et mémoires). | Rapprochement avec les fiches membres.
Table des matières (thèses) | Analyse du sommaire ou des titres de chapitres. | Facultative ; permet une navigation par chapitre.
Les métadonnées extraites pré-remplissent le formulaire du document. Si une fiche existante contient déjà des valeurs différentes, l'écran affiche les écarts et laisse choisir.
25.4 Extraction du résumé
Méthode | Fonctionnement | Priorité
Résumé de l'auteur | Repérage des titres « Résumé », « Abstract » ou « Summary » dans les premières pages (3 pour un article, 15 pour une thèse), extraction jusqu'au titre de section suivant ou aux mots-clés. Chaque langue est conservée : une thèse a souvent un résumé en français et un abstract en anglais. | Indispensable
Résumé extractif automatique | Utilisé si aucun résumé d'auteur n'est trouvé, ou sur demande. Sélection des phrases les plus représentatives (TextRank ou score par représentations vectorielles) : 5 à 8 phrases, 250 mots au plus. Pour une thèse, résumé par chapitre possible. | Souhaitable
Résumé génératif automatique | Rédaction par un modèle de langage, exécuté localement ou limité aux documents publics. 250 mots au plus. | Optionnelle
Une étiquette indique l'origine du résumé : « Résumé de l'auteur », « Résumé automatique (extractif) » ou « Résumé automatique (génératif) ».
Le résumé de l'auteur est toujours prioritaire sur un résumé automatique.
Tout résumé automatique doit être relu et validé par un humain avant publication.
Le résumé est indexé avec un poids élevé.
25.5 Mots-clés, lexique thématique et axes de recherche
Mots-clés : ceux de l'auteur, complétés par une extraction automatique (TF-IDF, YAKE, RAKE ou KeyBERT) de 5 à 10 termes, après filtrage des mots vides.
Lexique thématique : table administrable des termes canoniques du laboratoire avec leurs variantes en français et en anglais (par exemple « réseau de neurones convolutif », « CNN » et « convolutional neural network »), chacun rattaché à un axe. Il sert à normaliser les mots-clés et à étendre les requêtes. Son contenu initial est constitué à partir des mots-clés des publications déjà saisies.
Axes de recherche : le système propose un ou plusieurs axes (Partie 1, §3.6) avec un score de confiance, par similarité entre le document et la description de chaque axe, ou par un classifieur entraîné sur les publications déjà classées. Le seuil est paramétrable ; l'administrateur valide.
Axes initiaux : ceux du rapport 2025, à savoir la modélisation et l'optimisation des problèmes informatiques ; la reconnaissance de la parole, l'imagerie et l'extraction des connaissances ; l'indexation d'information multi-source ; l'intelligence artificielle.
25.6 Découpage en passages
Le texte est découpé en passages de 200 à 300 mots, avec un chevauchement de 15 à 20 %, sans traverser les limites de section. Chaque passage conserve sa page de début et de fin. Ce découpage permet d'afficher, pour un résultat, le passage pertinent avec son numéro de page, et de calculer une représentation vectorielle par passage (niveau 2).
25.7 Écran de vérification
Avant toute publication, l'administrateur (ou le déposant, pour ses propres documents) contrôle les données extraites dans un écran dédié : le PDF s'affiche à gauche, les données modifiables à droite.
Métadonnées éditables, chacune avec un indicateur de confiance (vert, orange ou rouge).
Résumé par langue, avec les boutons « Utiliser le résumé de l'auteur » et « Générer un résumé automatique ».
Mots-clés à ajouter ou à retirer.
Axes proposés avec leur score, à cocher.
Visibilité, date de fin d'embargo et attestation de droits.
Boutons « Enregistrer le brouillon », « Publier » et « Relancer le traitement ».
25.8 Traitement asynchrone, erreurs et reprise
Chaque étape est journalisée (document, étape, statut, durée, message).
Trois nouvelles tentatives automatiques en cas d'échec temporaire ; reprise à l'étape en échec, sans tout refaire.
Messages explicites : PDF protégé par mot de passe, fichier corrompu, OCR illisible, langue non reconnue.
La version du pipeline et des modèles utilisés est enregistrée pour chaque document.
Une réindexation globale est possible si les modèles ou les paramètres changent.
26. Indexation et recherche
26.1 Index
Le moteur entretient deux index cohérents : un index lexical (index inversé sur le titre, le résumé, les mots-clés, les auteurs, le texte par passage et la bibliographie) et un index vectoriel (représentations des passages et du document). Les mises à jour sont incrémentales à chaque publication ou retrait ; une reconstruction complète reste possible. Les analyseurs de texte sont propres à chaque langue : minuscules, suppression des accents (option), mots vides, racinisation ou lemmatisation, gestion des sigles et termes composés (CNN, IoT, U-Net).
26.2 Recherche lexicale (niveau 1)
Fonction | Description
Champs pondérés | Titre ×3, mots-clés ×2,5, résumé ×2, auteurs ×2, texte ×1, bibliographie ×0,2 ; pondérations paramétrables.
Opérateurs | ET implicite, OU, SAUF, « expression exacte », troncature (*), recherche par champ : auteur:, annee:, type:, axe:, langue:.
Synonymes | Extension de la requête par le lexique thématique, activable et signalée à l'utilisateur.
Fautes de frappe | Tolérance d'une ou deux lettres et suggestion « Vouliez-vous dire… ? ».
Autocomplétion | Titres, mots-clés, auteurs et thèmes, en moins de 200 ms.
Facettes | Type, année, axe, langue, auteur, directeur ou encadrant, classement de la venue (Q1 à Q4, CORE), avec effectifs.
Tri et pagination | Tri par pertinence (défaut), année ou titre ; pagination côté serveur (10, 20 ou 50 résultats).
Résultat affiché | Titre, auteurs, année, type, axes, badge de classement (Partie 1), extrait du passage le plus pertinent avec termes surlignés et numéro de page, actions.
Export | Liste des résultats en BibTeX et CSV, comme en Partie 1 (§3.7.3).
26.3 Recherche sémantique (niveau 2)
Requête en langage naturel : l'utilisateur saisit une phrase, par exemple « comment protéger les échanges d'images dans les objets connectés ».
Représentations vectorielles : modèles de phrases multilingues pré-entraînés et libres (par exemple paraphrase-multilingual, multilingual-e5 ou LaBSE). Le choix est laissé à l'équipe et justifié par l'évaluation (§31).
Index vectoriel : recherche des plus proches voisins (pgvector, FAISS, OpenSearch ou équivalent), avec similarité cosinus.
Agrégation par document : meilleur passage, combiné à la similarité titre-résumé.
Seuil minimal de similarité, pour éviter d'afficher des résultats sans rapport.
Recherche translingue : une requête en français retrouve des documents en anglais, et inversement.
26.4 Recherche hybride et classement
Figure 4 – Flux d'une recherche : lexicale, sémantique ou hybride.
Fusion des deux classements par Reciprocal Rank Fusion (RRF, paramètre k = 60) ou par combinaison pondérée avec un poids réglable.
Mode par défaut : hybride si le niveau 2 est activé, lexical sinon ; l'utilisateur peut changer de mode.
Option (niveau 3) : reclassement des 50 premiers résultats par un modèle de type cross-encoder.
Option : bonus de récence, réglable par le super-administrateur.
26.5 Explication des résultats
Chaque résultat propose un volet « Pourquoi ce résultat ? » indiquant les termes trouvés, le passage sémantiquement proche, la contribution de chaque composante au score, ainsi que les thèmes associés. Cette transparence renforce la confiance des utilisateurs et facilite la mise au point du moteur.
26.6 Documents similaires et exploration par thématique
Documents similaires (souhaitable) : sur la fiche d'un document, les cinq documents les plus proches par titre et résumé, hors lui-même, dans le respect de la visibilité.
Page « Thématiques » (indispensable) : liste des axes de recherche et des thèmes du lexique. Chaque thème indique le nombre de documents, ses mots-clés principaux et ses documents récents ; un clic lance la recherche filtrée sur ce thème.
Carte thématique (optionnelle) : regroupement automatique des documents (clustering ou modélisation de sujets de type BERTopic), affiché sur une carte interactive, avec des groupes nommés par leurs mots-clés et une évolution par année.
26.7 Fonctions optionnelles (niveau 3)
Questions-réponses sur le corpus public : la réponse est rédigée uniquement à partir de passages retrouvés, avec citation obligatoire (document et page) et refus de répondre si aucune source n'est suffisante. Le modèle s'exécute localement ; la fonction est activée par le super-administrateur et accompagnée de l'avertissement « Réponse générée automatiquement : vérifier dans les sources ».
Alertes : un membre enregistre une recherche et reçoit un courriel hebdomadaire lorsqu'un nouveau document correspondant est publié.
Recherche par document exemple : le dépôt d'un PDF ou d'un résumé retrouve les travaux proches.
26.8 Options technologiques
Conformément à la Partie 1 (§5.1), le choix des outils est libre. Le traitement du langage peut être confié à un micro-service Python distinct du back-office principal, quel que soit le langage de celui-ci ; les deux communiquent par une API interne ou une file de tâches.
Couche | Options possibles (non exhaustif)
Extraction du texte PDF | PyMuPDF, pdfplumber, Apache Tika, pdf-parse (Node.js)
Métadonnées d'articles | GROBID, heuristiques et expressions régulières
OCR | Tesseract, OCRmyPDF
Détection de la langue | langdetect, fastText, lingua
Traitement du langage | spaCy, NLTK, scikit-learn, Hugging Face Transformers
Mots-clés et résumé extractif | YAKE, RAKE, KeyBERT, TextRank (sumy, pytextrank)
Représentations vectorielles | sentence-transformers (multilingual-e5, paraphrase-multilingual-MiniLM, LaBSE)
Index lexical | PostgreSQL (recherche plein texte), OpenSearch ou Elasticsearch, Meilisearch, Typesense, Whoosh
Index vectoriel | pgvector, FAISS, OpenSearch kNN, Qdrant, Chroma
File de tâches | Celery, RQ, BullMQ
Antivirus et stockage | ClamAV ; disque hors racine web, ou MinIO / S3
27. Interfaces utilisateur
27.1 Page de recherche publique
Figure 5 – Maquette de la page de recherche publique (données fictives).
Barre de recherche avec autocomplétion et sélecteur de mode (lexicale, sémantique, hybride).
Filtres repliables (type, année, axe, langue…) avec effectifs ; sur mobile, les filtres s'ouvrent dans un panneau.
Liste de résultats : titre, auteurs, année, badges de type et d'axe, extrait surligné avec numéro de page, actions (fiche, PDF, similaires, « Pourquoi ce résultat ? »).
Nombre de résultats et temps de réponse ; pagination ; tri.
Absence de résultat : suggestions de reformulation, thèmes proches, proposition de basculer en mode sémantique.
Adresse (URL) partageable, qui reprend la requête, le mode et les filtres.
Navigation clavier complète et libellés accessibles (WCAG 2.1 AA).
27.2 Fiche détaillée d'un document
Titre, auteurs (liens vers les pages des chercheurs), type, année, langue.
Résumé, avec étiquette d'origine et onglet par langue.
Mots-clés cliquables (lancent une recherche) et axes de recherche.
Métadonnées : DOI, revue ou conférence, classement (Partie 1).
Table des matières pour les thèses (si extraite).
Téléchargement du PDF selon la visibilité ; export BibTeX ; référence à copier.
Documents similaires ; lien vers la fiche de publication ou de thèse correspondante.
27.3 Back-office : module « Documents »
Liste des documents avec filtres (statut, type, année, déposant) et indicateur d'état de traitement.
Téléversement, écran de vérification (§25.7), actions en lot (changer la visibilité, relancer le traitement, retirer, exporter).
Gestion du lexique thématique et des synonymes (ajout, modification, suppression, import CSV).
Paramètres du moteur, réservés au super-administrateur : pondérations, seuil sémantique, poids de la fusion, modèle de représentation, taille des passages.
État des index et bouton de réindexation.
27.4 Pilotage et statistiques
Requêtes les plus fréquentes, requêtes sans résultat, taux de clics, temps de réponse, documents les plus consultés, répartition des modes de recherche.
Tableau de couverture : part des documents publiés avec résumé validé, mots-clés, axes ; documents en échec.
Les requêtes des visiteurs anonymes sont enregistrées sans identité ni adresse IP, et conservées 12 mois. Elles servent à enrichir le lexique thématique.
28. Modèle de données
Le modèle de la Partie 1 (§6.2) et celui de la Partie 2 (§20.1) sont complétés comme suit.
Entité existante | Modification
Publication (Partie 1) | Remplacement du champ urlPdf par documentId (relation vers Document).
These, MasterSoutenu (Partie 2) | Ajout de documentId pour lier la fiche au manuscrit.
AxeRecherche (Partie 1) | Ajout de descriptionPourClassement (texte servant à la classification automatique).
Nouvelle entité | Attributs principaux
Document | id, type, titre, langue, annee, visibilite, dateFinEmbargo, statut, publicationId, theseId, masterId, resumeAuteur, resumeAuto, origineResume, nbPages, attestationDroits, attestationLe, versionPipeline, creePar, creeLe, publieLe
DocumentFichier | id, documentId, version, cheminStockage, format, tailleOctets, empreinteSha256, estCourant, scanAntivirus, televerseLe, televersePar
DocumentAuteur | documentId, chercheurId ou auteurExterne, ordre, role (auteur, directeur, encadrant)
MotCle | id, libelle, langue, termeLexiqueId
DocumentMotCle | documentId, motCleId, origine (auteur, automatique, manuel), score
LexiqueTerme | id, termeCanonique, variantes (fr, en), axeId
Synonyme | id, terme, equivalents, langue
DocumentAxe | documentId, axeId, score, valide
Passage | id, documentId, ordre, section, pageDebut, pageFin, langue, texte, embedding
TraitementJob | id, documentId, etape, statut, debut, fin, message, tentative, versionPipeline
RequeteLog | id, dateHeure, texte, mode, nbResultats, dureeMs, clic (sans identité ni adresse IP pour les anonymes)
Alerte (optionnelle) | id, utilisateurId, requete, frequence, derniereExecution
29. Interfaces de programmation (API)
Méthode et chemin | Rôle | Description
POST /api/documents | Chercheur, Admin | Téléverse un fichier (multipart) et crée le document.
GET /api/documents/{id} | Selon visibilité | Fiche d'un document.
PATCH /api/documents/{id} | Admin, auteur | Modifie métadonnées, résumé, mots-clés, axes, visibilité.
POST /api/documents/{id}/publish | Admin | Publie le document dans les index.
POST /api/documents/{id}/reprocess | Admin | Relance le traitement.
DELETE /api/documents/{id} | Admin | Retire le document des index.
GET /api/documents/{id}/file | Selon visibilité | Télécharge le fichier (lien signé à durée limitée si accès restreint).
GET /api/documents/{id}/similar | Selon visibilité | Documents similaires.
GET /api/search?q=&mode=lexical|semantic|hybrid&type=&annee=&axe=&langue=&page= | Public | Recherche ; ne renvoie que des documents visibles pour l'appelant.
GET /api/search/suggest?q= | Public | Autocomplétion et « Vouliez-vous dire ».
GET /api/themes | Public | Axes et thèmes avec effectifs et mots-clés.
POST /api/search/ask | Public (option) | Questions-réponses avec citations (niveau 3).
GET, POST /api/admin/lexique | Admin | Gestion du lexique thématique et des synonymes.
GET /api/admin/index/status | Super-admin | État des index.
POST /api/admin/index/rebuild | Super-admin | Reconstruction des index.
GET /api/admin/search/stats | Admin | Statistiques de recherche et tableau de couverture.
30. Exigences non fonctionnelles
30.1 Performance
Les valeurs ci-dessous supposent un corpus de référence de 10 000 documents, dont 500 thèses ou mémoires de 200 pages environ, et 50 utilisateurs simultanés.
Opération | Objectif
Recherche lexicale (95e centile) | moins de 1 seconde
Recherche hybride (95e centile) | moins de 2 secondes
Autocomplétion | moins de 200 ms
Traitement d'un article de 15 pages (PDF natif) | moins de 2 minutes
Traitement d'une thèse de 300 pages (PDF natif) | moins de 10 minutes
Traitement d'une thèse scannée de 300 pages (OCR) | moins de 45 minutes
Publication ou retrait visible dans les résultats | moins de 1 minute
30.2 Sécurité
Analyse antivirus de chaque fichier, contrôle du type réel (et pas seulement de l'extension), limite de taille.
Stockage des fichiers hors de la racine web ; accès restreint par lien signé à durée limitée.
Limites de ressources (temps, mémoire) sur l'extraction, pour éviter qu'un PDF piégé ne bloque le serveur.
Aucune exécution de contenu actif du fichier (scripts, macros).
Échappement des opérateurs du langage de requête et protection contre l'injection.
Limitation du débit sur la recherche et le téléchargement, contre l'aspiration massive du fonds.
Journalisation des dépôts, publications, retraits et téléchargements dans le journal d'audit (Partie 1, §4.1).
30.3 Transparence et usage responsable de l'IA
Tout contenu produit automatiquement est étiqueté comme tel et validé par un humain avant publication.
La version du pipeline, des modèles et des paramètres est enregistrée pour chaque document, ce qui rend les résultats reproductibles.
Le corpus est majoritairement en anglais : l'évaluation est reportée par langue afin de détecter un éventuel biais.
Aucune donnée non publique ne quitte les serveurs du laboratoire (§23.3).
30.4 Accessibilité, langues et maintenabilité
Accessibilité WCAG 2.1 niveau AA (Partie 1, §5.2.3).
Interface en français, avec préparation de l'anglais ; documents traités en français et en anglais ; arabe optionnel.
Modèles et paramètres modifiables sans redéploiement.
Tests automatisés : extracteurs testés sur un jeu de PDF, et test de non-régression de la recherche sur le jeu de requêtes (§31).
31. Évaluation de la qualité du moteur
31.1 Corpus d'essai
L'évaluation s'appuie sur un corpus d'au moins 100 documents : les publications 2025 du laboratoire (une quarantaine d'articles de conférences et de revues dans le rapport 2025), au moins 5 thèses et quelques mémoires si les auteurs les fournissent, et une variété de formats (PDF natifs, deux colonnes, scannés ; français et anglais). Les manuscrits non publics ne sont utilisés que dans l'environnement de test protégé et ne sont pas versés dans un dépôt public.
31.2 Jeu de requêtes et jugements de pertinence
Un jeu d'au moins 30 requêtes couvre les mots exacts, les synonymes, les questions en langage naturel, les requêtes françaises sur des documents anglais et les sigles. Dix exemples sont donnés en Annexe H. Les jugements de pertinence (non pertinent, pertinent, très pertinent) sont établis par deux annotateurs au moins ; les désaccords sont tranchés par l'encadrant.
31.3 Métriques et seuils de recette
Les seuils sont des propositions de départ, à confirmer avec l'encadrant.
Composant | Mesure | Seuil proposé
Extraction du texte | PDF natifs traités sans erreur | 98 % ou plus
Métadonnées | Exactitude du titre ; de l'année ; F1 des auteurs | 90 % ; 95 % ; 85 % ou plus
Résumé de l'auteur | Détection quand il est présent (PDF natifs) | 90 % ou plus
Résumé automatique | Note moyenne de lisibilité et de fidélité (1 à 5) par deux relecteurs sur 20 documents ; ROUGE-L publié à titre indicatif | 3,5 ou plus
Mots-clés automatiques | Part des mots-clés de l'auteur retrouvés parmi les 10 proposés | 50 % ou plus
Axes de recherche | Exactitude du premier axe proposé | 70 % ou plus
Recherche lexicale (base de référence) | nDCG@10 ; précision@10 | 0,60 ou plus ; 0,60 ou plus
Recherche hybride | Gain relatif de nDCG@10 sur les requêtes sémantiques et translingues, par rapport au lexical seul | +10 % ou plus
Temps de réponse | 95e centile | Voir §30.1
Confidentialité | Fuites de documents non autorisés (résultats, facettes, suggestions, similaires, extraits) | 0 (test bloquant)
31.4 Démarche recommandée
Construire d'abord la base de référence lexicale et la mesurer.
Ajouter les composants de NLP un par un (résumé, mots-clés, axes, recherche sémantique, fusion).
Mesurer l'apport de chaque composant et présenter un tableau comparatif dans le rapport de tests.
Analyser les échecs (requêtes mal traitées, documents mal extraits) et proposer des pistes d'amélioration.
Un composant qui n'améliore pas les mesures doit être signalé et peut être désactivé : il est plus utile de démontrer un gain mesuré que d'empiler des techniques.
32. Récapitulatif des exigences du module
Priorités : M = indispensable, S = souhaitable, C = optionnelle.
ID | Exigence | Priorité
RS-01 | Téléversement de PDF depuis le back-office avec contrôles (type, taille, antivirus). | M
RS-02 | Traitement asynchrone avec statuts, journal et reprise sur erreur. | M
RS-03 | Extraction du texte des PDF natifs avec numéro de page. | M
RS-04 | Extraction des métadonnées (titre, auteurs, année, DOI, mots-clés), pré-remplies et modifiables. | M
RS-05 | Extraction du résumé de l'auteur (français et anglais). | M
RS-06 | Écran de vérification avant publication. | M
RS-07 | Niveaux de visibilité, embargo, et filtrage appliqué dans l'index. | M
RS-08 | Index plein texte lexical avec champs pondérés. | M
RS-09 | Page de recherche publique : facettes, surlignage, pagination, tri. | M
RS-10 | Fiche détaillée d'un document. | M
RS-11 | Rattachement aux fiches Publication, Thèse et Mastère. | M
RS-12 | Recherche par thématique : page « Thématiques » et filtre par axe. | M
RS-13 | Corpus d'essai, jeu de requêtes, métriques et rapport de tests. | M
RS-14 | OCR des PDF scannés. | S
RS-15 | Résumé automatique extractif. | S
RS-16 | Mots-clés automatiques et lexique thématique avec synonymes. | S
RS-17 | Proposition automatique des axes de recherche. | S
RS-18 | Découpage en passages et renvoi à la page dans les résultats. | S
RS-19 | Recherche sémantique multilingue. | S
RS-20 | Recherche hybride avec fusion des classements. | S
RS-21 | Documents similaires. | S
RS-22 | Autocomplétion et « Vouliez-vous dire ». | S
RS-23 | Volet « Pourquoi ce résultat ? ». | S
RS-24 | Statistiques de recherche et tableau de couverture. | S
RS-25 | Export BibTeX et CSV des résultats. | S
RS-26 | Gestion des versions d'un document. | S
RS-27 | Carte thématique. | C
RS-28 | Questions-réponses avec citations. | C
RS-29 | Alertes par courriel. | C
RS-30 | Reclassement par modèle de type cross-encoder. | C
RS-31 | Résumé génératif validé par un humain. | C
RS-32 | Navigation par chapitre dans les thèses. | C
33. Impacts, planning et évaluation pour l'ensemble du projet
33.1 Impacts sur les Parties 1 et 2
Section | Amendement
Partie 1, §3.7 (publications) | Le champ « Fichier PDF » est remplacé par la relation vers Document ; la recherche plein texte de §3.7.3 est déléguée au moteur.
Partie 1, §3.3.2 (page d'un chercheur) | L'onglet Publications affiche aussi les thèses et mémoires encadrés, avec accès au document selon sa visibilité.
Partie 1, §3.6 (axes) | Chaque axe dispose d'une page listant ses documents, et sa description sert à la classification automatique.
Partie 1, §4.2 et §4.3 | Droits du §23.1 ; nouveau module 4.3.8 « Documents et moteur de recherche ».
Partie 1, §5.2.2 et §5.2.4 | Sécurité renforcée par le §30.2 ; traitement des documents en français et en anglais.
Partie 1, §7 (parcours) | Nouveau parcours 7.5 : le visiteur cherche par thématique et ouvre une fiche ; nouveau parcours 7.6 : l'administrateur téléverse, vérifie et publie un document.
Partie 2, formulaires F7, F13, F14 | Ajout d'un lien vers le document (article ou manuscrit) lorsqu'il existe.
Partie 2, axes et lexique | Les axes de recherche et le lexique thématique sont partagés avec la Partie 3.
33.2 Livrables additionnels de la Partie 3
Spécification technique du pipeline (schémas, choix des outils et des modèles, justifiés).
Code du pipeline d'extraction et du service de recherche, avec README.
Liste du corpus d'essai (sans manuscrits non publics dans le dépôt) et jeu de requêtes avec jugements de pertinence.
Rapport d'évaluation : métriques par composant, comparaison de la base lexicale avec les apports du NLP, analyse d'erreurs.
Guide d'utilisation pour le visiteur, le déposant et l'administrateur.
Démonstration de bout en bout (Annexe G).
33.3 Planning consolidé
Phase | Description | Durée | Partie
1 à 7 | Phases de la Partie 1 (§8.1) | 17 semaines | 1
8 – Module Rapport d'activité | Formulaires, règles, campagnes, workflow (§20.3) | 3 semaines | 2
9 – Génération, téléchargement et recette | Gabarit, génération Word/PDF/Excel, page « Rapports », import, tests | 2 semaines | 2
10 – Ingestion et extraction | Téléversement, extraction du texte et OCR, métadonnées, résumé, écran de vérification | 3 semaines | 3
11 – Indexation et recherche | Index lexical, recherche à facettes, puis mots-clés, axes, recherche sémantique et hybride | 3 semaines | 3
12 – Interfaces, évaluation et recette | Pages publiques, fiche, back-office, corpus d'essai, métriques, tests de sécurité | 2 semaines | 3
La durée cumulée, si les phases se suivent, est de 30 semaines. Les Parties 2 et 3 sont largement indépendantes : après la phase 4, qui livre le modèle de données et l'API de base, elles peuvent être confiées à des sous-équipes distinctes et menées en parallèle, ce qui ramène la durée à environ 22 semaines. Les points d'intégration sont les entités partagées (Chercheur, Publication, Thèse, Axe). Dans la Partie 3, la base lexicale doit être livrée et mesurée avant tout composant de NLP.
33.4 Critères d'évaluation
Critère | Pondération | Éléments évalués
Complétude fonctionnelle (Partie 1) | 20 % | Fonctionnalités du site public et du back-office opérationnelles
Qualité technique | 15 % | Architecture, code, sécurité, gestion des erreurs, tests
Interface utilisateur | 10 % | Ergonomie, responsive, accessibilité, esthétique
Interface d'administration | 5 % | Complétude, intuitivité, gestion des rôles, journal d'audit
Module Rapport d'activité (Partie 2) | 15 % | Formulaires, calculs, contrôles, génération et téléchargement du rapport, réussite du jeu d'essai
Moteur de recherche (Partie 3) | 20 % | Ingestion, extraction, indexation, recherche, confidentialité, qualité mesurée sur le jeu d'essai
Documentation | 10 % | Rapport de conception, guides, README, rapport d'évaluation
Présentation / Soutenance | 5 % | Clarté de l'exposé, démonstration, réponses aux questions
33.5 Risques et parades (Partie 3)
Risque | Parade
PDF mal extraits (deux colonnes, scannés, formules) | OCR, jeu de PDF de test, nettoyage du texte, validation humaine.
Métadonnées ou résumés erronés | Indicateurs de confiance, écran de vérification obligatoire, priorité au résumé de l'auteur.
Modèles de NLP trop lourds pour le serveur | Modèles légers, représentations pré-calculées à l'ingestion, exécution sur processeur, traitement asynchrone.
Faible qualité sémantique sur un vocabulaire spécialisé ou multilingue | Recherche hybride, lexique thématique, évaluation par langue.
Diffusion non autorisée de documents | Visibilité privée par défaut, attestation de droits, filtrage dans l'index, tests de fuite bloquants.
Corpus d'essai insuffisant ou tardif | Dépôt progressif des documents dès la phase 10, avec l'appui des chercheurs.
Résumés génératifs inexacts | Extractif par défaut, génératif optionnel avec validation humaine et étiquette.
34. Annexes de la Partie 3
Annexe G – Scénario de bout en bout
Cet exemple est illustratif ; les valeurs chiffrées ne sont pas des exigences.
1.  Un administrateur téléverse le manuscrit d'une thèse soutenue (PDF de 240 pages) et le rattache à la fiche F13. La visibilité initiale est « Privé ».
2.  Le site contrôle le fichier (type, taille, antivirus, doublon) et lance le traitement asynchrone ; le statut passe à « En traitement ».
3.  Le pipeline extrait le texte page par page, détecte le français, retire les en-têtes et pieds de page et met la bibliographie à part.
4.  Il repère le résumé en français et l'abstract en anglais, propose huit mots-clés, rapproche le directeur de thèse de sa fiche membre et propose l'axe « Intelligence artificielle » avec un score de confiance.
5.  Le manuscrit est découpé en quelques centaines de passages, dont les représentations vectorielles sont calculées. Le statut passe à « À vérifier » et l'administrateur reçoit un courriel.
6.  L'administrateur ouvre l'écran de vérification, corrige le titre, ajoute un mot-clé, valide les axes, choisit « Public – résumé seul » avec un embargo de 12 mois et coche l'attestation de droits.
7.  Il publie : le document entre dans les deux index en moins d'une minute.
8.  Un visiteur recherche « allocation dynamique des ressources dans le cloud » : la thèse apparaît avec l'extrait du passage surligné et son numéro de page ; le PDF n'est pas téléchargeable.
9.  Le visiteur ouvre la fiche, lit le résumé et clique sur « Documents similaires » : trois travaux voisins s'affichent.
10.  À la fin de l'embargo, la visibilité passe automatiquement à « Public » et le PDF devient téléchargeable.
Annexe H – Jeu de requêtes d'essai (extrait)
Ces requêtes s'appuient sur les titres de productions du rapport 2025. Les documents attendus sont à confirmer par les annotateurs une fois le corpus déposé.
N° | Requête | Difficulté visée | Documents attendus (titres abrégés)
1 | segmentation de gliomes | Termes exacts et variantes | Multi-Label Glioma Segmentation Post-Treatment… ; BrainReportAI… Low-Grade Glioma Segmentation…
2 | chiffrement léger d'images pour l'IoT | Français vers anglais | Light-Crypt… ; Secure Image Transmission in IoT… ASCON… ; Adaptive Chaotic-Neural Ascon Image Encryption…
3 | recommandation de médicaments par graphes | Français vers anglais, sens | Adversarial Graph Neural Network for Medication Recommendation… ; Towards a Better Prescription: Graph AutoEncoder… ; Hybrid VAE and GNN… Drug Recommendation
4 | tatouage vidéo | Français vers anglais | Deep Hybrid Conv2D–Swin Transformer… Video Watermarking (proche : dissimulation de données dans la vidéo)
5 | diagnostic du cancer du sein explicable | Sens, paraphrase | Mammography Lexicon-Based Explainable Artificial Intelligence…
6 | embryon humain | Français, articles et thèse | Interpretable Human Embryo Image Segmentation… ; Early Human Embryo Stages Detection… ; thèse sur la sélection d'embryons
7 | signaux ECG sécurité | Plusieurs termes | Dynamic Chaotic-ASCON Encryption: ECG Security… ; ECG-Based Stress Surveillance…
8 | allocation dynamique des ressources cloud | Manuscrit de thèse en français | Thèse sur l'allocation dynamique des ressources cloud par agents mobiles
9 | résumé automatique de textes | Sens, sigle absent | Towards Hybrid Summarization integrating BART Generation…
10 | Gaussian splatting ressources limitées | Terme rare, mélange de langues | Thèse sur l'optimisation des algorithmes 3D et 4D Gaussian Splatting…
Annexe I – Glossaire du traitement du langage et de la recherche
Terme | Définition
Index inversé | Structure associant chaque mot aux documents qui le contiennent, base de la recherche plein texte.
TF-IDF | Pondération d'un mot selon sa fréquence dans un document et sa rareté dans le corpus.
BM25 | Fonction de classement lexical, évolution du TF-IDF, prenant en compte la longueur des documents.
Racinisation / lemmatisation | Ramener les mots à leur racine ou leur forme de base (« chiffrements » vers « chiffrement »).
Mot vide | Mot très fréquent et peu informatif (le, de, and, of), ignoré à l'indexation.
Embedding (représentation vectorielle) | Vecteur de nombres représentant le sens d'un texte ; deux textes de sens proche ont des vecteurs proches.
Similarité cosinus | Mesure de proximité entre deux vecteurs, fondée sur l'angle qui les sépare.
kNN | Recherche des k plus proches voisins d'un vecteur dans un index.
RRF | Reciprocal Rank Fusion : méthode simple de fusion de plusieurs classements.
Cross-encoder | Modèle qui évalue conjointement une requête et un passage pour reclasser les meilleurs résultats.
OCR | Reconnaissance optique de caractères : conversion d'une image de texte en texte.
Résumé extractif / génératif | Extractif : sélection de phrases du texte ; génératif : rédaction d'un nouveau texte par un modèle.
TextRank | Algorithme de graphe qui sélectionne les phrases les plus centrales d'un texte.
Passage (chunk) | Morceau de texte de taille fixe (200 à 300 mots) indexé séparément.
RAG | Génération augmentée par recherche : un modèle rédige une réponse à partir de passages retrouvés.
Facette | Filtre à choix multiples avec effectifs (type, année, axe…).
Lexique thématique | Liste de termes du domaine avec variantes et synonymes, servant à normaliser et à étendre les requêtes.
Précision@k, nDCG@k | Mesures de la qualité des k premiers résultats ; nDCG tient compte du rang et du degré de pertinence.
Document établi par l'encadrant : Mohamed Sahbi Bahroun  –  ISI El Manar, Université de Tunis El Manar
Ce document constitue le référentiel contractuel du projet pour les étudiants de 2e année IDL.
Page linked in de limtic
Exemple de page google scholar pour chaque chercheur (à faire de même dans le site)