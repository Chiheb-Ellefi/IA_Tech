# AI Service

FastAPI service for the IA-Technology platform: semantic search, keyword
extraction, publication recommendations, PDF summarisation (RAG + Groq) and
search autocomplete.

It runs on **http://localhost:8085** and is called directly by the Angular
frontend. It also calls the Spring Boot core service (port 8082) to keep its
vector index in sync with the database.

## Run

Easiest: use `./start.sh` from the project root. Manually:

```bash
python3 -m venv venv && source venv/bin/activate
pip install -r requirements.txt
cp .env.example .env          # then add your GROQ_API_KEY (optional)
uvicorn main:app --host 0.0.0.0 --port 8085
```

The first start downloads the `all-MiniLM-L6-v2` embedding model (~90 MB).

## Endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/ai/search?q=...` | Semantic search (returns publication ids + score) |
| POST | `/ai/keywords` | Extract keywords from `{title, abstract}` |
| GET | `/ai/recommend/{publicationId}` | Similar publications |
| POST | `/ai/index` | Index / re-index one publication |
| DELETE | `/ai/index/{publicationId}` | Remove one publication from the index |
| POST | `/ai/sync` | Re-sync the whole index from the core service |
| POST | `/ai/summarize` | PDF upload -> AI abstract (needs `GROQ_API_KEY`) |
| GET | `/ai/autocomplete?q=...` | Search suggestions (needs `GROQ_API_KEY`) |
| GET | `/health` | Liveness check |

Interactive docs: http://localhost:8085/docs

## Index sync

At startup the service fetches `GET {CORE_SERVICE_URL}/api/public/publications`
(retrying until the core service is up), indexes anything missing/changed and
drops entries for publications that no longer exist. Disable with
`SYNC_ON_STARTUP=false`.
