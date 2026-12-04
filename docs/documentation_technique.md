# Documentation technique et guide de déploiement — site du LIMTIC

## 1. Architecture

```mermaid
flowchart LR
  N[Nginx : HTTPS] -->|/| A[Angular 17, fichiers statiques]
  N -->|/api/| C[core-service : Spring Boot 3.3, Java 17, port 8082]
  N -->|/search/| S[search-service : FastAPI, port 8086]
  N -->|/ai/| I[ai-service : FastAPI, port 8085]
  C --> P[(PostgreSQL 16)]
  C --> R[(storage/reports, uploads)]
  S --> D[(SQLite FTS5 et PDF : data/)]
  S -->|identité, fiches| C
  I -->|publications publiées| C
  I --> V[(ChromaDB local)]
  I --> O[Ollama : modèle local qwen3.5:2b]
  I -.->|option, documents publics| G[Groq, en ligne]
```

| Composant | Rôle | Dossier |
|---|---|---|
| core-service | API REST, authentification JWT, membres, publications, événements, rapport d'activité, paramètres, e-mails | `backend/infra/core-service` |
| search-service | Moteur de recherche documentaire : dépôt, extraction, OCR, index plein texte, visibilité | `backend/infra/search-service` |
| ai-service | Recherche par le sens des publications, mots-clés et recommandations (modèle local `multilingual-e5-small`), résumé génératif optionnel (Ollama local par défaut) | `backend/infra/ai-service` |
| Ollama | Petit modèle de langage local pour le résumé génératif (RS-31) | service système `ollama` |
| Frontend | Angular 17 (composants autonomes) | `ia-technology-frontend` |
| Base | PostgreSQL 16 (Docker en développement) | `docker-compose.yml` |

`backend/infra/auth-service` et `backend/infra/config` sont des restes d'une ancienne version et ne sont pas utilisés.
Schéma de la base et diagrammes UML : `docs/conception.md`.

## 2. Développement local (Fedora)

### Prérequis
```bash
sudo dnf install java-21-openjdk-devel maven nodejs python3 docker libreoffice-writer clamav clamav-update
sudo systemctl enable --now docker && sudo usermod -aG docker $USER   # puis se reconnecter
sudo freshclam                                                        # base antivirus
```
Versions minimales : Java 17, Maven 3.9, Node 18, Python 3.9.
LibreOffice (dépôt de DOCX) et ClamAV (antivirus) sont facultatifs : sans eux, ces deux fonctions sont désactivées.

### Lancer
```bash
docker compose up -d db
./start.sh          # core-service, ai-service, search-service et Angular ; Ctrl+C arrête tout
./stop.sh           # libère les ports si un service est resté actif
```
- **Adresses :** site http://localhost:4200 ; API http://localhost:8082/swagger-ui.html ; moteur http://localhost:8086/docs ; IA http://localhost:8085/docs.
- **Journaux :** dossier `logs/`.
- **Vérification automatique :** `python3 tools/verifier_site.py` (ajoutez `--ecriture` pour tester aussi les créations).

### Tests
```bash
(cd backend/infra/core-service && mvn clean test)                                   # tests Java
(cd backend/infra/search-service && venv/bin/python -m pytest -q --cov=app)         # moteur et couverture
(cd ia-technology-frontend && npx ng build --configuration development)             # compilation Angular
```
Résultats : `docs/rapport_tests.md`.

## 3. Configuration

Toutes les valeurs se règlent par variables d'environnement. **Les valeurs par défaut ne conviennent qu'au poste de développement.**

### core-service (`application.yml`)

