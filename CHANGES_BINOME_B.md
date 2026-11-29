# CHANGES_BINOME_B — Module Rapport d'Activité

Branche : `binome-b-rapport`  
Dernière mise à jour : 2026-11-29  
Périmètre : chapitres 11–21 du cahier des charges v3.0, formulaires F1, F2, F13–F18.  
Endpoints : `/api/admin/report/**` (`@PreAuthorize("hasRole('ADMIN')")`)  
Source de vérité : [`docs/B_spec.md`](docs/B_spec.md)

---

## Corrections du code A

### C-01 — Version Lombok inexistante dans le POM

**Fichier :** `backend/infra/core-service/pom.xml`  
**Problème :** `<lombok.version>1.18.42</lombok.version>` — cette version n'existe pas.  
**Correction :** `1.18.42` → `1.18.46` (disponible dans `~/.m2/repository`).  
**Impact :** Aucun changement fonctionnel.  
**Résultat :** BUILD SUCCESS 100 fichiers (commit 1).

### C-02 — Extension SoutenanceService : POST/PUT thèses et mastères

**Fichier :** `service/SoutenanceService.java`  
**Problème :** Seul le DELETE existait (signalé dans CHANGES_BINOME_A §6).  
**Correction :** Ajout de `createThese`, `updateThese`, `createMasterSoutenu`, `updateMasterSoutenu`
avec validation et AuditLogService. Ajout des dépendances `ChercheurRepository`,
`DoctorantRepository`, `MasterienRepository`.  
**Impact :** Aucune entité A modifiée.

### C-03 — Extension ImportService : types conventions et projets

**Fichiers :** `service/ImportService.java`, `controller/ImportController.java`  
**Correction :** Ajout de `importConventions` et `importProjets` + 2 repositories injectés
(`ConventionRepository`, `ProjetRepository`).  
**Formats CSV :**
- `conventions` : `annee;reference;type;partenaire;objet`
- `projets` : `intitule;coordinateur;annee;partenaire`

---

### C-04 — Liaison du chef de structure et correction transactionnelle

**Fichiers :** `entity/StructureIdentite.java`, `service/ReportDataService.java`  
**Problème :** `getIdentite()` était annoté `@Transactional(readOnly = true)` tout en appelant `save()` à l'initialisation, et ne rattachait pas le `Chercheur` ayant `directeur=true`.  
**Correction :** Ajout du champ nullable `chef` (`@ManyToOne` vers `Chercheur`) sur `StructureIdentite` et suppression de `readOnly = true` sur `getIdentite()`, qui pré-remplit `universite`, `codeStructure` (`LR16ES06`), `denominationLR` et `chef` (le chercheur `directeur=true`).

---

## État de compilation

| Compilation | Fichiers | Résultat | Durée |
|-------------|----------|----------|-------|
| Commit 1 — fix lombok | 100 | ✅ BUILD SUCCESS | 10 s |
| Commit 2 — module rapport complet | 136 | ✅ BUILD SUCCESS | 9,5 s |
| Commit 3 — fix `getIdentite()` + `chef` | 136 | ✅ BUILD SUCCESS | 9,8 s |
| Commit 4 — RecapService + CheckService + Preview + Tests | 142 | ✅ BUILD SUCCESS | 2,2 s |
| Commit 5 — Génération DOCX/PDF/XLSX/CSV + Téléchargement + Gabarit | 155 | ✅ BUILD SUCCESS | 18,2 s |

### Tests unitaires (JUnit 5)

| Test | Vérifie | Résultat |
|------|---------|----------|
| `testCorpsABEtCadresCalcul` | Corps A=2, B=2, cadres=1, numérotation romaine I/II/III/IV | ✅ |
| `testComptagePublicationsImpacteesSelonRegle` | Défaut WOS→1 impactée ; règle WOS,SCOPUS→2 | ✅ |
| `testComptageThesesDeLAnnee` | 2 thèses 2025 comptées, 1 de 2024 ignorée | ✅ |
| `testControlesBloquantsEtAvertissements` | CIN_INVALIDE bloquant, PUB_SANS_AUTEUR_INTERNE bloquant, BUDGET_DEPASSEMENT avert., THESE_SANS_ENCADRANT avert. | ✅ |
| `testPropositionBilanEtPreviewWithCin` | Bilan ≤500 chars, sections 1/2/3/4, sous-numéro 4.1, CIN null sans withCin, CIN affiché avec withCin | ✅ |
| `testGenerationDocxEtReouverturePoiAvecEtSansCin` | Génération DOCX, réouverture POI (`XWPFDocument`), totaux, bandeau/annexe provisoire, absence/présence CIN, PDF + XLSX | ✅ |

