# Rapport de conception — plateforme LIMTIC

## 1. Architecture

```mermaid
flowchart LR
  V[Visiteur / Administrateur] --> A[Angular 17 :4200]
  A -->|REST + JWT| C[core-service Spring Boot :8082]
  A -->|REST| S[search-service FastAPI :8086]
  A -->|REST| I[ai-service FastAPI :8085]
  C --> P[(PostgreSQL)]
  C --> F[(storage/reports)]
  S -->|identité et fiches| C
  S --> D[(SQLite FTS5 + PDF hors racine web)]
```

Le moteur de recherche a sa propre base : il peut être arrêté ou réindexé sans toucher aux données du laboratoire.

## 2. Cas d'utilisation

```mermaid
flowchart LR
  Visiteur((Visiteur)) --> U1([Consulter chercheurs, publications, axes, événements])
  Visiteur --> U2([Rechercher dans les documents publics])
  Visiteur --> U3([Contacter le laboratoire])
  Moderateur((Modérateur)) --> U4([Gérer actualités et projets mis en avant])
  Moderateur --> U5([Consulter les documents internes])
  Admin((Administrateur)) --> U6([Gérer membres, publications, événements, axes])
  Admin --> U7([Déposer, vérifier et publier des documents])
  Admin --> U8([Saisir, contrôler et générer le rapport d'activité])
```

## 3. Séquences

### Dépôt d'un document
```mermaid
sequenceDiagram
  Administrateur->>Moteur: dépôt PDF ou DOCX
  Moteur->>Moteur: type, taille, antivirus, doublon (DOCX converti en PDF)
  Moteur->>Moteur: extraction et enrichissement (asynchrone)
  Moteur-->>Administrateur: à vérifier (e-mail si SMTP configuré)
  Administrateur->>Moteur: corrections, visibilité, attestation, publication
  Moteur->>Moteur: indexation FTS5
```

### Téléchargement du rapport (RA-24)
```mermaid
sequenceDiagram
  Administrateur->>core-service: POST /api/admin/report/files/{id}/link (JWT)
  core-service-->>Administrateur: lien signé, valable 2 minutes
  Administrateur->>core-service: GET /api/signed/report/{jeton}
  core-service->>core-service: signature, expiration, rôle, journal
  core-service-->>Administrateur: fichier
```

## 4. Diagramme de classes (core-service)

```mermaid
classDiagram
  class Actualite
  class AuditLog
  class Brevet
  class Campagne
  class Chercheur
  class Convention
  class Doctorant
  class Domaine
  class Etablissement
  class Etudiant
  class Evenement
  class GabaritRapport
  class Habilitation
  class LigneBudget
  class MasterSoutenu
  class Masterien
  class ObtentionVegetale
  class Parametres
  class PhotoEvenement
  class Projet
  class ProjetMisEnAvant
  class Publication
  class RapportGenere
  class ReglesRapport
  class StructureIdentite
  class TelechargementRapport
  class TexteRapport
  class These
  class User
  Chercheur "*" --> "1" Etablissement : etablissement
  Chercheur "*" -- "*" Domaine : domaines
  Etudiant <|-- Doctorant
  Doctorant "*" -- "*" Chercheur : directeurs
  Domaine "*" -- "*" Chercheur : responsables
  Etudiant "*" --> "1" Etablissement : etablissement
  Etudiant "*" --> "1" Domaine : axe
  Habilitation "*" --> "1" Chercheur : titulaire
  Habilitation "*" --> "1" Chercheur : encadreur
  LigneBudget "*" --> "1" Campagne : campagne
  MasterSoutenu "*" -- "*" Chercheur : encadrants
  MasterSoutenu "*" --> "1" Masterien : etudiant
  Etudiant <|-- Masterien
  Masterien "*" -- "*" Chercheur : encadrants
  PhotoEvenement "*" --> "1" Evenement : evenement
  Publication "*" --> "1" Domaine : domaine
  Publication "*" -- "*" Chercheur : chercheurs
  RapportGenere "*" --> "1" Campagne : campagne
  StructureIdentite "*" --> "1" Chercheur : chef
  TelechargementRapport "*" --> "1" RapportGenere : rapportGenere
  TexteRapport "1" --> "1" Campagne : campagne
  These "*" -- "*" Chercheur : encadrants
  These "*" --> "1" Doctorant : doctorant
```

