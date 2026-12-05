# IA-Technology (monolith)

**Documentation (français)** : [guide d'administration](docs/guide_administration.md) ·
[documentation technique et déploiement](docs/documentation_technique.md) · [conception (UML, données)](docs/conception.md) ·
[rapport de tests](docs/rapport_tests.md) · [guide du rapport d'activité](docs/B_guide_utilisation.md) ·
[journal du binôme D (interface, données de démonstration)](CHANGES_BINOME_D.md)

```
Angular (4200) ──► Spring Boot core-service (8082) ──► PostgreSQL (5432)
      └──────────► FastAPI ai-service (8085) ──► ChromaDB (local) ; pulls publications from 8082
```
No gateway, registry or config server. The Spring app handles auth (JWT), REST API and file uploads.
`backend/infra/auth-service` and `backend/infra/config` are leftovers from the microservice version and are **not used**.

## Prerequisites
Java 17+, Maven 3.9+, Node 18+, Python 3.9+, and either Docker (for PostgreSQL) or a local PostgreSQL.

## Run
```bash
./start.sh        # DB (docker) + Spring + AI + Angular. Ctrl+C stops all.
./smoke-test.sh   # in another terminal, once everything is up
./stop.sh         # frees ports if something was left running
```
Open http://localhost:4200. Logs are in `logs/`. First start is slow (Maven + ~90 MB embedding model download).

Without Docker: create database `iatech_core` (user `postgres`, password `password`) or set
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

## Données de démonstration

Un script remplit le site avec un jeu de données **entièrement fictif** (18 chercheurs, 14 doctorants, 10 étudiants en
mastère, 27 publications, 8 événements, actualités, projets, thèses et mastères soutenus, données du rapport d'activité).
Ne pas les présenter comme les vraies données du laboratoire. Détails : [`tools/seed_demo/README.md`](tools/seed_demo/README.md).

```bash
./reset-db.sh                          # base vide (efface tout), une seule fois
SEED_SAMPLE_DATA=false ./start.sh      # démarre sans les 3 chercheurs d'exemple intégrés
# dans un autre terminal, une fois les services démarrés :
python3 tools/seed_demo/seed_demo.py   # mot de passe admin demandé ; --no-photos pour éviter Pillow
```

Le script peut être relancé sans créer de doublons. Pour les vraies données, utiliser plutôt `tools/import_rapport`
(rapport d'activité 2025) ; ne pas mélanger les deux sur une même base.

## Default accounts (created on first start)
| Role | Email | Password |
|---|---|---|
| ADMIN | admin@iatech.com | Admin123! |
| MODERATEUR | moderateur@iatech.com | Moderateur123! |

Self-registration creates `UTILISATEUR`. Change these via `ADMIN_EMAIL`, `ADMIN_PASSWORD`, … (see `application.yml`).
Demo domains/researchers/publications are inserted only into empty tables (`SEED_SAMPLE_DATA=false` to disable).

## Configuration
- `JWT_SECRET` (>= 32 chars): set it for any non-local use. It is stable across restarts.
- `backend/infra/ai-service/.env`: `GROQ_API_KEY` enables PDF summaries and autocomplete (everything else works without it).
- Frontend URLs: `ia-technology-frontend/src/environments/`.

## Troubleshooting
- **Existing database from the old version**: nothing to migrate; tables are updated automatically.
- **Search returns nothing**: the AI service syncs publications from Spring at startup (retrying until Spring is up). Force it: `curl -X POST localhost:8085/ai/sync`.
- **Port busy**: `./stop.sh`.
- **`bad interpreter: .../venv/bin/python3.x: No such file or directory`** (`logs/search-service-install.log` ou
  `logs/ai-service.log`) : le dossier `venv` a été créé à un autre emplacement (dossier du projet renommé ou déplacé).
  Le supprimer et relancer : `./stop.sh && rm -rf backend/infra/search-service/venv backend/infra/ai-service/venv && ./start.sh`.
- **Onglet « Documents » vide ou message « Impossible de joindre le serveur »** : le service de recherche (port 8086) n'est pas
  démarré. Vérifier `curl http://localhost:8086/docs` puis `logs/search-service.log` et `logs/search-service-install.log`.

## Mot de passe oublié et workflow de publication

Envoi d'e-mails du core-service (variables d'environnement, avant `./start.sh`) :

```bash
export SPRING_MAIL_HOST=smtp.exemple.tn SPRING_MAIL_PORT=587
export SPRING_MAIL_USERNAME=... SPRING_MAIL_PASSWORD=...
export SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=true SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=true
export APP_MAIL_FROM=... APP_FRONTEND_URL=http://localhost:4200
```

Démonstration sans SMTP : `export APP_RESET_LOG_LINK=true` écrit le lien dans `logs/core-service.log`.
Ne jamais l'activer en production : toute personne lisant le journal pourrait prendre le compte.

Publications : brouillon → soumis → publié. Seules les publications publiées sont visibles du public,
comptées dans les statistiques et reprises dans le rapport d'activité.

## Rôles, paramètres et e-mails (lot 5)

- **Rôles** : Utilisateur < Chercheur ; Utilisateur < Modérateur < Administrateur < Super-administrateur.
  Le compte `admin` initial devient super-administrateur au démarrage s'il n'en existe aucun.
  Seul le super-administrateur gère les comptes et les paramètres du site.
- **Chercheur** : donner le rôle « Chercheur » à un compte dont l'e-mail est celui d'une fiche chercheur.
  Menu du compte > « Mon espace chercheur » : modifier sa fiche, proposer ses publications (validées par un administrateur).
- **Paramètres du site** (Administration > Paramètres du site) : nom, logo, couleur, SEO, coordonnées, réseaux sociaux,
  serveur SMTP (mot de passe chiffré en base) avec bouton « Envoyer un e-mail de test ».
- **Contact** : message envoyé par le serveur à l'e-mail du laboratoire, avec un calcul anti-robot et un débit limité.
- **Relances du rapport (RA-17)** : chaque jour à 8 h, e-mail aux chercheurs actifs 14, 7 et 1 jours avant l'échéance
  d'une campagne « Saisie ouverte ». Bouton de vérification immédiate dans le journal d'audit.
- **Recherche sémantique** : `export SEMANTIC_MODEL=intfloat/multilingual-e5-small` avant `./start.sh`,
  puis relancer le traitement des documents déjà publiés.
- **Traductions** : chaînes dans `ia-technology-frontend/src/app/i18n/` (`fr.ts`, `en.ts`), pipe `| t`.