**Tests run: 6, Failures: 0, Errors: 0** — `mvn test` BUILD SUCCESS.

---

## Prérequis — état

| Prérequis | Version | Statut |
|-----------|---------|--------|
| Java | OpenJDK 25.0.5 | ✅ (compile et démarre Tomcat/Spring Boot 3.3.0) |
| Maven | 3.9.11 | ✅ |
| Node.js | v22.22.2 | ✅ |
| Python 3 | 3.14.10 | ✅ |
| Docker | 29.10.0 | ✅ (conteneur `iatech_postgres` actif, sans port 5432 exposé) |
| PostgreSQL 5432 | Local | ❌ Un PostgreSQL local occupe `127.0.0.1:5432` avec auth `ident` (`FATAL: Ident authentication failed for user "postgres"`), empêchant `core-service` et `docker compose` d'utiliser `5432`. |

**→ Action requise sur l'hôte pour démarrer `./start.sh` :**
1. Arrêter le PostgreSQL local qui bloque le port 5432 : `sudo systemctl stop postgresql`
2. Démarrer la base Docker du projet (`iatech-postgres` sur `5432:5432`) : `docker compose up -d db`
3. Lancer `./start.sh` et vérifier `http://localhost:8082/swagger-ui.html`.

---

## Fichiers Word manquants

Toujours absents — dès réception, placer à la racine :
- `Cahier_des_charges_LIMTIC_v3.0.docx` → `docs/cahier.md` (pandoc)
- `rapport_activite_2025_v010320261.docx` → `tools/rapport_template/rapport_2025.docx`

---

## Nouvelles entités créées (Binôme B — tables nouvelles uniquement)

Aucune entité du binôme A n'a été modifiée. Toutes les nouvelles tables sont indépendantes
et seront créées par `ddl-auto: update` au démarrage de Spring.

| Entité | Table | Rôle |
|--------|-------|------|
| `StructureIdentite` | `structure_identite` | F1 : identité du laboratoire (singleton, pré-rempli Univ. Tunis El Manar / LR16ES06) |
| `StatutCampagne` *(enum)* | — | PREPARATION, SAISIE_OUVERTE, REVUE, CLOTUREE |
| `Campagne` | `campagnes_rapport` | Une par année (unique sur `annee`) ; arrêté budget défaut 31/10 |
| `TexteRapport` | `textes_rapport` | F2 : historique ≤ 500c, thématiques, bilan global ≤ 500c |
| `RubriqueBudget` *(enum)* | — | 11 rubriques DGRS + TOTAL |
| `LigneBudget` | `lignes_budget` | Crédits disponibles / engagés ; reliquat = disponibles − engagés (transient) |
| `TypeConvention` *(enum)* | — | SOCIO_ECONOMIQUE, COOPERATION_INTERNATIONALE |
| `Convention` | `conventions` | annee, reference, type, partenaire, objet |
| `Projet` | `projets` | intitule, coordinateur, annee, partenaire |
| `Brevet` | `brevets` | type, annee, reference, description |
| `ObtentionVegetale` | `obtentions_vegetales` | titre, annee, reference |
| `Habilitation` | `habilitations` | titre, titulaire + encadreur (FK Chercheur nullable + champ texte externe) |
| `ReglesRapport` | `regles_rapport` | Clé PK, valeur, valeurDefaut, description |
| `GabaritRapport` | `gabarits_rapport` | JSON des sections/tableaux ordonnés (« Modèle 2025 » créé au démarrage) |
| `RapportGenere` | `rapports_generes` | Version, nature (`PROVISOIRE`/`FINALE`), format, chemin hors `/uploads`, taille, SHA-256, `avecCin`, `snapshotJson` |
| `TelechargementRapport` | `telechargements_rapport` | Journalisation de chaque téléchargement (utilisateur, format, date, IP) |