## 5. Dictionnaire de données — core-service (PostgreSQL)

Généré à partir des entités JPA.

### Actualite (`actualites`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| titre | String | obligatoire, 200 car. max |
| contenu | String | texte long |
| datePublication | LocalDateTime |  |
| dateModification | LocalDateTime |  |
| auteur | String | 150 car. max |
| imageUrl | String | 500 car. max |
| estEpingle | Boolean |  |
| categorie | CategorieActualite | 50 car. max |
| visible | Boolean | obligatoire |

### AuditLog (`audit_logs`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| action | String | obligatoire |
| entityName | String | obligatoire |
| username | String | obligatoire |
| timestamp | LocalDateTime | obligatoire |
| details | String | 500 car. max |

### Brevet (`brevets`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| type | String | 100 car. max |
| annee | Integer |  |
| reference | String | 200 car. max |
| description | String | texte long |

### Campagne (`campagnes_rapport`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| annee | Integer | obligatoire |
| statut | StatutCampagne | obligatoire, 20 car. max |
| dateDebut | LocalDate |  |
| dateEcheance | LocalDate |  |
| dateArreteBudget | LocalDate |  |
| creePar | String | 120 car. max |
| creeLe | LocalDateTime |  |

### Chercheur (`chercheurs`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| nom | String | obligatoire, 80 car. max |
| prenom | String | obligatoire, 80 car. max |
| email | String | unique, 120 car. max |
| telephone | String | 20 car. max |
| specialite | String | 150 car. max |
| photo | String | 500 car. max |
| dateNaissance | LocalDate |  |
| biographie | String | texte long |
| grade | String | 150 car. max |
| categorie | CategorieMembre | obligatoire, 30 car. max |
| statut | StatutMembre | obligatoire, 20 car. max |
| bureau | String | 50 car. max |
| orcid | String | 30 car. max |
| googleScholarUrl | String | 300 car. max |
| researchGateUrl | String | 300 car. max |
| linkedinUrl | String | 300 car. max |
| dateEntree | LocalDate |  |
| dateSortie | LocalDate |  |
| directeur | boolean | obligatoire |
| motDirecteur | String | texte long |
| etablissement | Etablissement | ManyToOne |
| cin | String | 200 car. max, chiffré |
| cinHash | String | unique, 64 car. max |
| domaines | Set<Domaine> | ManyToMany |
| publications | Set<Publication> | ManyToMany |

### Convention (`conventions`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| annee | Integer |  |
| reference | String | 150 car. max |
| type | TypeConvention | obligatoire, 30 car. max |
| partenaire | String | obligatoire, 300 car. max |
| objet | String | texte long |

### Doctorant (`doctorants`) — hérite de Etudiant

| Attribut | Type | Contraintes |
|---|---|---|
| sujetThese | String | texte long |
| directeurs | Set<Chercheur> | ManyToMany |

### Domaine (`domaines`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| nom | String | obligatoire, unique, 150 car. max |
| description | String | texte long |
| dateCreation | LocalDate |  |
| chercheurs | Set<Chercheur> | ManyToMany |
| responsables | Set<Chercheur> | ManyToMany |
| publications | Set<Publication> | OneToMany |

### Etablissement (`etablissements`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| nom | String | obligatoire, unique, 250 car. max |
| universite | String | 250 car. max |
| ville | String | 100 car. max |

