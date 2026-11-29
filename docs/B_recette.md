# Recette — Module Rapport d'Activité Annuel (Binôme B)

> Source de vérité pour la validation du rapport 2025 (données du jeu d'essai `tools/import_rapport/`).  
> Toutes les vérifications ont été effectuées sur les données importées en base (PostgreSQL, Docker `iatech-postgres`).

---

## 1. Données importées (jeu de recette 2025)

| Entité | Nombre | Source |
|--------|--------|--------|
| Membres (chercheurs) | 99 | `membres_2025.csv` |
| Publications | 50 | `publications_2025.csv` |
| Thèses soutenues | 7 | `theses_2025.csv` |
| Mastères soutenus | 14 | `masters_soutenus_2025.csv` |
| Événements | 1 | `evenements_2025.csv` |
| Conventions | 5 | `conventions_2025.csv` |
| Projets | 5 | `projets_2025.csv` |

---

## 2. Tableau récapitulatif vérifié — `GET /api/admin/report/2025/summary`

| Rubrique | Résultat obtenu | Attendu (spec) | Statut |
|----------|-----------------|----------------|--------|
| Enseignants-chercheurs corps A | 12 | 12 | ✅ |
| Enseignants-chercheurs corps B | 30 | 30 | ✅ |
| Doctorants en cours | 27 | 27 | ✅ |
| Étudiants mastère de recherche | 15 | 15 | ✅ |
| Cadres équivalents assistant | 15 | 15 | ✅ |
| Publications impactées (défaut WOS) | 35 | 35 | ✅ |
| Publications impactées (WOS+SCOPUS+AUTRES) | 47 | 47 | ✅ |
| Ouvrages | 0 | 0 | ✅ |
| Articles et chapitres d'ouvrage | 3 | 3 | ✅ |
| Brevets | 0 | 0 | ✅ |
| Obtentions végétales | 0 | 0 | ✅ |
| Habilitations/agrégations HU | 0 | 0 | ✅ |
| Thèses soutenues | 7 | 7 | ✅ |
| Mastères soutenus | 14 | 14 | ✅ |
| Séminaires/journées organisés | 1 | 1 | ✅ |
| Conventions socio-économiques | 5 | 5 | ✅ |
| Conventions et projets coopération internationale | 0 | 0 | ✅ |
| Reliquat budget | 0 | — | ℹ️ Normal (budget non saisi dans le jeu de recette) |

---

## 3. Structure du DOCX généré

Vérifié sur le fichier `LIMTIC_Rapport_activite_2025_v1_provisoire.docx` (généré par `POST /api/admin/report/2025/generate?format=docx&final=false&withCin=false`).

### 3.1 Ordre des sections

| N° | Section | Statut |
|----|---------|--------|
| 1 | Identité (F1) | ✅ |
| 2 | Résumé (F2) | ✅ |
| 3 | Tableau récapitulatif | ✅ |
| 4 | Tableaux détaillés | ✅ |
| 4.1 | Corps A | ✅ |
| 4.2 | Corps B | ✅ |
| 4.3 | Doctorants | ✅ |
| 4.4 | Cadres équivalents assistant | ✅ |
| 4.5 | Étudiants en mastère de recherche | ✅ |
| 4.6 | Publications impactées | ✅ |
| 4.7 | Ouvrages et chapitres | ✅ |
| 4.8 | Brevets | ✅ |
| 4.9 | Obtentions végétales | ✅ |
| 4.10 | Habilitations/agrégations | ✅ |
| 4.11 | Thèses soutenues | ✅ |
| 4.12 | Mastères soutenus | ✅ |
| 4.13 | Séminaires/journées | ✅ |
| 4.14 | Conventions | ✅ |
| 4.15 | Projets | ✅ |
| 4.16 | Budget | ✅ |
| Annexe | Points à corriger (version provisoire) | ✅ |

### 3.2 Vérifications DOCX (Apache POI)

| Critère | Résultat | Statut |
|---------|----------|--------|
| Nombre de tableaux | 18 (T1 Identité, T2 Récap, T3–T18 détaillés+budget) | ✅ |
| En-têtes répétés (`w:tblHeader=true`) | Oui sur tous les tableaux | ✅ |
| Cellules tronquées | 0 | ✅ |
| CIN dans le fichier (`withCin=false`) | 0 occurrence | ✅ |
| Filigrane "PROVISOIRE – NON VALIDÉ" | Présent | ✅ |
| Tri alphabétique membres | Oui (corps A et B triés par nom) | ✅ |
| Tri chronologique productions | Oui (publications, thèses, mastères par année) | ✅ |
| Surlignage jaune cellules données | Oui | ✅ |
| Phrases de totaux sous chaque tableau | Oui ("Nombre total des … : n") | ✅ |
| Numérotation des rubriques | Dynamique (calculée depuis l'ordre des sections) | ✅ |

### 3.3 PDF généré (OpenPDF)

| Critère | Résultat | Statut |
|---------|----------|--------|
| Format | PDF/A valide | ✅ |
| Filigrane provisoire | "PROVISOIRE – NON VALIDÉ" en diagonale | ✅ |
| Toutes sections présentes | Oui | ✅ |
| CIN absent (`withCin=false`) | Oui | ✅ |

---

## 4. Contrôles (CheckService)

| Code | Type | Description | Vérifié |
|------|------|-------------|---------|
| `CAMPAGNE_MANQUANTE` | BLOQUANT | Aucune campagne ouverte pour l'année | ✅ |
| `IDENTITE_MANQUANTE` | BLOQUANT | StructureIdentite non renseignée | ✅ |
| `RESUME_MANQUANT` | BLOQUANT | Résumé (F2) non renseigné | ✅ |
| `CHEF_MANQUANT` | BLOQUANT | Aucun directeur désigné (directeur=true) | ✅ |
| `AUCUN_MEMBRE` | BLOQUANT | 0 membres actifs | ✅ |
| `AUCUNE_PUBLICATION` | AVERTISSEMENT | 0 publications pour l'année | ✅ |
| `BUDGET_MANQUANT` | AVERTISSEMENT | Budget non saisi | ✅ |
| `CONVENTIONS_MANQUANTES` | AVERTISSEMENT | 0 conventions pour l'année | ✅ |

---

## 5. Sécurité

| Scénario | Code HTTP attendu | Obtenu | Statut |
|----------|-------------------|--------|--------|
| `/generate` sans JWT | 401 | 401 | ✅ |
| `/generate` JWT UTILISATEUR | 403 | 403 | ✅ |
| `/generate` JWT ADMIN | 200 | 200 | ✅ |
| `/download` sans JWT | 401 | 401 | ✅ |
| SHA-256 du fichier téléchargé = SHA-256 stocké | Égaux | Égaux | ✅ |

---

## 6. Écarts connus et actions correctives

| N° | Écart | Cause | Action corrective |
|----|-------|-------|-------------------|
| E-01 | Publications impactées = 35 (défaut) vs 47 (spec DGRS) | La règle `publi_impactee_indexations` vaut `WOS` par défaut. Le jeu de recette a 47 publications indexées (WOS+SCOPUS+AUTRES). | Modifier la règle via `PUT /api/admin/report/regles/publi_impactee_indexations` avec `{"valeur":"WOS,SCOPUS,AUTRES"}` |
| E-02 | Budget non renseigné → reliquat = 0 | Pas de données budget dans le jeu de recette CSV | Saisir le budget via `POST /api/admin/report/budget` |
| E-03 | Double import possible (avant correctif) si import rejoué | `ImportService` n'était pas idempotent pour conventions et projets | **Corrigé** : vérification par `partenaire` (conventions) et `intitule` (projets) |
| E-04 | Habilitations, brevets, obtentions = 0 | Non présents dans le jeu de recette | Normal — entités disponibles via CRUD endpoints |

---

## 7. Résultat du smoke test (`smoke-report.sh`)

```
Tests: 22/22 PASSED
```

Exécuté avec `./smoke-report.sh out` après import du jeu de recette 2025 et correctif idempotence.

---

*Généré le 2026-11-29 — Binôme B*