### Règles paramétrables initialisées à la création d'une campagne

| Clé | Valeur défaut | Signification |
|-----|--------------|---------------|
| `publi_impactee_indexations` | `WOS` | Indexations comptant comme « impactées » |
| `publi_articles_chapitres_inclut` | `CONFERENCE_NATIONALE,CHAPITRE,OUVRAGE` | Types Publication dans la rubrique « articles et chapitres » |
| `doctorants_soutenus_comptabilises` | `false` | Doctorants soutenus dans l'année comptabilisés ou non |
| `projets_cooperation_internationale` | `false` | Projets comptabilisés dans « coopération internationale » (rapport 2025 affiche 0 / 5 projets listés) |

---

## Services créés (Binôme B — Commit 4)

| Service | Rôle |
|---------|------|
| `RecapService` | Calcule le tableau récapitulatif annuel (18 métriques), 4 règles paramétrables depuis `ReglesRapport`, filtres `isMembreActif`, `corpsOf`, `isPublicationImpactee`, `isDoctorantCompte`, etc. ; `proposeBilan()` génère un bilan textuel ≤ 500 chars |
| `CheckService` | 5 contrôles BLOQUANTS (F1 incomplète, F2>500c, CIN invalide/doublon, pub sans auteur interne, champ obligatoire manquant) + 5 AVERTISSEMENTS (bilan contradictoire, pub doublon, budget dépassement, thèse sans encadrant, budget non renseigné) |
| `ReportPreviewService` | Aperçu JSON complet (en-tête fixe, F1, F2, récapitulatif, 16 tableaux détaillés), numérotation dynamique, tri alpha/chrono, CIN masqué sauf `withCin=true` |
| `GabaritService` | Initialise « Modèle 2025 » au démarrage (`MODELE_2025`) |
| `DocxReportGenerator` | Génération Word `.docx` (POI XWPF) : page de garde, en-têtes répétés (`w:tblHeader`), surlignage jaune cellules de données (hors budget/titres/en-têtes), bandeau + annexe provisoire |
| `PdfReportGenerator` | Génération PDF (OpenPDF, sans LibreOffice) : filigrane diagonal provisoire, `setHeaderRows(1)`, annexe |
| `SpreadsheetReportGenerator` | Génération Excel `.xlsx`, CSV par tableau et archive `.zip` |
| `ReportGenerationService` | Orchestration génération, stockage hors `/uploads`, SHA-256, snapshot final immuable, téléchargement journalisé |

### DTOs créés (Commit 4)

| DTO | Description |
|-----|-------------|
| `ReportSummaryDTO` | Récapitulatif annuel avec `RubriqueRecap` (titre, numéro romain, lignes) et 18 compteurs |
| `ReportChecksDTO` | `canGenerateFinal`, bloquants/avertissements avec `CheckItem` (code, sévérité, rubrique, message, entité/id) |
| `ReportPreviewDTO` | Sections numérotées avec `SectionPreview` (type, titre, contenu, tableaux) et `TableauDetaille` (titre, colonnes, lignes, totalPhrase) |

---

## API créée (endpoints Binôme B)

Tous sous `@PreAuthorize("hasRole('ADMIN')")`.