### Etudiant (`colonnes héritées`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| nom | String | obligatoire, 80 car. max |
| prenom | String | obligatoire, 80 car. max |
| email | String | 120 car. max |
| photo | String | 500 car. max |
| cin | String | 200 car. max, chiffré |
| cinHash | String | unique, 64 car. max |
| etablissement | Etablissement | ManyToOne |
| anneePremiereInscription | Integer |  |
| dateSoutenance | LocalDate |  |
| mention | String | 40 car. max |
| statut | StatutEtudiant | obligatoire, 20 car. max |
| axe | Domaine | ManyToOne |

### Evenement (`evenements`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| titre | String | obligatoire, 300 car. max |
| type | TypeEvenement | obligatoire, 30 car. max |
| dateDebut | LocalDate |  |
| dateFin | LocalDate |  |
| annee | Integer |  |
| lieu | String | 200 car. max |
| description | String | texte long |
| programme | String | texte long |
| programmeUrl | String | 500 car. max |
| intervenants | String | texte long |
| organiseParLabo | boolean | obligatoire |
| organisateurs | String | 300 car. max |
| photos | List<PhotoEvenement> | OneToMany |

### GabaritRapport (`gabarits_rapport`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| code | String | obligatoire, unique, 80 car. max |
| nom | String | obligatoire, 200 car. max |
| description | String | 500 car. max |
| actif | boolean | obligatoire |
| structureJson | String | obligatoire, texte long |
| creeLe | LocalDateTime | obligatoire |
| modifieLe | LocalDateTime |  |

### Habilitation (`habilitations`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| titre | String | obligatoire, 500 car. max |
| titulaire | Chercheur | ManyToOne |
| titulaireNom | String | 200 car. max |
| annee | Integer |  |
| universite | String | 200 car. max |
| encadreur | Chercheur | ManyToOne |
| encadreurNom | String | 200 car. max |

### LigneBudget (`lignes_budget`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| campagne | Campagne | obligatoire, ManyToOne |
| rubrique | RubriqueBudget | obligatoire, 40 car. max |
| creditsDisponibles | BigDecimal |  |
| creditsEngages | BigDecimal |  |

### MasterSoutenu (`masters_soutenus`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| sujet | String | obligatoire, texte long |
| anneeSoutenance | Integer |  |
| anneePremiereInscription | Integer |  |
| mention | String | 40 car. max |
| encadrants | Set<Chercheur> | ManyToMany |
| etudiant | Masterien | ManyToOne |

### Masterien (`masteriens`) — hérite de Etudiant

| Attribut | Type | Contraintes |
|---|---|---|
| sujetMemoire | String | texte long |
| promotion | String | 20 car. max |
| encadrants | Set<Chercheur> | ManyToMany |

### ObtentionVegetale (`obtentions_vegetales`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| titre | String | obligatoire, 500 car. max |
| annee | Integer |  |
| reference | String | 200 car. max |

### Parametres (`parametres_site`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| nomLabo | String | 150 car. max |
| description | String | 500 car. max |
| logoUrl | String | 500 car. max |
| couleurPrincipale | String | 7 car. max |
| seoTitre | String | 150 car. max |
| seoDescription | String | 300 car. max |
| seoMotsCles | String | 300 car. max |
| contactEmail | String | 120 car. max |
| contactTelephone | String | 40 car. max |
| contactAdresse | String | 300 car. max |
| reseaux | String | texte long |
| smtpHost | String | 150 car. max |
| smtpPort | Integer |  |
| smtpUtilisateur | String | 150 car. max |
| smtpMotDePasse | String | 500 car. max, chiffré |
| smtpExpediteur | String | 150 car. max |
| smtpStarttls | Boolean |  |
| iaExterneActive | Boolean |  |

### PhotoEvenement (`photos_evenement`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| evenement | Evenement | obligatoire, ManyToOne |
| url | String | obligatoire, 500 car. max |
| legende | String | 300 car. max |
| ordre | int | obligatoire |

### Projet (`projets`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| intitule | String | obligatoire, texte long |
| coordinateur | String | 200 car. max |
| annee | Integer |  |
| partenaire | String | 300 car. max |

