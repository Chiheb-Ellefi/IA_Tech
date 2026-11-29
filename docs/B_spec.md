# Spécification — Module Rapport d'Activité (Binôme B)

> Source de vérité unique. Ne pas modifier sans accord du binôme B.
> IGNORE docs/cahier.md (reconstitution non fiable).

---

## But

Générer automatiquement le rapport d'activité annuel du laboratoire (modèle DGRS, rapport 2025) à partir de la base ; aucun total n'est saisi à la main ; chaque donnée est saisie une seule fois ; on peut télécharger le rapport en Word modifiable, PDF, Excel/CSV, en version provisoire ou finale.

---

## Rôles et sécurité

- **ADMIN** (= directeur/super-admin) : accès complet au module rapport.
- **MODERATEUR** et **UTILISATEUR** : aucun accès.
- Endpoints sous `/api/admin/report/**` avec `@PreAuthorize("hasRole('ADMIN')")`.
- Le CIN (chiffré) n'apparaît dans une sortie que si `withCin=true`.

---

## Structure du rapport

Dans cet ordre. La numérotation des rubriques est **générée dynamiquement depuis l'ordre, jamais codée en dur**.

### 1. En-tête fixe

République Tunisienne / Ministère de l'Enseignement Supérieur et de la Recherche Scientifique / Direction Générale de la Recherche Scientifique, Direction des Structures de Recherche.

**Identité (F1)** : Université, Établissement, Dénomination LR/UR, Code structure (LR16ES06), Chef LR/UR, Grade, Fonction administrative, Tél, Fax, E-mail, Site Web du laboratoire.

### 2. Résumé (F2)

- Historique (≤ 500 caractères)
- Thématiques essentielles (depuis les axes de recherche, modifiable)
- Bilan global (≤ 500 caractères, proposé automatiquement, modifiable)

### 3. Tableau récapitulatif « Rubrique | Nombre »

Entièrement calculé :

| Rubrique | Nombre |
|----------|--------|
| **I Ressources humaines** | |
| Enseignants-chercheurs corps A | calculé |
| Enseignants-chercheurs corps B | calculé |
| Doctorants | calculé |
| Étudiants (mastère de recherche) | calculé |
| Cadres équivalents assistant | calculé |
| **II Production scientifique** | |
| Publications impactées | calculé |
| Ouvrages | calculé |
| Articles et chapitres d'ouvrage | calculé |
| Brevets | calculé |
| Obtentions végétales | calculé |
| Habilitations/agrégations HU | calculé |
| Thèses soutenues | calculé |
| Mastères soutenus | calculé |
| **III Ouverture** | |
| Séminaires/journées/ateliers organisés | calculé |
| Conventions socio-économiques | calculé |
| Conventions et projets de coopération internationale | calculé |
| **IV Reliquat du budget** | calculé |

### 4. Tableaux détaillés

Sous chaque liste : phrase de total « Nombre total des … : n »

- **Corps A** : Grade | Nom et prénom | N° CIN | Établissement | Université
- **Corps B** : Grade | Nom et prénom | N° CIN | Établissement | Université
- **Doctorants** : Nom | CIN | Établissement | Université
- **Cadres équivalents assistant** : Grade | Nom | CIN | Établissement | Université
- **Étudiants en mastère de recherche** : Nom | CIN | Établissement | Université
- **Publications impactées** : Titre | Titre du journal | Année | Indexation | Auteurs
- **Ouvrages et Chapitres** : Titre | Année | Éditeur | Édition | Auteurs
- **Brevets** : Type | Année | Référence
- **Obtentions végétales** : Titre | Année | Référence
- **Habilitations** : Titre | Titulaire | Année | Encadreur
- **Thèses soutenues** : Titre | Année | Année de première inscription | Sujet | Encadrant
- **Mastères soutenus** : Année | Année de première inscription | Sujet | Encadrant
- **Séminaires/journées** : Titre | Année | Organisateurs | Lieu
- **Conventions** : Année | Référence | Type
- **Projets** : Intitulé | Coordinateur
- **Budget arrêté au 31 octobre** :
  - Rubriques : Équipements, Sous-traitance, Consommables et petits matériels, Missions, Stages, Déplacement et hébergement, Manifestations scientifiques, Vacations, Documentation et réseaux, Maintenance et divers, Total
  - Colonnes : Rubrique | Crédits disponibles | Crédits engagés | Reliquat = disponibles − engagés