| Méthode | URL | Description |
|---------|-----|-------------|
| GET | `/api/admin/report/identite` | F1 : identité de la structure |
| PUT | `/api/admin/report/identite` | Mise à jour F1 |
| GET | `/api/admin/report/campagnes` | Liste des campagnes |
| GET | `/api/admin/report/campagnes/{id}` | Détail campagne |
| GET | `/api/admin/report/campagnes/annee/{annee}` | Campagne par année |
| POST | `/api/admin/report/campagnes` | Créer campagne (+ init 4 règles) |
| PUT | `/api/admin/report/campagnes/{id}` | Modifier campagne |
| DELETE | `/api/admin/report/campagnes/{id}` | Supprimer (interdit si CLOTUREE) |
| GET | `/api/admin/report/campagnes/{id}/texte` | F2 : texte du rapport |
| PUT | `/api/admin/report/campagnes/{id}/texte` | Sauvegarder F2 (validation ≤ 500c) |
| GET | `/api/admin/report/campagnes/{id}/budget` | Budget de la campagne |
| PUT | `/api/admin/report/campagnes/{id}/budget` | Upsert ligne budget |
| DELETE | `/api/admin/report/budget/{ligneId}` | Supprimer ligne budget |
| GET | `/api/admin/report/conventions` | Liste conventions |
| POST | `/api/admin/report/conventions` | Créer convention |
| PUT | `/api/admin/report/conventions/{id}` | Modifier convention |
| DELETE | `/api/admin/report/conventions/{id}` | Supprimer convention |
| GET | `/api/admin/report/projets` | Liste projets |
| POST | `/api/admin/report/projets` | Créer projet |
| PUT | `/api/admin/report/projets/{id}` | Modifier projet |
| DELETE | `/api/admin/report/projets/{id}` | Supprimer projet |
| GET | `/api/admin/report/brevets` | Liste brevets |
| POST | `/api/admin/report/brevets` | Créer brevet |
| PUT | `/api/admin/report/brevets/{id}` | Modifier brevet |
| DELETE | `/api/admin/report/brevets/{id}` | Supprimer brevet |
| GET | `/api/admin/report/obtentions-vegetales` | Liste obtentions végétales |
| POST | `/api/admin/report/obtentions-vegetales` | Créer |
| PUT | `/api/admin/report/obtentions-vegetales/{id}` | Modifier |
| DELETE | `/api/admin/report/obtentions-vegetales/{id}` | Supprimer |
| GET | `/api/admin/report/habilitations` | Liste habilitations |
| POST | `/api/admin/report/habilitations` | Créer |
| PUT | `/api/admin/report/habilitations/{id}` | Modifier |
| DELETE | `/api/admin/report/habilitations/{id}` | Supprimer |
| GET | `/api/admin/report/regles` | 4 règles paramétrables |
| PUT | `/api/admin/report/regles/{cle}` | Modifier une règle (`{"valeur":"..."}`) |
| POST | `/api/admin/report/theses` | F13 : créer thèse soutenue |
| PUT | `/api/admin/report/theses/{id}` | F13 : modifier thèse soutenue |
| POST | `/api/admin/report/masters-soutenus` | F14 : créer mastère soutenu |
| PUT | `/api/admin/report/masters-soutenus/{id}` | F14 : modifier mastère soutenu |
| GET | `/api/admin/report/{year}/summary` | Tableau récapitulatif calculé (18 métriques + règles appliquées) |
| GET | `/api/admin/report/{year}/checks` | Contrôles avant génération (bloquants + avertissements) |
| GET | `/api/admin/report/{year}/preview?withCin=false` | Aperçu JSON complet (toutes sections, numérotation dynamique) |
| GET | `/api/admin/report/{year}/bilan-proposition` | Proposition automatique du bilan F2 (≤ 500 chars) |
| POST | `/api/admin/report/{year}/generate?format=&final=&withCin=` | Générer DOCX/PDF/XLSX (provisoire ou finale si clôturée et 0 bloquant) |
| GET | `/api/admin/report/{year}/versions` | Liste des versions générées |
| GET | `/api/admin/report/files/{versionId}/download?format=` | Téléchargement sécurisé DOCX/PDF/XLSX/ZIP (JWT + journalisé) |
| GET | `/api/admin/report/{year}/tables/{code}.csv?withCin=` | Export CSV d'un tableau détaillé |
| PATCH | `/api/admin/report/campagnes/{year}/status` | Clôture / réouverture de la campagne (`{"statut": "..."}`) |
| POST | `/api/admin/import/conventions` | Import CSV conventions |
| POST | `/api/admin/import/projets` | Import CSV projets |

---

## Entités du binôme A réutilisées (lecture seule)

| Entité A | Méthode/champ clé | Usage rapport |
|----------|------------------|---------------|
| `Chercheur` | `getCorps()`, `directeur=true` | Corps A/B, chef LR/UR |
| `Etablissement` | `universite` | Université de tutelle F1 |
| `Domaine` | liste des axes | Thématiques F2 |
| `Publication` | `estImpactee`, `indexation`, `annee`, `type` | §15.x toutes rubriques publications |
| `Doctorant` | `statut`, `axe` | §16.3 doctorants en cours |
| `Masterien` | `statut` | §16.4 mastériens en cours |
| `These` | `anneeSoutenance`, `encadrants` | §16.1 thèses soutenances (CRUD F13) |
| `MasterSoutenu` | `anneeSoutenance`, `encadrants` | §16.2 mastères soutenances (CRUD F14) |
| `Evenement` | `organiseParLabo`, `annee` | §17 séminaires/journées |
| `GradeCorps` | `corpsOf(grade)` | Calcul corps A/B |
| `AuditLogService` | `logAction()` | Journalisation toutes opérations rapport |
| `CinAttributeConverter` | — | Affichage CIN si withCin=true |