### ProjetMisEnAvant (`projets_mis_en_avant`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| titre | String | obligatoire, 200 car. max |
| description | String | texte long |
| lienPublication | Long |  |
| domaineId | Long |  |
| imageUrl | String | 500 car. max |
| ordre | Integer | obligatoire |
| dateAjout | LocalDateTime |  |
| actif | Boolean | obligatoire |
| ajoutePar | String | 150 car. max |

### Publication (`publications`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| titre | String | obligatoire, 500 car. max |
| resume | String | texte long |
| resumeGenere | Boolean |  |
| datePublication | LocalDate |  |
| type | TypePublication | obligatoire, 30 car. max |
| venue | String | 500 car. max |
| annee | Integer |  |
| indexation | IndexationPublication | 20 car. max |
| estImpactee | boolean | obligatoire |
| classement | String | 30 car. max |
| sourceClassement | String | 50 car. max |
| editeur | String | 200 car. max |
| auteursTexte | String | texte long |
| doi | String | 200 car. max |
| citations | Integer |  |
| fichierUrl | String | 500 car. max |
| motsCles | String | 500 car. max |
| statut | StatutPublication |  |
| recommendedIds | List<String> | non stocké |
| domaine | Domaine | ManyToOne |
| chercheurs | Set<Chercheur> | ManyToMany |

### RapportGenere (`rapports_generes`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| campagne | Campagne | obligatoire, ManyToOne |
| version | Integer | obligatoire |
| nature | NatureRapport | obligatoire, 20 car. max |
| format | FormatRapport | obligatoire, 10 car. max |
| nomFichier | String | obligatoire, 255 car. max |
| cheminFichier | String | obligatoire, 500 car. max |
| taille | Long | obligatoire |
| sha256 | String | obligatoire, 64 car. max |
| avecCin | boolean | obligatoire |
| snapshotJson | String | texte long |
| generePar | String | obligatoire, 120 car. max |
| genereLe | LocalDateTime | obligatoire |

### ReglesRapport (`regles_rapport`)

| Attribut | Type | Contraintes |
|---|---|---|
| cle | String | clé primaire, 80 car. max |
| valeur | String | obligatoire, 500 car. max |
| valeurDefaut | String | 500 car. max |
| description | String | texte long |

### StructureIdentite (`structure_identite`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| universite | String | 250 car. max |
| etablissement | String | 250 car. max |
| denominationLR | String | 250 car. max |
| codeStructure | String | 50 car. max |
| chef | Chercheur | ManyToOne |
| chefNomManuel | String | 150 car. max |
| grade | String | 100 car. max |
| fonctionAdministrative | String | 150 car. max |
| tel | String | 30 car. max |
| fax | String | 30 car. max |
| email | String | 150 car. max |
| siteWeb | String | 300 car. max |

### TelechargementRapport (`telechargements_rapport`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| rapportGenere | RapportGenere | obligatoire, ManyToOne |
| utilisateur | String | obligatoire, 120 car. max |
| format | String | obligatoire, 16 car. max |
| telechargeLe | LocalDateTime | obligatoire |
| ip | String | 64 car. max |

### TexteRapport (`textes_rapport`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| campagne | Campagne | obligatoire, OneToOne |
| historique | String | texte long |
| thematiques | String | texte long |
| bilanGlobal | String | texte long |

### These (`theses`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| titre | String | obligatoire, 500 car. max |
| anneeSoutenance | Integer |  |
| anneePremiereInscription | Integer |  |
| sujet | String | texte long |
| mention | String | 40 car. max |
| dateSoutenance | LocalDate |  |
| encadrants | Set<Chercheur> | ManyToMany |
| doctorant | Doctorant | ManyToOne |

### User (`users`)

| Attribut | Type | Contraintes |
|---|---|---|
| id | Long | clé primaire |
| username | String | obligatoire, unique |
| email | String | obligatoire, unique |
| password | String | obligatoire |
| nom | String | 80 car. max |
| prenom | String | 80 car. max |
| avatar | String | 500 car. max |
| role | Role | obligatoire |
| actif | Boolean |  |

## 6. Dictionnaire de données — moteur de recherche (SQLite)