---

## Surlignage jaune (Word)

Dans le modèle Word 2025, le surlignage jaune ne couvre que les cellules de **données** des tableaux (et la colonne Nombre du récapitulatif) ; en-têtes, titres, textes fixes, page de garde et tableau de budget ne sont pas jaunes.

Dans le Word généré, surligner en jaune les cellules de données extraites automatiquement.

---

## Règles de calcul (année N, enregistrements validés)

- **Corps A/B** : membres actifs au moins un jour de N, corps via `GradeCorps` (A : Professeur, Maître de Conférences, Maître Technologue ; B : Maître Assistant, Technologue, Assistant Technologue, Assistant).
- **Doctorants** : fiches inscrites en N.
- **Publications impactées** : année N et `estImpactee` (par défaut : indexation WOS = impactée ; SCOPUS/Autres/aucune = non).
- **Thèses/mastères** : année de soutenance N.
- **Séminaires** : événements `organiseParLabo` de N.
- **Conventions socio-éco** : type `SOCIO_ECONOMIQUE` signées en N.
- **Reliquat** : somme des reliquats du budget (disponibles − engagés).

---

## Règles paramétrables (table `ReglesRapport`)

Quatre règles ambiguës sont **paramétrables** (valeur par défaut documentée ci-dessous) :

| Clé | Description | Défaut |
|-----|-------------|--------|
| `publi_impactee_indexations` | Quelles indexations comptent comme « impactées » | `WOS` |
| `publi_articles_chapitres_inclut` | Où compter les articles indexés/nationaux (rubrique articles et chapitres) | `CONFERENCE_NATIONALE,CHAPITRE,OUVRAGE` |
| `doctorants_soutenus_comptabilises` | Doctorants soutenus dans l'année comptés ou non dans les doctorants | `false` |
| `projets_cooperation_internationale` | Projets comptés dans « coopération internationale » | `false` (le rapport 2025 affiche 0 alors que 5 projets sont listés) |

---

## Contrôles avant génération

### Bloquants (empêchent la génération finale)

- Identité F1 incomplète
- F2 > 500 caractères (historique ou bilan global)
- CIN invalide (≠ 8 chiffres) ou en double
- Publication sans auteur interne
- Champ obligatoire manquant

### Avertissements (n'empêchent pas la version provisoire)

- Bilan textuel contredisant le récapitulatif
- Doublon probable de publication (DOI ou titre normalisé)
- Crédits engagés > crédits disponibles
- Thèse sans encadrant membre du labo
- Budget non renseigné

---

## Campagne

Une campagne par année :

| État | Description |
|------|-------------|
| `PREPARATION` | Paramétrage, saisie non ouverte |
| `SAISIE_OUVERTE` | ADMIN peut saisir et corriger |
| `REVUE` | Vérification finale |
| `CLOTUREE` | Rapport final disponible |

Champs : dates début, échéance, arrêté du budget (défaut : 31 octobre).

---

## États d'enregistrement

| État | Description |
|------|-------------|
| `BROUILLON` | Travail en cours |
| `SOUMIS` | En attente de validation |
| `VALIDE` | Approuvé |
| `VERROUILLE` | Snapshot immuable (version finale) |

---

## Versions

- **Version provisoire** : disponible à tout moment, filigrane « PROVISOIRE – NON VALIDÉ » et annexe listant les points à corriger.
- **Version finale** : seulement sans contrôle bloquant **et** campagne clôturée ; snapshot immuable ; réouverture puis nouvelle clôture = version suivante (numéro auto-incrémenté).

---

## Recette (rapport 2025 importé)

| Indicateur | Valeur attendue |
|------------|----------------|
| Corps A | 12 |
| Corps B | 30 |
| Doctorants | 27 |
| Étudiants mastère | 15 |
| Cadres | 15 |
| Publications impactées | 47 |
| Ouvrages | 0 |
| Articles et chapitres | 3 |
| Brevets | 0 |
| Obtentions végétales | 0 |
| Habilitations | 0 |
| Thèses soutenues | 7 |
| Mastères soutenus | 14 |
| Séminaires | 1 |
| Conventions socio-éco | 5 |
| Coopération internationale | À trancher (défaut documenté dans `ReglesRapport`) |
