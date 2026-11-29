# Guide d'utilisation — Module Rapport d'Activité Annuel (Binôme B)

> Ce guide décrit le workflow complet pour produire le rapport annuel du laboratoire via l'interface d'administration LIMTIC.

---

## Prérequis

| Prérequis | Détail |
|-----------|--------|
| Compte ADMIN | Seul le rôle `ADMIN` (directeur ou super-admin) a accès au module rapport |
| Campagne ouverte | Une campagne pour l'année cible doit exister avec le statut `EN_COURS` |
| Backend opérationnel | `core-service` démarré sur le port 8082, base PostgreSQL accessible |
| Frontend opérationnel | `ia-technology-frontend` servi sur le port 4200 |

---

## 1. Ouvrir une campagne

### Via l'API
```bash
curl -X POST http://localhost:8082/api/admin/report/campagnes \
  -H "Authorization: Bearer <JWT>" \
  -H "Content-Type: application/json" \
  -d '{"annee": 2025, "statut": "EN_COURS"}'
```

### Via le tableau de bord Angular
1. Naviguer vers **Admin → Rapport d'activité → Tableau de bord**
2. Sélectionner l'année dans le sélecteur « Année »
3. Cliquer sur **Ouvrir la campagne** (si aucune campagne n'existe pour cette année)

La campagne peut avoir trois statuts :
- `EN_COURS` : saisie ouverte, génération provisoire autorisée
- `CLOTUREE` : saisie fermée, génération finale possible (si 0 bloquant)
- `ANNULEE` : campagne annulée

---

## 2. Saisir les données (F1 à F18)

### Via l'interface Angular
Naviguer vers **Admin → Rapport d'activité → Saisie** (ou depuis le tableau de bord → bouton Saisie).

#### F1 — Identité de la structure
- Université, Établissement, Dénomination LR/UR
- Code structure (ex. : `LR16ES06`), Chef de laboratoire (sélectionné parmi les directeurs), Grade, Fonction administrative
- Coordonnées : Tél, Fax, E-mail, Site Web

> **Note** : Le chef de laboratoire doit avoir `directeur=true` dans la table `chercheurs` (géré par le Binôme A).

#### F2 — Résumé
- **Historique** (≤ 500 caractères) : historique du laboratoire
- **Thématiques essentielles** : pré-rempli depuis les axes de recherche, modifiable
- **Bilan global** (≤ 500 caractères) : cliquer sur **Proposer le bilan** pour obtenir un texte généré automatiquement à partir du récapitulatif, puis modifier à votre convenance

#### F13 — Thèses soutenues
- Titre, Année de soutenance, Année de première inscription, Sujet, Encadrant

#### F14 — Mastères soutenus
- Sujet, Année de soutenance, Année de première inscription, Encadrant

#### F15 — Conventions socio-économiques
- Référence, Partenaire, Type, Année
- Ou importer un CSV : **POST /api/admin/import/conventions** (fichier `conventions.csv`)

#### F16 — Projets de coopération
- Intitulé, Coordinateur, Partenaire, Date début/fin
- Ou importer un CSV : **POST /api/admin/import/projets**

#### F17 — Brevets / Obtentions végétales / Habilitations
- Brevets : Type, Année, Référence
- Obtentions végétales : Titre, Année, Référence
- Habilitations : Titre, Titulaire, Année, Encadreur

#### F18 — Budget
- Renseigner pour chaque rubrique : Équipements, Sous-traitance, Consommables, Missions, Stages, Déplacement, Manifestations, Vacations, Documentation, Maintenance/divers
- Pour chaque rubrique : Crédits disponibles et Crédits engagés
- Le **Reliquat = Disponibles − Engagés** est calculé automatiquement dans l'interface

> **Membres et Publications** sont gérés par le Binôme A — liens directs depuis la page de saisie vers les écrans correspondants.

---

## 3. Importer les données CSV (recette)

Les données peuvent être chargées par import CSV (utile pour les tests ou la migration initiale) :

```bash
# Se connecter et récupérer le JWT
TOKEN=$(curl -s -X POST http://localhost:8082/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Admin1234!"}' | python3 -c 'import sys,json; print(json.load(sys.stdin)["token"])')

# Import membres
curl -X POST http://localhost:8082/api/admin/import/membres \
  -H "Authorization: Bearer $TOKEN" \
  -F "file=@tools/import_rapport/out/membres_2025.csv"

# Import publications, thèses, mastères, événements, conventions, projets…
# (même schéma avec le fichier CSV correspondant)
```

Tous les imports sont **idempotents** : rejouer un import ne crée pas de doublons.

---

## 4. Vérifier les contrôles

Avant de générer, consulter les contrôles :

### Via l'API
```bash
curl http://localhost:8082/api/admin/report/2025/checks \
  -H "Authorization: Bearer $TOKEN"
```

Réponse :
```json
{
  "bloquants": [ /* contrôles bloquants — empêchent la génération finale */ ],
  "avertissements": [ /* contrôles non bloquants */ ],
  "canGenerateFinal": false
}
```

### Via Angular
Naviguer vers **Admin → Rapport d'activité → Contrôles** :
- **Rouge (bloquant)** : doit être corrigé avant la version finale
- **Orange (avertissement)** : signalé mais n'empêche pas la génération provisoire
- Chaque contrôle dispose d'un lien cliquable vers la fiche concernée

---

## 5. Consulter le récapitulatif et l'aperçu

```bash
# Tableau récapitulatif (18 métriques)
curl http://localhost:8082/api/admin/report/2025/summary \
  -H "Authorization: Bearer $TOKEN"

# Aperçu JSON complet (toutes sections, numérotation dynamique)
curl "http://localhost:8082/api/admin/report/2025/preview?withCin=false" \
  -H "Authorization: Bearer $TOKEN"
```

Dans Angular : **Admin → Rapport d'activité → Tableau de bord** (récapitulatif) et **Aperçu** (visualisation JSON structurée).

---

## 6. Générer le rapport

### Version provisoire
```bash
curl -X POST "http://localhost:8082/api/admin/report/2025/generate?format=docx&final=false&withCin=false" \
  -H "Authorization: Bearer $TOKEN" \
  -o rapport_provisoire.docx
```

- Formats disponibles : `docx`, `pdf`, `xlsx`
- Le fichier porte le nom : `LIMTIC_Rapport_activite_2025_v1_provisoire.docx`
- Inclut un **filigrane "PROVISOIRE – NON VALIDÉ"** et une **annexe des points à corriger**

### Version finale
```bash
curl -X POST "http://localhost:8082/api/admin/report/2025/generate?format=docx&final=true&withCin=false" \
  -H "Authorization: Bearer $TOKEN"
```

> **Conditions pour la version finale** :
> 1. La campagne doit être **clôturée** (`CLOTUREE`)
> 2. Il ne doit y avoir **aucun contrôle bloquant** (vérifier `GET /checks`)

Si une condition n'est pas satisfaite, le serveur répond `409 Conflict` avec un message explicatif.

### Via Angular
**Admin → Rapport d'activité → Tableau de bord** → bouton **Générer un rapport** (dialogue avec choix du format, CIN, et provisoire/finale).

---

## 7. Clôturer la campagne

```bash
curl -X PATCH "http://localhost:8082/api/admin/report/campagnes/2025/status" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"statut": "CLOTUREE"}'
```

La clôture est **réversible** (on peut rouvrir avec `EN_COURS`) tant qu'aucune version finale n'est générée. Une fois la version finale créée, le snapshot est **immuable** (le fichier ne peut plus être écrasé).

---

## 8. Télécharger le rapport

### Via l'API
```bash
# Lister les versions générées
curl http://localhost:8082/api/admin/report/2025/versions \
  -H "Authorization: Bearer $TOKEN"

# Télécharger par ID de version
curl "http://localhost:8082/api/admin/report/files/1/download?format=docx" \
  -H "Authorization: Bearer $TOKEN" \
  -o rapport.docx

# Télécharger toutes les versions en ZIP
curl "http://localhost:8082/api/admin/report/files/1/download?format=zip" \
  -H "Authorization: Bearer $TOKEN" \
  -o rapport.zip

# Exporter un tableau détaillé en CSV
curl "http://localhost:8082/api/admin/report/2025/tables/corps_a.csv?withCin=false" \
  -H "Authorization: Bearer $TOKEN" \
  -o corps_a.csv
```

> **Sécurité** : Chaque téléchargement est journalisé (`TelechargementRapport`). Le SHA-256 du fichier est stocké à la génération et vérifié au téléchargement.

### Via Angular
**Admin → Rapport d'activité → Rapports** :
- Tableau des versions (année, N°, nature, date, auteur, formats, taille, SHA-256)
- Boutons **DOCX / PDF / ZIP / CSV** (téléchargement via `HttpClient` en mode `blob`, JWT automatiquement inclus)
- Sélecteurs : année, avec ou sans CIN, provisoire ou finale
- Historique des téléchargements

---

## 9. Les 4 règles paramétrables

Ces règles affectent les calculs du récapitulatif. Elles sont modifiables par un ADMIN :

```bash
curl -X PUT http://localhost:8082/api/admin/report/regles/publi_impactee_indexations \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"valeur": "WOS,SCOPUS,AUTRES"}'
```

| Clé | Valeur par défaut | Description |
|-----|-------------------|-------------|
| `publi_impactee_indexations` | `WOS` | Indexations comptabilisées comme "impactées". Mettre `WOS,SCOPUS,AUTRES` pour 47 publications (norme DGRS) |
| `publi_articles_chapitres_inclut` | `CONFERENCE_NATIONALE,CHAPITRE,OUVRAGE` | Types de publications inclus dans la rubrique "Articles et chapitres d'ouvrage" |
| `doctorants_soutenus_comptabilises` | `false` | Si `true`, les doctorants ayant soutenu sont inclus dans le compte des doctorants |
| `projets_cooperation_internationale` | `false` | Si `true`, les projets de coopération sont comptés dans la rubrique "Conventions et projets de coopération internationale" |

---

## 10. Checklist complète

```
□ 1. Ouvrir la campagne (statut EN_COURS)
□ 2. Renseigner F1 (Identité)
□ 3. Renseigner F2 (Résumé + bilan auto-proposé)
□ 4. Vérifier/ajouter thèses soutenues (F13)
□ 5. Vérifier/ajouter mastères soutenus (F14)
□ 6. Vérifier/ajouter conventions (F15)
□ 7. Vérifier/ajouter projets de coopération (F16)
□ 8. Vérifier/ajouter brevets, obtentions, habilitations (F17)
□ 9. Renseigner le budget (F18)
□ 10. Consulter les contrôles → corriger les bloquants
□ 11. Vérifier le récapitulatif (/summary)
□ 12. Générer la version provisoire (DOCX + PDF)
□ 13. Vérifier le contenu (ordre sections, totaux, CIN)
□ 14. Clôturer la campagne
□ 15. Vérifier qu'il n'y a plus de bloquants
□ 16. Générer la version finale
□ 17. Télécharger et archiver (DOCX + PDF + ZIP)
```

---

*Binôme B — Module Rapport d'Activité Annuel | LIMTIC IA_Tech*
