# Rapport de tests — 4 décembre 2026

## 1. Moteur de recherche (pytest)

Commande : `cd backend/infra/search-service && venv/bin/python -m pytest -v --cov=app`

Résultat : **37 tests réussis**, couverture des lignes **88 %** (`app/search.py` à 97 %, `app/api_public.py` à 92 %, `app/notify.py` à 83 %).

| Cas de test | Fichier | Résultat |
|---|---|---|
| Extraction du texte, résumé, sections | test_engine.py | Réussi |
| Contrôles au dépôt et erreurs | test_engine.py | Réussi |
| Fonctions linguistiques de la recherche | test_engine.py | Réussi |
| Aucune fuite de documents non publics | test_engine.py | Réussi |
| Visibilité « résumé seul » et attestation de droits | test_engine.py | Réussi |
| Embargo, téléchargement, retrait, réindexation | test_engine.py | Réussi |
| Rattachement aux fiches, corrections conservées, versions | test_engine.py | Réussi |
| Auteurs externes conservés | test_engine.py | Réussi |
| Lexique, statistiques, thématiques | test_engine.py | Réussi |
| Fusion sémantique (encodeur simulé) | test_engine.py | Réussi |
| Deux colonnes, césures, OCR | test_engine.py | Réussi |
| Antivirus : accepte, rejette, refuse si indisponible (faux antivirus) | test_antivirus.py | Réussi |
| Filtre auteur sans mot-clé | test_antivirus.py | Réussi |
| DOCX invalide refusé | test_docx_mail.py | Réussi |
| DOCX converti par LibreOffice puis traité | test_docx_mail.py | Réussi |
| E-mail de fin de traitement ; panne SMTP sans effet | test_docx_mail.py | Réussi |
| Super-administrateur = administrateur ; le chercheur voit les documents internes | test_roles.py | Réussi |
| Dépôt, suivi, modification limitée et visibilité des documents privés par le chercheur | test_roles.py | Réussi |
| Paramètres moteur réservés au super-administrateur (403 pour admin/chercheur) | test_roles.py | Réussi |
| Liaison fiche ↔ document (`/by-fiche`) avec filtrage des droits | test_batch_and_resume.py | Réussi |
| Actions en lot (`visibility`, `publish`, `withdraw`) | test_batch_and_resume.py | Réussi |
| Reprise à l'étape en échec (enrichissement sans relancer l'extraction) | test_batch_and_resume.py | Réussi |
| Q&A avec citations, avertissement et refus sur source absente/privée | test_qa_and_alerts.py | Réussi |
| Alertes de recherche enregistrées (CRUD et isolation par utilisateur) | test_qa_and_alerts.py | Réussi |
| Fichiers annexes : dépôt, confidentialité (`PUBLIC_RESUME` bloqué), téléchargement et suppression | test_missing_features.py | Réussi |
| Carte thématique (`/api/themes/carte`) : agrégats, évolution annuelle et absence de fuite privée | test_missing_features.py | Réussi |
| Bonus de récence et reclassement cross-encoder (RS-30, reclassement simulé) | test_missing_features.py | Réussi |
| Exécution des alertes (`/api/admin/alertes/run`) : envoi SMTP ciblé sans doublon ni fuite privée | test_missing_features.py | Réussi |
| Thèses : sommaire, liste des figures et page HAL ignorés ; résumé sans titres ni doublons ; mots génériques exclus | test_long_documents.py | Réussi |
| Texte de figure retiré avant le résumé de l'auteur | test_long_documents.py | Réussi |
| Auteurs lus sous le titre (grands espaces, appels de note, majuscules, sous-titre écarté), DOI arXiv, revue ou conférence | test_long_documents.py | Réussi |
| Page de garde de thèse sans titre lisible : seul l'auteur après « par » ; légendes de figures exclues du résumé | test_long_documents.py | Réussi |
| Page de garde scannée : débris du tampon écartés, vrai titre et auteur « Prénom NOM » retrouvés | test_long_documents.py | Réussi |

Modules les moins couverts : `core_client.py` (24 %, remplacé par un faux service), `semantic.py` (62 %, aucun vrai modèle téléchargé), `extraction.py` (83 %).

## 2. Interface Angular

- Compilation de développement : réussie.
- Parcours dans Chromium avec des services **simulés** : recherche, filtres, clavier, affichage mobile, éditeurs riches,
  neutralisation d'un script dans une description, onglet Documents, téléchargement par lien signé.
- Accessibilité : audit automatique axe-core (WCAG 2.1 A et AA) sur 21 pages. Les défauts détectés (contrastes,
  champs et boutons sans nom) ont été corrigés ; une alerte restante vient d'une donnée simulée sans titre.
  Un audit automatique ne prouve pas la conformité : un contrôle manuel reste nécessaire.
- Firefox, Edge et Safari : **non testés**. Aucun test unitaire Angular.

## 3. core-service (Java)

- `AttemptLimiter` et `SignedLink` : 4 cas compilés et exécutés hors Maven (Java 21, cible 17).
- Suite Maven (`mvn test`, 4 décembre 2026) : **17 tests réussis, 0 échec**, dont :
  - `ReportServicesTest` (6 cas : calculs Corps A/B, publications impactées, thèses, contrôles bloquants/avertissements, preview/DOCX/PDF/XLSX avec et sans CIN)
  - `ReportCinAccessTest` (verrouillage `withCin` au `SUPER_ADMIN`)
  - `ExcelUtilTest` (conversion `.xlsx` vers flux d'import)
  - `ChercheurActivityServiceTest` (génération fiche individuelle DOCX/PDF sans fuite de CIN)
  - `AttemptLimiterTest`, `CaptchaTest`, `ResetTokenTest`, `SignedLinkTest`, `PublicationVisibilityTest`

## 4. À compléter avant la remise

- Recette sur l'application réelle (`python3 tools/verifier_site.py`).
- Évaluation du moteur sur de vrais documents (`evaluation/evaluate.py --rapport`).
- Mesures de temps de chargement.