| Variable | Rôle | Défaut |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Connexion PostgreSQL | base locale `iatech_core` |
| `JWT_SECRET` | Signe les sessions, les liens de rapport, les liens de réinitialisation et le captcha (32 caractères au moins) | valeur de développement : **à changer** |
| `CRYPTO_KEY` | Chiffre les CIN et le mot de passe SMTP. **Ne jamais la changer une fois des données saisies** : elles deviendraient illisibles | valeur de développement : **à changer avant la première saisie réelle** |
| `ADMIN_EMAIL`, `ADMIN_USERNAME`, `ADMIN_PASSWORD` | Compte super-administrateur créé au premier démarrage | `admin@iatech.com` / mot de passe de développement |
| `MODERATOR_EMAIL`, `MODERATOR_USERNAME`, `MODERATOR_PASSWORD` | Compte modérateur initial | idem |
| `SEED_SAMPLE_DATA` | Données de démonstration dans une base vide | `false` |
| `REPORT_STORAGE_DIR` | Fichiers du rapport généré (hors racine web) | `storage/reports/` |
| `APP_FRONTEND_URL` | Adresse du site, utilisée dans les e-mails de réinitialisation | `http://localhost:4200` |
| `APP_CORS_ORIGINS` | Origines autorisées, séparées par des virgules (inutile si tout passe par le même domaine) | `http://localhost:4200,…` |
| `APP_RATE_LIMIT_AUTH_PER_MINUTE` | Appels de connexion et de contact par minute et par adresse IP | `20` |
| `APP_MAIL_FROM`, `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | Serveur d'e-mail de secours si celui des Paramètres du site est vide | aucun |
| `APP_RAPPELS_CRON` | Heure des relances RA-17 | `0 0 8 * * *` |
| `APP_RESET_LOG_LINK` | Écrit le lien de réinitialisation dans le journal (**démonstration uniquement**) | `false` |

### search-service (`app/config.py`)

| Variable | Rôle | Défaut |
|---|---|---|
| `SEARCH_DATA_DIR` | Base SQLite et PDF déposés (hors racine web) | `data/` |
| `CORE_URL` | Adresse du core-service | `http://localhost:8082` |
| `CORS_ORIGINS` | Origines autorisées | localhost:4200 |
| `MAX_FILE_MB`, `EXTRACT_TIMEOUT` | Taille maximale d'un fichier, durée maximale d'extraction | 100 Mo, 600 s |
| `INTERNAL_ROLES` | Rôles qui voient les documents « Interne » | `ADMIN,MODERATEUR,CHERCHEUR` |
| `RATE_PER_MINUTE` | Débit maximal de recherche et de téléchargement | 240 |
| `SEARCH_LINK_SECRET` | Signe les liens de téléchargement (aléatoire à chaque démarrage si vide) | aléatoire |
| `ANTIVIRUS_CMD` | Commande antivirus (`start.sh` met `clamscan --no-summary` si ClamAV est installé) | vide = pas d'analyse |
| `OFFICE_CMD` | Conversion DOCX vers PDF | `soffice` s'il est trouvé |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, `SMTP_FROM` | E-mail de fin de traitement | désactivé |
| `SEMANTIC_MODEL`, `SEMANTIC_THRESHOLD` | Recherche sémantique (ex. `intfloat/multilingual-e5-small`) | désactivée |
| `FIELD_WEIGHTS` | Poids titre, mots-clés, résumé, auteurs, texte, bibliographie | `3,2.5,2,2,1,0.2` |

### ai-service (fichier `.env`, jamais versionné)