---

## Plan de travail (étapes suivantes)

1. ✅ **Corrections du code A** (C-01 à C-04)
2. ✅ **Entités + CRUD rapport** (Campagne, Convention, Projet, Brevet, Habilitation, Budget…)
3. ✅ **RecapService** : calcul récapitulatif avec 4 règles paramétrables
4. ✅ **CheckService** : contrôles bloquants + avertissements
5. ✅ **ReportPreviewService** : aperçu JSON complet (16 tableaux + numérotation dynamique)
6. ✅ **Tests JUnit 5** : 5 tests, 0 échecs
7. ✅ **Démarrer Docker + importer données 2025 + vérifier recette** :
   - `membres` (99), `publications` (50), `theses` (7), `masters` (14), `evenements` (1), `conventions` (5), `projets` (5) importés dans PostgreSQL.
   - `GET /api/admin/report/2025/summary` : corps A=12, corps B=30, doctorants=27, mastériens=15, cadres=15, ouvrages=0, articles/chapitres=3, brevets=0, obtentions=0, habilitations=0, thèses=7, mastères=14, séminaires=1, conventions socio-éco=5, coopération internationale=0. Publications impactées : **35** par défaut (`WOS`) et **47** avec `WOS,SCOPUS,AUTRES`.
   - Corrections en réel : `ImportService.importConventions` (repli `partenaire` ← `reference`) et `ReportPreviewService` (`@Transactional` sans `readOnly = true` pour l'auto-init de `StructureIdentite`).
8. ✅ **Génération Word (Apache POI XWPF)** avec surlignage jaune cellules données + en-têtes répétés
9. ✅ **Génération PDF (OpenPDF)** sans LibreOffice + filigrane provisoire
10. ✅ **Génération Excel (.xlsx) / CSV par tableau / ZIP**
11. ✅ **Téléchargement sécurisé JWT** + `TelechargementRapport` + stockage hors `/uploads`
12. ✅ **Version provisoire** (filigrane + annexe) / **version finale** (campagne clôturée, 0 bloquant, snapshot immuable)
13. ✅ **Frontend Angular** (`ia-technology-frontend`) :
    - Modèles (`src/app/models/rapport.model.ts`) et 5 services (`rapport.service.ts`, `convention.service.ts`, `projet-rapport.service.ts`, `propriete-intellectuelle.service.ts`, `soutenance.service.ts`).
    - 5 pages standalone lazy-loaded sous `/admin/rapport/**` (`adminGuard`) : Tableau de bord (`rapport-dashboard`), Saisie F1/F2/F13–F18 (`rapport-saisie`), Contrôles (`rapport-controles`), Aperçu (`rapport-apercu`), Rapports & téléchargements `blob` JWT (`rapport-fichiers`).
    - Entrées dans le menu admin (`navbar.component.html`) et les actions rapides (`admin-dashboard.component.html`).
    - Build vérifié : `npx ng build` ✅ (0 erreur).

---

## [commit 6] — Import idempotent + smoke-report.sh (22/22)

### Corrections ImportService
- `importConventions` : vérification par `partenaire` avant insertion → plus de doublons si re-import
- `importProjets` : vérification par `intitule` avant insertion → idem
- DB nettoyée (doublons supprimés manuellement après le premier double import)

### smoke-report.sh
- Script exécutable `smoke-report.sh` : connexion admin, import CSV 2025, `GET /summary` comparé aux valeurs de recette, génération DOCX provisoire + PDF, vérification codes HTTP et SHA-256, test 403 non-admin, test absence CIN avec `withCin=false`
- **Résultat final : 22/22 tests passés**

---

## [commit 7] — Recette + Guide d'utilisation + CHANGES finalisé

### Nouveaux fichiers
- `docs/B_recette.md` : tableau complet de vérification (données importées, récapitulatif, structure DOCX, contrôles, sécurité, écarts connus)
- `docs/B_guide_utilisation.md` : guide opérateur (ouvrir une campagne, saisir F1–F18, contrôler, générer, clôturer, télécharger, les 4 règles paramétrables, checklist)

---

## Référentiel complet des endpoints (binôme B)

| Méthode | Endpoint | Description |
|---------|----------|-------------|
| POST | `/api/admin/report/campagnes` | Créer une campagne |
| GET | `/api/admin/report/campagnes` | Lister les campagnes |
| GET | `/api/admin/report/campagnes/{year}` | Détail d'une campagne |
| PATCH | `/api/admin/report/campagnes/{year}/status` | Clôturer / rouvrir |
| GET | `/api/admin/report/identite` | Lire l'identité F1 |
| PUT | `/api/admin/report/identite` | Mettre à jour F1 |
| GET | `/api/admin/report/resume` | Lire le résumé F2 |
| PUT | `/api/admin/report/resume` | Mettre à jour F2 |
| GET | `/api/admin/report/{year}/bilan-proposition` | Proposer le bilan automatiquement |
| GET | `/api/admin/report/theses` | Lister les thèses soutenues |
| POST | `/api/admin/report/theses` | Créer une thèse soutenue (F13) |
| PUT | `/api/admin/report/theses/{id}` | Modifier une thèse soutenue |
| DELETE | `/api/admin/report/theses/{id}` | Supprimer une thèse |
| GET | `/api/admin/report/masters-soutenus` | Lister les mastères soutenus |
| POST | `/api/admin/report/masters-soutenus` | Créer un mastère soutenu (F14) |
| PUT | `/api/admin/report/masters-soutenus/{id}` | Modifier un mastère soutenu |
| DELETE | `/api/admin/report/masters-soutenus/{id}` | Supprimer un mastère soutenu |
| GET | `/api/admin/report/conventions` | Lister les conventions |
| POST | `/api/admin/report/conventions` | Créer une convention (F15) |
| PUT | `/api/admin/report/conventions/{id}` | Modifier une convention |
| DELETE | `/api/admin/report/conventions/{id}` | Supprimer une convention |
| GET | `/api/admin/report/projets` | Lister les projets |
| POST | `/api/admin/report/projets` | Créer un projet (F16) |
| PUT | `/api/admin/report/projets/{id}` | Modifier un projet |
| DELETE | `/api/admin/report/projets/{id}` | Supprimer un projet |
| GET | `/api/admin/report/brevets` | Lister les brevets |
| POST | `/api/admin/report/brevets` | Créer un brevet (F17) |
| PUT | `/api/admin/report/brevets/{id}` | Modifier un brevet |
| DELETE | `/api/admin/report/brevets/{id}` | Supprimer un brevet |
| GET | `/api/admin/report/obtentions` | Lister les obtentions végétales |
| POST | `/api/admin/report/obtentions` | Créer une obtention |
| PUT | `/api/admin/report/obtentions/{id}` | Modifier une obtention |
| GET | `/api/admin/report/habilitations` | Lister les habilitations |
| POST | `/api/admin/report/habilitations` | Créer une habilitation |
| PUT | `/api/admin/report/habilitations/{id}` | Modifier une habilitation |
| GET | `/api/admin/report/budget` | Lire le budget F18 |
| POST | `/api/admin/report/budget` | Sauvegarder le budget F18 |
| GET | `/api/admin/report/regles` | Lister les 4 règles paramétrables |
| PUT | `/api/admin/report/regles/{cle}` | Modifier une règle |
| GET | `/api/admin/report/{year}/summary` | Récapitulatif calculé (18 métriques) |
| GET | `/api/admin/report/{year}/checks` | Contrôles bloquants + avertissements |
| GET | `/api/admin/report/{year}/preview` | Aperçu JSON complet |
| POST | `/api/admin/report/{year}/generate` | Générer DOCX / PDF / XLSX |
| GET | `/api/admin/report/{year}/versions` | Versions générées |
| GET | `/api/admin/report/files/{versionId}/download` | Télécharger (JWT journalisé) |
| GET | `/api/admin/report/{year}/tables/{code}.csv` | Export CSV d'un tableau |
| POST | `/api/admin/import/membres` | Import CSV membres |
| POST | `/api/admin/import/publications` | Import CSV publications |
| POST | `/api/admin/import/theses` | Import CSV thèses |
| POST | `/api/admin/import/masters` | Import CSV mastères |
| POST | `/api/admin/import/evenements` | Import CSV événements |
| POST | `/api/admin/import/conventions` | Import CSV conventions (idempotent) |
| POST | `/api/admin/import/projets` | Import CSV projets (idempotent) |

---

## Référentiel des entités (binôme B)

| Entité | Table | Description |
|--------|-------|-------------|
| `Campagne` | `campagnes` | Campagne annuelle (statut EN_COURS / CLOTUREE / ANNULEE) |
| `StructureIdentite` | `structure_identite` | Identité F1 (singleton par structure) |
| `ResumeRapport` | `resume_rapport` | Textes F2 (historique, thématiques, bilan) |
| `TheseSoutenue` | `theses_soutenues` | Thèses soutenues F13 |
| `MasterSoutenu` | `masters_soutenus` | Mastères soutenus F14 |
| `Convention` | `conventions` | Conventions socio-économiques F15 |
| `Projet` | `projets` | Projets de coopération F16 |
| `Brevet` | `brevets` | Brevets F17 |
| `ObtentionVegetale` | `obtentions_vegetales` | Obtentions végétales F17 |
| `Habilitation` | `habilitations` | Habilitations/agrégations HU F17 |
| `BudgetLigne` | `budget_lignes` | Lignes du budget F18 (rubrique, disponible, engagé) |
| `ReglesRapport` | `regles_rapport` | 4 règles paramétrables (clé → valeur) |
| `GabaritRapport` | `gabarits_rapport` | Gabarit JSON "Modèle 2025" (sections ordonnées) |
| `RapportGenere` | `rapports_generes` | Versions générées (chemin, SHA-256, nature, format, auteur) |
| `TelechargementRapport` | `telechargements_rapport` | Journal des téléchargements (qui, quand, format, version) |

---

## Décisions sur les 4 règles paramétrables

| Règle | Défaut retenu | Justification | DGRS recommande |
|-------|--------------|---------------|-----------------|
| `publi_impactee_indexations` | `WOS` | Norme la plus restrictive pour le jeu de test initial | `WOS,SCOPUS,AUTRES` pour 47 publications |
| `publi_articles_chapitres_inclut` | `CONFERENCE_NATIONALE,CHAPITRE,OUVRAGE` | Suit la définition de la spec B_spec.md | — |
| `doctorants_soutenus_comptabilises` | `false` | Les doctorants ayant soutenu ne sont plus "en cours" | Selon interprétation laboratoire |
| `projets_cooperation_internationale` | `false` | Distincts des conventions socio-éco par défaut | Selon interprétation laboratoire |

> Pour obtenir 47 publications impactées (valeur DGRS), modifier la règle :
> `PUT /api/admin/report/regles/publi_impactee_indexations` → `{"valeur":"WOS,SCOPUS,AUTRES"}`

---

## Limites connues

| Limite | Impact | Contournement |
|--------|--------|---------------|
| Budget non renseigné → reliquat = 0 | Rubrique budget vide dans le récapitulatif | Saisir le budget via F18 |
| Version finale bloquée si campagne non `CLOTUREE` | 409 retourné par `/generate?final=true` | Clôturer d'abord avec `PATCH /campagnes/{year}/status` |
| `publi_impactee_indexations=WOS` par défaut → 35 impactées | Valeur inférieure à la norme DGRS | Mettre `WOS,SCOPUS,AUTRES` pour 47 |
| Pas de prévisualisation HTML du rapport | — | Utiliser l'aperçu JSON `/preview` ou télécharger le DOCX |
| Membres et publications gérés par binôme A | Pas de CRUD rapport pour ces entités | Liens vers les écrans du binôme A depuis la page Saisie |
| Numérotation dynamique non exportée en tant que champ JSON | — | Calculée à l'affichage/export ; jamais stockée en dur |
| SHA-256 vérifié uniquement au téléchargement | Pas de vérification continue du fichier sur disque | Snapshot immuable pour la version finale |
