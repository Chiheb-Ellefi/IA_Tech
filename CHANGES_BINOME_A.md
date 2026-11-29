# Binôme A : socle et données — ce qui a changé

Périmètre : modèle de données, administration, import du rapport 2025, contenu
(cahier des charges Partie 1 + §20 + F3, F4, F5, F6, F7, §17.8).

> **Statut de vérification.** Le frontend compile (`ng build`). L'extracteur a été exécuté sur le vrai
> rapport 2025 et ses totaux concordent. Les utilitaires Java purs (chiffrement du CIN, lecture CSV, calcul du
> corps) ont été compilés **et testés** (30 contrôles). En revanche **le code Spring n'a pas pu être compilé**
> (Maven Central bloqué dans l'environnement de rédaction) : il a été vérifié par analyse syntaxique et recoupement
> des références, pas par un `mvn compile`. Premier réflexe : `./reset-db.sh` puis `./start.sh`, et remonter toute
> erreur de compilation.

## À faire en premier : réinitialiser la base (une fois)

Le schéma a changé d'une façon que `ddl-auto: update` ne sait pas appliquer à des tables existantes
(colonnes NOT NULL ajoutées, e-mail devenu facultatif, nouvelles valeurs d'énumération, colonnes allongées).
```bash
./reset-db.sh      # supprime TOUTES les données de la base
./start.sh
```
Puis **Admin → Importer** (voir plus bas). Les comptes admin / modérateur sont recréés au démarrage.

## 1. Modèle de données

| Entité | Nouveau / modifié | Détail |
|---|---|---|
| `Chercheur` | modifié | grade, **corps A/B calculé**, catégorie (enseignant-chercheur / cadre équiv. assistant), statut (actif/retraité), établissement, **CIN chiffré**, bureau, ORCID / Scholar / ResearchGate / LinkedIn, dates d'entrée/sortie, **directeur** + mot du directeur. E-mail devenu facultatif. |
| `Etablissement` | nouveau | établissement + université (référentiel, créé automatiquement à l'import). |
| `Doctorant`, `Masterien` | nouveaux | identité, CIN chiffré, établissement, année de 1re inscription, statut, soutenance + mention, axe, sujet, directeurs / encadrants. |
| `Evenement`, `PhotoEvenement` | nouveaux | type, dates, lieu, programme (texte + PDF), intervenants, galerie ordonnée avec légendes. Statut **calculé** (à venir / en cours / terminé = archivage automatique). |
| `Publication` | modifié | venue, année, indexation (WOS/Scopus/Autres), « impactée », classement, éditeur, auteurs tels que saisis. Nouveaux types : conférence nationale, chapitre, ouvrage. |
| `These`, `MasterSoutenu` | nouveaux | thèses / mastères soutenus (importés ; lien vers le doctorant facultatif). |
| `Domaine` | inchangé | joue le rôle des « axes de recherche ». Les 4 axes officiels du rapport sont créés au premier démarrage. |

**Protection du CIN** (cahier §18) : chiffré en base (AES-256-GCM), empreinte HMAC pour l'unicité, **jamais
sérialisé** par l'API publique (ni l'e-mail des étudiants, ni la date de naissance des chercheurs, auparavant exposée).
Seul `/api/admin/**` le renvoie. Clé : `CRYPTO_KEY` (voir `application.yml`) ; la changer rend les CIN existants illisibles.

## 2. API ajoutée (voir aussi Swagger : /swagger-ui.html)

| Public | Admin (ADMIN) |
|---|---|
| `GET /api/public/directeur` (204 si aucun) | `GET/POST/PUT/DELETE /api/admin/doctorants`, `/masteriens` |
| `GET /api/public/doctorants`, `/masteriens` | `GET /api/admin/chercheurs/{id}` (avec CIN) |
| `GET /api/public/evenements`, `/a-venir`, `/{id}` | `POST/PUT/DELETE /api/admin/evenements` (aussi MODERATEUR) |
| `GET /api/public/etablissements` | `POST/PUT/DELETE /api/admin/etablissements` |
| `GET /api/public/theses`, `/masters-soutenus` | `GET /api/admin/membres`, `/membres/export` (CSV) |
| `GET /api/public/stats` (compteurs d'accueil) | `POST /api/admin/import/{membres\|publications\|theses\|masters\|evenements}` |

Erreurs : 404 pour une ressource absente, 409 pour un doublon (CIN, établissement, e-mail), 400 pour une valeur invalide.
Règles de validation du cahier appliquées : date de soutenance obligatoire si soutenu/diplômé, année d'inscription
non future, date de fin ≥ date de début. Les actions create/update/delete alimentent le journal d'audit existant ; l'import aussi.

## 3. Import du rapport 2025

`tools/import_rapport/extract_rapport_2025.py` lit le `.docx` et produit les CSV ; **Admin → Importer** les charge
(idempotent). Détails, limites et résultats du contrôle : `tools/import_rapport/README.md`.
Le rapport est mal structuré (chaque saut de page coupe une fiche en plusieurs tableaux, cellules fusionnées
verticalement) : l'extracteur recolle les fragments et se **vérifie** contre les totaux du rapport.
Comptes obtenus : 12 + 30 enseignants-chercheurs, 15 cadres, 27 doctorants, 15 mastériens, 47 publications,
3 chapitres, 7 thèses, 14 mastères, 1 événement. Les 78 références d'auteurs et les 21 encadrants se rattachent tous à une fiche.
`tools/import_rapport/sample/` contient des données **fictives** (aucune donnée personnelle) pour tester.

## 4. Frontend

Nouveaux écrans : **Admin → Membres** (liste unifiée, onglets, recherche, CIN masqué par défaut, export CSV),
formulaires doctorant / mastérien, **Établissements**, **Importer**, **Événements** (liste avec archives, détail
avec galerie, formulaire avec envoi multiple de photos, légendes et ordre), **page du directeur**,
listes publiques Doctorants / Mastères avec filtres (encadrant, statut, année).
Modifiés : formulaire chercheur (tous les nouveaux champs, corps A/B en direct), fiche et carte chercheur,
formulaire et fiche publication (venue, indexation, classement ; résumé et axe désormais facultatifs, sinon une
publication importée ne pouvait pas être modifiée), barre de navigation, actions rapides du tableau de bord.

## 5. Contrat avec les autres binômes

- **B (rapport)** : peut s'appuyer sur `Chercheur.getCorps()` / `GradeCorps` (règle A/B), `Publication.estImpactee`
  + `indexation` + `annee`, `Evenement.organiseParLabo`, `Doctorant`/`Masterien`/`These`/`MasterSoutenu`.
  Les conventions et projets ne sont **pas** modélisés ici (ils sont exportés en CSV par l'extracteur).
- **C (recherche)** : l'ancien service IA continue de fonctionner ; il se synchronise depuis `/api/public/publications`.
- **D (interface)** : `admin-ui.scss` (styles partagés) et `GET /api/public/stats` sont disponibles ; la charte
  graphique n'est pas appliquée.

## 6. Pas fait / à décider

- **Rôle « chercheur »** (modifier sa propre fiche) : non implémenté, seuls ADMIN et MODERATEUR existent.
- Pages publiques de **détail** doctorant / mastérien, liste publique des thèses et mastères soutenus (l'API existe).
- Formulaires de saisie / modification des thèses et mastères soutenus (F13/F14) : relèvent du binôme B.
- Responsable d'axe, brevets, habilitations, historique des grades.
- Suppression d'un chercheur encore directeur de thèse ou auteur : refusée par la base (409).
- Anomalies de l'annexe D à trancher avec l'encadrant : 46 vs 47 publications (le tableau en contient 47),
  étudiants étrangers sans CIN (importés sans), « ISI à l'Ariana » vs « El Manar », noms composés à séparer à la main.
- Test d'intégration Spring : aucun (voir statut de vérification).