| Variable | Rôle | Défaut |
|---|---|---|
| `LLM_PROVIDER` | Résumé génératif : `ollama` (local), `groq` (en ligne) ou `aucun` | `ollama` |
| `OLLAMA_URL`, `OLLAMA_MODEL`, `OLLAMA_TIMEOUT` | Serveur Ollama, modèle, délai maximal | `http://localhost:11434`, `qwen3.5:2b`, 300 s |
| `MODEL_NAME` | Modèle de représentation (recherche, mots-clés, recommandations) | `intfloat/multilingual-e5-small` |
| `SEARCH_MAX_DISTANCE` | Seuil de pertinence sémantique (à régler avec l'évaluation) | 0,45 pour E5 |
| `GROQ_API_KEY` | Clé Groq, seulement si `LLM_PROVIDER=groq` | vide |
| `GROQ_MODEL`, `GROQ_FALLBACK_MODEL` | Modèles Groq | `openai/gpt-oss-120b`, `openai/gpt-oss-20b` |
| `CORE_SERVICE_URL`, `SYNC_ON_STARTUP`, `CORS_ORIGINS` | Liaison au core-service, indexation au démarrage | localhost |

Résumé génératif (§23.3) : avec Ollama, rien ne quitte le serveur ; avec Groq, il faut l'activation par le
super-administrateur (Paramètres du site) et seules les publications publiques sont envoyées.

Installation d'Ollama : `curl -fsSL https://ollama.com/install.sh | sh` puis `ollama pull qwen3.5:2b`
(environ 2 Go de mémoire pendant la génération ; conseillé pour une machine de 8 Go).

## 4. Mise en production

Méthode conseillée : un serveur Linux (VPS ou serveur de l'établissement), un seul nom de domaine, Nginx en HTTPS
devant les trois services. Comme tout est sur la même origine, il n'y a pas de CORS à configurer.

### 4.1 Construire
```bash
# Frontend : environment.prod.ts utilise des adresses relatives (/api, /search/api, /ai)
cd ia-technology-frontend && npm ci && npx ng build --configuration production
# Résultat : ia-technology-frontend/dist/ia-technology-frontend/browser/

# core-service : un seul fichier .jar
cd backend/infra/core-service && mvn -q clean package -DskipTests
# Résultat : target/core-service-0.0.1-SNAPSHOT.jar

# search-service et ai-service : environnement Python
cd backend/infra/search-service && python3 -m venv venv && venv/bin/pip install -r requirements.txt
cd backend/infra/ai-service && python3 -m venv venv && venv/bin/pip install -r requirements.txt
```

### 4.2 Secrets
Créez `/etc/limtic/core.env`, lisible par root uniquement (`chmod 600`) :
```bash
DB_URL=jdbc:postgresql://localhost:5432/iatech_core
DB_USERNAME=limtic
DB_PASSWORD=...                       # openssl rand -base64 24
JWT_SECRET=...                        # openssl rand -base64 48
CRYPTO_KEY=...                        # openssl rand -base64 32 — à conserver précieusement
ADMIN_EMAIL=...
ADMIN_PASSWORD=...
APP_FRONTEND_URL=https://limtic.exemple.tn
```
Faites de même pour `search.env` (`SEARCH_LINK_SECRET`, `CORE_URL=http://127.0.0.1:8082`) et pour le `.env` d'ai-service.

### 4.3 Services systemd (exemple pour core-service)
```ini
# /etc/systemd/system/limtic-core.service
[Unit]
After=network.target postgresql.service
[Service]
User=limtic
WorkingDirectory=/opt/limtic/backend/infra/core-service
EnvironmentFile=/etc/limtic/core.env
ExecStart=/usr/bin/java -jar target/core-service-0.0.1-SNAPSHOT.jar
Restart=on-failure
[Install]
WantedBy=multi-user.target
```
- **search-service :** `ExecStart=/opt/limtic/backend/infra/search-service/venv/bin/uvicorn app.server:app --host 127.0.0.1 --port 8086`.
- **ai-service :** `ExecStart=…/ai-service/venv/bin/uvicorn main:app --host 127.0.0.1 --port 8085`.
- **Activation :** `sudo systemctl enable --now limtic-core limtic-search limtic-ai`.

Les services n'écoutent que sur `127.0.0.1` : seul Nginx est exposé.

### 4.4 Nginx et HTTPS
```nginx
server {
    server_name limtic.exemple.tn;
    root /opt/limtic/ia-technology-frontend/dist/ia-technology-frontend/browser;
    client_max_body_size 100m;

    location / { try_files $uri $uri/ /index.html; }
    location ~* \.(js|css|png|jpg|svg|woff2)$ { expires 30d; add_header Cache-Control "public, immutable"; }

    location /api/    { proxy_pass http://127.0.0.1:8082; include proxy_params; }
    location /search/ { proxy_pass http://127.0.0.1:8086/; include proxy_params; }   # « / » final : retire /search
    location /ai/     { proxy_pass http://127.0.0.1:8085; include proxy_params; proxy_read_timeout 120s; }
}
```
`proxy_params` doit contenir :
```nginx
proxy_set_header Host $host;
proxy_set_header X-Forwarded-Proto $scheme;
proxy_set_header X-Forwarded-For $remote_addr;   # remplace la valeur envoyée par le visiteur
```
Le core-service lit l'adresse du visiteur dans `X-Forwarded-For` (`forward-headers-strategy: framework`)
pour limiter le débit des connexions. Nginx doit donc **remplacer** cet en-tête, et non le compléter, sinon un robot pourrait le falsifier.

Certificat gratuit : `sudo certbot --nginx -d limtic.exemple.tn` (HTTPS obligatoire, §5.2.2).

### 4.5 Après le premier démarrage
1. Connectez-vous avec `ADMIN_EMAIL` et changez le mot de passe dans « Mon profil ».
2. Ouvrez Paramètres du site : nom, coordonnées, SMTP, puis envoyez un e-mail de test.
3. Importez les données (Administration > Importer des données), puis déposez les PDF du moteur.

### 4.6 Sauvegardes
```bash
pg_dump -U limtic iatech_core | gzip > /sauvegardes/core-$(date +%F).sql.gz
tar czf /sauvegardes/fichiers-$(date +%F).tgz \
  backend/infra/core-service/uploads backend/infra/core-service/storage backend/infra/search-service/data
```
Gardez aussi une copie de `CRYPTO_KEY` hors du serveur : sans elle, les CIN sauvegardés sont illisibles.

### 4.7 Liste de contrôle sécurité
- [ ] `JWT_SECRET`, `CRYPTO_KEY`, mots de passe des comptes initiaux et de la base changés
- [ ] HTTPS actif, ports 8082, 8085, 8086 et 5432 fermés vers l'extérieur
- [ ] `APP_RESET_LOG_LINK` absent ou à `false`
- [ ] ClamAV installé et base à jour (`freshclam` automatique)
- [ ] IA externe désactivée, sauf décision explicite du super-administrateur
- [ ] Dépôt Git privé ; aucun fichier `.env` ni document contenant des CIN versionné
- [ ] Sauvegardes testées (restauration d'essai)

## 5. Référence de l'API

Documentation interactive : `/swagger-ui.html` (core-service), `/docs` (search-service et ai-service).
Sauf mention « public », les appels exigent l'en-tête `Authorization: Bearer <jeton>` obtenu par `POST /api/v1/auth/login`.
Les rôles suivent la hiérarchie SUPER_ADMIN > ADMIN > MODERATEUR > UTILISATEUR, et CHERCHEUR > UTILISATEUR :
« ADMIN » signifie donc administrateur ou super-administrateur.

### 5.1 core-service (port 8082)

#### Actualite

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/moderateur/actualites` | MODERATEUR, ADMIN |
| POST | `/api/moderateur/actualites` | MODERATEUR, ADMIN |
| DELETE | `/api/moderateur/actualites/{id}` | MODERATEUR, ADMIN |
| PUT | `/api/moderateur/actualites/{id}` | MODERATEUR, ADMIN |
| PUT | `/api/moderateur/actualites/{id}/epingle` | MODERATEUR, ADMIN |
| PUT | `/api/moderateur/actualites/{id}/visibilite` | MODERATEUR, ADMIN |
| GET | `/api/public/actualites` | public |
| GET | `/api/public/actualites/categorie/{cat}` | public |
| GET | `/api/public/actualites/epingles` | public |
| GET | `/api/public/actualites/{id}` | public |

#### Audit

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/admin/audit` | ADMIN |
| POST | `/api/admin/audit/rappels` | ADMIN |

#### Auth

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/v1/auth/login` | public |
| POST | `/api/v1/auth/register` | public |

#### Chercheur

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/admin/chercheurs` | ADMIN |
| DELETE | `/api/admin/chercheurs/{id}` | ADMIN |
| GET | `/api/admin/chercheurs/{id}` | ADMIN |
| PUT | `/api/admin/chercheurs/{id}` | ADMIN |
| GET | `/api/public/chercheurs` | public |
| GET | `/api/public/chercheurs/domaine/{domaineId}` | public |
| GET | `/api/public/chercheurs/search` | public |
| GET | `/api/public/chercheurs/specialite` | public |
| GET | `/api/public/chercheurs/{id}` | public |
| GET | `/api/public/directeur` | public |

#### Contact

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/public/captcha` | public |
| POST | `/api/public/contact` | public |

#### Domaine

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/admin/domaines` | ADMIN |
| DELETE | `/api/admin/domaines/{id}` | ADMIN |
| PUT | `/api/admin/domaines/{id}` | ADMIN |
| GET | `/api/public/domaines` | public |
| GET | `/api/public/domaines/search` | public |
| GET | `/api/public/domaines/{id}` | public |

#### EspaceChercheur

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/chercheur/moi` | CHERCHEUR |
| PUT | `/api/chercheur/moi` | CHERCHEUR |
| GET | `/api/chercheur/moi/publications` | CHERCHEUR |
| POST | `/api/chercheur/moi/publications` | CHERCHEUR |
| PUT | `/api/chercheur/moi/publications/{id}` | CHERCHEUR |

#### Etablissement

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/admin/etablissements` | ADMIN |
| DELETE | `/api/admin/etablissements/{id}` | ADMIN |
| PUT | `/api/admin/etablissements/{id}` | ADMIN |
| GET | `/api/public/etablissements` | public |

#### Etudiant

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/admin/doctorants` | ADMIN |
| DELETE | `/api/admin/doctorants/{id}` | ADMIN |
| GET | `/api/admin/doctorants/{id}` | ADMIN |
| PUT | `/api/admin/doctorants/{id}` | ADMIN |
| POST | `/api/admin/masteriens` | ADMIN |
| DELETE | `/api/admin/masteriens/{id}` | ADMIN |
| GET | `/api/admin/masteriens/{id}` | ADMIN |
| PUT | `/api/admin/masteriens/{id}` | ADMIN |
| GET | `/api/public/doctorants` | public |
| GET | `/api/public/doctorants/{id}` | public |
| GET | `/api/public/masteriens` | public |
| GET | `/api/public/masteriens/{id}` | public |

#### Evenement

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/admin/evenements` | ADMIN, MODERATEUR |
| DELETE | `/api/admin/evenements/{id}` | ADMIN, MODERATEUR |
| PUT | `/api/admin/evenements/{id}` | ADMIN, MODERATEUR |
| GET | `/api/public/evenements` | public |
| GET | `/api/public/evenements/a-venir` | public |
| GET | `/api/public/evenements/{id}` | public |

#### File

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/files/download/{fileName:.+}` | public |
| POST | `/api/files/upload` | ADMIN, MODERATEUR |

#### Import

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/admin/import/{type}` | ADMIN |

#### MembreAdmin

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/admin/membres` | ADMIN |
| GET | `/api/admin/membres/export` | ADMIN |

#### Parametres

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/admin/parametres` | SUPER_ADMIN |
| PUT | `/api/admin/parametres` | SUPER_ADMIN |
| POST | `/api/admin/parametres/test-email` | SUPER_ADMIN |
| GET | `/api/public/parametres` | public |

#### PasswordReset

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/v1/auth/forgot-password` | public |
| POST | `/api/v1/auth/reset-password` | public |

#### ProjetMisEnAvant

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/moderateur/projets-mis-en-avant` | MODERATEUR, ADMIN |
| POST | `/api/moderateur/projets-mis-en-avant` | MODERATEUR, ADMIN |
| DELETE | `/api/moderateur/projets-mis-en-avant/{id}` | MODERATEUR, ADMIN |
| PUT | `/api/moderateur/projets-mis-en-avant/{id}` | MODERATEUR, ADMIN |
| PUT | `/api/moderateur/projets-mis-en-avant/{id}/ordre` | MODERATEUR, ADMIN |
| GET | `/api/public/projets-mis-en-avant` | public |

#### PublicStats

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/public/stats` | public |

#### Publication

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/admin/publications` | ADMIN |
| POST | `/api/admin/publications` | ADMIN |
| DELETE | `/api/admin/publications/{id}` | ADMIN |
| GET | `/api/admin/publications/{id}` | ADMIN |
| PUT | `/api/admin/publications/{id}` | ADMIN |
| PUT | `/api/admin/publications/{id}/statut` | ADMIN |
| GET | `/api/public/publications` | public |
| GET | `/api/public/publications/domaine/{domaineId}` | public |
| GET | `/api/public/publications/facettes` | public |
| GET | `/api/public/publications/page` | public |
| GET | `/api/public/publications/search` | public |
| GET | `/api/public/publications/titre` | public |
| GET | `/api/public/publications/type/{type}` | public |
| GET | `/api/public/publications/{id}` | public |
| GET | `/api/user/publications/chercheur/{chercheurId}` | UTILISATEUR, MODERATEUR, ADMIN |

#### Report

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/admin/report/brevets` | ADMIN |
| POST | `/api/admin/report/brevets` | ADMIN |
| DELETE | `/api/admin/report/brevets/{id}` | ADMIN |
| PUT | `/api/admin/report/brevets/{id}` | ADMIN |
| DELETE | `/api/admin/report/budget/{ligneId}` | ADMIN |
| GET | `/api/admin/report/campagnes` | ADMIN |
| POST | `/api/admin/report/campagnes` | ADMIN |
| GET | `/api/admin/report/campagnes/annee/{annee}` | ADMIN |
| DELETE | `/api/admin/report/campagnes/{id}` | ADMIN |
| GET | `/api/admin/report/campagnes/{id}` | ADMIN |
| PUT | `/api/admin/report/campagnes/{id}` | ADMIN |
| GET | `/api/admin/report/campagnes/{id}/budget` | ADMIN |
| PUT | `/api/admin/report/campagnes/{id}/budget` | ADMIN |
| GET | `/api/admin/report/campagnes/{id}/texte` | ADMIN |
| PUT | `/api/admin/report/campagnes/{id}/texte` | ADMIN |
| PATCH | `/api/admin/report/campagnes/{year}/status` | ADMIN |
| GET | `/api/admin/report/conventions` | ADMIN |
| POST | `/api/admin/report/conventions` | ADMIN |
| DELETE | `/api/admin/report/conventions/{id}` | ADMIN |
| PUT | `/api/admin/report/conventions/{id}` | ADMIN |
| GET | `/api/admin/report/files/{versionId}/download` | ADMIN |
| GET | `/api/admin/report/habilitations` | ADMIN |
| POST | `/api/admin/report/habilitations` | ADMIN |
| DELETE | `/api/admin/report/habilitations/{id}` | ADMIN |
| PUT | `/api/admin/report/habilitations/{id}` | ADMIN |
| GET | `/api/admin/report/identite` | ADMIN |
| PUT | `/api/admin/report/identite` | ADMIN |
| POST | `/api/admin/report/masters-soutenus` | ADMIN |
| PUT | `/api/admin/report/masters-soutenus/{id}` | ADMIN |
| GET | `/api/admin/report/obtentions-vegetales` | ADMIN |
| POST | `/api/admin/report/obtentions-vegetales` | ADMIN |
| DELETE | `/api/admin/report/obtentions-vegetales/{id}` | ADMIN |
| PUT | `/api/admin/report/obtentions-vegetales/{id}` | ADMIN |
| GET | `/api/admin/report/projets` | ADMIN |
| POST | `/api/admin/report/projets` | ADMIN |
| DELETE | `/api/admin/report/projets/{id}` | ADMIN |
| PUT | `/api/admin/report/projets/{id}` | ADMIN |
| GET | `/api/admin/report/regles` | ADMIN |
| PUT | `/api/admin/report/regles/{cle}` | ADMIN |
| POST | `/api/admin/report/theses` | ADMIN |
| PUT | `/api/admin/report/theses/{id}` | ADMIN |
| GET | `/api/admin/report/{year}/bilan-proposition` | ADMIN |
| GET | `/api/admin/report/{year}/checks` | ADMIN |
| POST | `/api/admin/report/{year}/generate` | ADMIN |
| GET | `/api/admin/report/{year}/preview` | ADMIN |
| GET | `/api/admin/report/{year}/summary` | ADMIN |
| GET | `/api/admin/report/{year}/tables/{code}.csv` | ADMIN |
| GET | `/api/admin/report/{year}/versions` | ADMIN |

#### SignedReport

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/admin/report/files/{versionId}/link` | ADMIN |
| GET | `/api/signed/report/{token}` | public |

#### Soutenance

| Méthode | Chemin | Accès |
|---|---|---|
| DELETE | `/api/admin/masters-soutenus/{id}` | ADMIN |
| DELETE | `/api/admin/theses/{id}` | ADMIN |
| GET | `/api/public/masters-soutenus` | public |
| GET | `/api/public/theses` | public |

#### User

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/admin/users` | SUPER_ADMIN |
| DELETE | `/api/admin/users/{id}` | SUPER_ADMIN |
| PUT | `/api/admin/users/{id}/actif` | SUPER_ADMIN |
| PUT | `/api/admin/users/{id}/role` | SUPER_ADMIN |
| GET | `/api/user/profile` | connecté |
| PUT | `/api/user/profile` | connecté |
### 5.2 search-service (port 8086, préfixe `/api`)

| Méthode | Chemin | Accès |
|---|---|---|
| GET | `/api/search` | public : seuls les documents visibles pour l'appelant sont renvoyés |
| GET | `/api/search/suggest`, `/api/search/export`, `/api/themes` | public |
| POST | `/api/search/click` | public, statistiques anonymes |
| GET | `/api/documents/{id}`, `/api/documents/{id}/similar` | public, selon la visibilité |
| GET | `/api/documents/{id}/file-link` puis `/api/documents/{id}/file` | lien signé à durée limitée |
| POST | `/api/documents`, `/api/documents/{id}/versions` | ADMIN |
| PATCH / DELETE | `/api/documents/{id}` | ADMIN |
| POST | `/api/documents/{id}/publish`, `/api/documents/{id}/reprocess` | ADMIN |
| GET | `/api/admin/documents`, `/api/admin/documents/{id}`, `/api/admin/fiches/{type}` | ADMIN |
| GET, POST, DELETE | `/api/admin/lexique…` (import CSV, amorçage depuis les publications) | ADMIN |
| GET, POST | `/api/admin/index/status`, `/api/admin/index/rebuild`, `/api/admin/search/stats` | ADMIN |

### 5.3 ai-service (port 8085, préfixe `/ai`)

| Méthode | Chemin | Rôle |
|---|---|---|
| GET | `/ai/search?q=` | Recherche par le sens des publications publiées (modèle local) |
| GET | `/ai/recommend/{id}` | Publications proches |
| POST | `/ai/keywords` | Mots-clés extraits localement |
| POST / DELETE | `/ai/index`, `/ai/index/{id}`, POST `/ai/sync` | Mise à jour de l'index |
| GET | `/ai/summarize/config` | Mode du résumé génératif (ollama, groq ou aucun) |
| POST | `/ai/summarize` | Résumé génératif : administrateur ; avec Groq, IA externe activée et publication publique |

## 6. Dépannage

| Problème | Solution |
|---|---|
| `There is no POM in this directory` | Lancer Maven dans `backend/infra/core-service` |
| Port déjà utilisé | `./stop.sh` |
| La recherche IA ne renvoie rien | `curl -X POST localhost:8085/ai/sync` |
| `model_not_found` de Groq | Modèle retiré par Groq : changer `GROQ_MODEL` dans `.env` |
| « Ollama ne répond pas » | `systemctl status ollama`, puis `ollama pull qwen3.5:2b` |
| Nouveau rôle sans effet | Se déconnecter puis se reconnecter |
| Les e-mails ne partent pas | Paramètres du site > « Envoyer un e-mail de test », puis `logs/core-service.log` |
| DOCX refusé | Installer LibreOffice (`soffice`) |
| CIN illisibles après redémarrage | `CRYPTO_KEY` a changé : remettre l'ancienne valeur |
