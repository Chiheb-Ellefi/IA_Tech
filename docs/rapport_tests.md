# Rapport de tests — 1er décembre 2026

## 1. Moteur de recherche (pytest)

Commande : `cd backend/infra/search-service && venv/bin/python -m pytest -q --cov=app`

Résultat : **26 tests réussis**, couverture des lignes **87 %**.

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
| Thèses : sommaire, liste des figures et page HAL ignorés ; résumé sans titres ni doublons ; mots génériques exclus | test_long_documents.py | Réussi |
| Texte de figure retiré avant le résumé de l'auteur | test_long_documents.py | Réussi |
| Auteurs lus sous le titre (grands espaces, appels de note, majuscules, sous-titre écarté), DOI arXiv, revue ou conférence | test_long_documents.py | Réussi |
| Page de garde de thèse sans titre lisible : seul l'auteur après « par » ; légendes de figures exclues du résumé | test_long_documents.py | Réussi |
| Page de garde scannée : débris du tampon écartés, vrai titre et auteur « Prénom NOM » retrouvés | test_long_documents.py | Réussi |

Modules les moins couverts : `core_client.py` (24 %, remplacé par un faux service), `semantic.py` (67 %, aucun vrai modèle), `extraction.py` (74 %).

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
- Suite Maven (`mvn test`, 1er décembre 2026) : 10 tests réussis, 0 échec. Couverture Java non mesurée.

## 4. À compléter avant la remise

- Recette sur l'application réelle (`python3 tools/verifier_site.py`).
- Évaluation du moteur sur de vrais documents (`evaluation/evaluate.py --rapport`).
- Mesures de temps de chargement.
