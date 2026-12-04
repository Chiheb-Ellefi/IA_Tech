"""Service de recherche documentaire du LIMTIC (Partie 3). Port 8086, entierement local."""
import hashlib
import hmac
import json
import time
from collections import defaultdict, deque
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from . import api_admin, api_public, db
from .config import Settings
from .core_client import CoreClient
from .pipeline import Worker


def seed_lexicon(database):
    with database.connect() as con:
        if con.execute("SELECT COUNT(*) FROM lexique").fetchone()[0]:
            return
        for e in json.loads((Path(__file__).parent / "lexique_initial.json").read_text(encoding="utf-8")):
            con.execute("INSERT INTO lexique(terme, variantes, axe) VALUES (?,?,?)",
                        (e["terme"], json.dumps(e["variantes"], ensure_ascii=False), e["axe"]))


class Links:
    """Liens de telechargement signes, a duree limitee."""

    def __init__(self, secret):
        self.secret = secret.encode()

    def sign(self, doc_id, ttl=300):
        expires = int(time.time()) + ttl
        return f"/api/documents/{doc_id}/file?exp={expires}&sig={self._mac(doc_id, expires)}"

    def valid(self, doc_id, expires, signature):
        return expires > time.time() and hmac.compare_digest(self._mac(doc_id, expires), signature)

    def _mac(self, doc_id, expires):
        return hmac.new(self.secret, f"{doc_id}:{expires}".encode(), hashlib.sha256).hexdigest()


def load_engine_settings(database, settings):
    with database.connect() as con:
        rows = {r["cle"]: r["valeur"] for r in con.execute("SELECT cle, valeur FROM parametres_moteur")}
    if "weights" in rows:
        vals = json.loads(rows["weights"])
        if len(vals) == 6:
            settings.weights = tuple(float(x) for x in vals)
    if "semantic_threshold" in rows:
        settings.semantic_threshold = float(rows["semantic_threshold"])
    if "rrf_k" in rows:
        settings.rrf_k = int(rows["rrf_k"])
    if "semantic_model" in rows:
        settings.semantic_model = rows["semantic_model"]
    if "recency_bonus" in rows:
        settings.recency_bonus = float(rows["recency_bonus"])
    if "cross_encoder_model" in rows:
        settings.cross_encoder_model = rows["cross_encoder_model"]


def create_app(settings=None, core=None):
    settings = settings or Settings()
    database = db.Database(settings.db_path)
    load_engine_settings(database, settings)
    seed_lexicon(database)
    core = core or CoreClient(settings.core_url)
    worker = Worker(database, settings, core)

    @asynccontextmanager
    async def lifespan(_):
        with database.connect() as con:      # statistiques conservees 12 mois
            con.execute("DELETE FROM requetes WHERE date < datetime('now', '-12 months')")
        if settings.run_worker:
            worker.start()
        yield
        worker.stopping = True
        worker.wake.set()

    app = FastAPI(title="LIMTIC — moteur de recherche documentaire", lifespan=lifespan)
    app.state.settings, app.state.database, app.state.core = settings, database, core
    app.state.worker, app.state.links = worker, Links(settings.link_secret)
    hits = defaultdict(deque)

    @app.middleware("http")
    async def rate_limit(request: Request, call_next):
        path = request.url.path
        if request.method == "GET" and (path.startswith("/api/search") or path.endswith("/file")):
            now, bucket = time.time(), hits[request.client.host if request.client else "?"]
            while bucket and bucket[0] < now - 60:
                bucket.popleft()
            if len(bucket) >= settings.rate_per_minute:
                return JSONResponse({"message": "Trop de requêtes, réessayez dans une minute."}, status_code=429)
            bucket.append(now)
        return await call_next(request)

    app.add_middleware(CORSMiddleware, allow_origins=settings.cors_origins, allow_methods=["*"], allow_headers=["*"])
    app.include_router(api_public.router)
    app.include_router(api_admin.router)

    @app.get("/health")
    def health():
        return {"status": "ok"}

    return app