### documents

| Colonne | Type | Contraintes |
|---|---|---|
| id | INTEGER | clé primaire |
| type | TEXT | obligatoire, défaut 'ARTICLE' |
| titre | TEXT | obligatoire, défaut '' |
| auteurs | TEXT | obligatoire, défaut '[]' |
| annee | INTEGER |  |
| langue | TEXT |  |
| doi | TEXT |  |
| venue | TEXT |  |
| classement | TEXT |  |
| visibilite | TEXT | obligatoire, défaut 'PRIVE' |
| embargo_fin | TEXT |  |
| visibilite_apres | TEXT |  |
| statut | TEXT | obligatoire, défaut 'TELEVERSE' |
| fiche_type | TEXT |  |
| fiche_id | INTEGER |  |
| resume_fr | TEXT |  |
| resume_en | TEXT |  |
| resume_auto | TEXT |  |
| mots_cles | TEXT | obligatoire, défaut '[]' |
| mots_cles_auto | TEXT | obligatoire, défaut '[]' |
| axes | TEXT | obligatoire, défaut '[]' |
| sommaire | TEXT | obligatoire, défaut '[]' |
| confiance | TEXT | obligatoire, défaut '{}' |
| ecarts | TEXT | obligatoire, défaut '{}' |
| champs_manuels | TEXT | obligatoire, défaut '[]' |
| attestation | INTEGER | obligatoire, défaut 0 |
| attestation_le | TEXT |  |
| nb_pages | INTEGER |  |
| ocr | INTEGER | obligatoire, défaut 0 |
| version_pipeline | TEXT |  |
| tentatives | INTEGER | obligatoire, défaut 0 |
| message | TEXT |  |
| consultations | INTEGER | obligatoire, défaut 0 |
| cree_par | TEXT |  |
| cree_le | TEXT | obligatoire |
| publie_le | TEXT |  |

### fichiers

| Colonne | Type | Contraintes |
|---|---|---|
| id | INTEGER | clé primaire |
| document_id | INTEGER | obligatoire |
| version | INTEGER | obligatoire |
| chemin | TEXT | obligatoire |
| nom_origine | TEXT |  |
| sha256 | TEXT | obligatoire |
| taille | INTEGER | obligatoire |
| courant | INTEGER | obligatoire, défaut 1 |
| antivirus | TEXT | obligatoire |
| televerse_le | TEXT | obligatoire |
| televerse_par | TEXT |  |

### passages

| Colonne | Type | Contraintes |
|---|---|---|
| id | INTEGER | clé primaire |
| document_id | INTEGER | obligatoire |
| ordre | INTEGER | obligatoire |
| section | TEXT |  |
| page_debut | INTEGER | obligatoire |
| page_fin | INTEGER | obligatoire |
| texte | TEXT | obligatoire |
| biblio | INTEGER | obligatoire, défaut 0 |
| vecteur | BLOB |  |

### lexique

| Colonne | Type | Contraintes |
|---|---|---|
| id | INTEGER | clé primaire |
| terme | TEXT | obligatoire |
| variantes | TEXT | obligatoire, défaut '[]' |
| axe | TEXT |  |

### journal

| Colonne | Type | Contraintes |
|---|---|---|
| id | INTEGER | clé primaire |
| date | TEXT | obligatoire |
| document_id | INTEGER |  |
| action | TEXT | obligatoire |
| statut | TEXT |  |
| duree_ms | INTEGER |  |
| utilisateur | TEXT |  |
| message | TEXT |  |

### requetes

| Colonne | Type | Contraintes |
|---|---|---|
| id | INTEGER | clé primaire |
| date | TEXT | obligatoire |
| texte | TEXT | obligatoire |
| mode | TEXT | obligatoire |
| nb_resultats | INTEGER | obligatoire |
| duree_ms | INTEGER | obligatoire |
| clic | INTEGER |  |

`doc_fts` : index plein texte FTS5 (titre, mots-clés, résumé, auteurs, texte, bibliographie).
