# search-service — moteur de recherche documentaire (binôme C, Partie 3)

Local : FastAPI + SQLite FTS5 (BM25) + PyMuPDF. Aucun document ne sort du serveur.
Port **8086**, documentation interactive sur `/docs`. Python **3.10 ou plus**.

## Lancer
`./start.sh` à la racine, ou :

```bash
python3 -m venv venv && source venv/bin/activate      # Windows : venv\Scripts\activate
pip install -r requirements.txt
uvicorn app.server:app --port 8086
pytest                                                 # tests
```
OCR des PDF numérisés : installer Tesseract avec les langues `fra` et `eng`
(Ubuntu : `sudo apt install tesseract-ocr tesseract-ocr-fra`).

## Pipeline
Dépôt (type réel, taille, empreinte SHA-256, antivirus facultatif) → file d'attente → extraction dans un
sous-processus (colonnes, en-têtes répétés, césures, OCR) → métadonnées, résumés FR/EN, mots-clés →
passages d'environ 250 mots avec page → **À vérifier** → publication par un administrateur → index.

## Choix techniques
| Besoin | Choix | Raison |
|---|---|---|
| Index lexical | SQLite FTS5, BM25 pondéré (3 / 2,5 / 2 / 2 / 1 / 0,2) | aucun serveur à installer à l'hébergement |
| Français + anglais | racinisation Snowball, sans accents | requête racinisée dans les deux langues |
| Synonymes / FR→EN | lexique thématique administrable | traçable et signalé à l'utilisateur |
| Extraction | PyMuPDF (**licence AGPL** : à signaler à l'encadrant) | page, taille de police, vite |
| Sémantique | facultative, `SEMANTIC_MODEL`, fusion RRF k=60 | modèle lourd, à évaluer |
| Droits | filtre SQL avant classement, facettes, suggestions, similaires | cahier §23.3 |

## Intégration (rien n'est modifié dans core-service)
- Identité : le jeton JWT du site est vérifié par `GET /api/user/profile`.
- Chercheurs, domaines, publications, thèses, mastères : lus par `/api/public/**`.
- Le rattachement document ↔ fiche est stocké ici (`fiche_type`, `fiche_id`).
- Données : `data/search.db` et `data/files/` — **à sauvegarder**, jamais dans Git.

## Hébergement
Placer derrière le même proxy HTTPS que le site (ex. `/search/` → `127.0.0.1:8086`), adapter
`searchUrl` dans `environment.prod.ts`, définir `SEARCH_LINK_SECRET` et `CORS_ORIGINS`.
Un seul processus uvicorn (la file de traitement est dans le processus).
Derrière un proxy, ajouter `--proxy-headers` pour que la limitation de débit voie la vraie adresse.

## Évaluation (§31)
Publier le corpus, copier `evaluation/queries.example.json` vers `queries.json`, compléter à 30 requêtes
avec jugements de deux annotateurs, puis `python evaluation/evaluate.py evaluation/queries.json`.

## Limites connues / non fait
- Qualité non mesurée sur de vrais documents ; métadonnées par heuristiques, à vérifier à l'écran.
- Recherche sémantique et reclassement cross-encoder (RS-30) : testés avec des fonctions factices dans la suite unitaire (aucun modèle lourd téléchargé par défaut).
- Fonctionnalités récemment ajoutées : fichiers annexes facultatifs (`POST/DELETE /api/documents/{id}/annexes`, `GET /api/documents/{id}/annexes/{annexe_id}`), Q&A (`POST /api/search/ask` avec Ollama ou mode extractif), carte thématique (`GET /api/themes/carte`), alertes de recherche (`GET/POST/DELETE /api/alertes`, exécution périodique + `POST /api/admin/alertes/run`), navigation par chapitre, bonus de récence, et barre de progression d'envoi côté Angular.
