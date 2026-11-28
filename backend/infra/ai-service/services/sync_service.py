"""
Keeps the vector index in step with the publications stored by the Spring Boot
monolith.

On startup (and on demand via POST /ai/sync) it downloads the public publication
list from the core service and then
  * indexes publications that are missing or whose text changed,
  * removes index entries whose publication no longer exists.

Nothing is ever removed if the core service could not be reached, so a temporary
outage can never wipe the index.
"""
import asyncio

import httpx

from config import settings
from services.vector_store import vector_store


def build_index_text(pub: dict) -> str:
    """Same recipe as POST /ai/index: title + abstract + keywords."""
    title = pub.get("titre") or ""
    abstract = pub.get("resume") or ""
    keywords = [k.strip() for k in (pub.get("motsCles") or "").split(",") if k.strip()]
    return f"{title} {abstract} " + " ".join(keywords)


async def fetch_publications() -> list[dict]:
    url = f"{settings.CORE_SERVICE_URL.rstrip('/')}/api/public/publications"
    async with httpx.AsyncClient(timeout=15) as client:
        resp = await client.get(url)
        resp.raise_for_status()
        data = resp.json()
        return data if isinstance(data, list) else []


def _apply(publications: list[dict]) -> dict:
    existing = vector_store.indexed_documents()
    wanted: dict[str, str] = {}
    for pub in publications:
        if pub.get("id") is None:
            continue
        wanted[str(pub["id"])] = build_index_text(pub)

    indexed = 0
    for pid, text in wanted.items():
        if existing.get(pid) != text:
            vector_store.index_publication(pid, text)
            indexed += 1

    removed = 0
    for pid in existing:
        if pid not in wanted:
            vector_store.delete_publication(pid)
            removed += 1

    return {"total": len(wanted), "indexed": indexed, "removed": removed}


async def sync_once() -> dict:
    publications = await fetch_publications()
    # Embedding is CPU-bound; keep it off the event loop.
    return await asyncio.to_thread(_apply, publications)


async def sync_with_retry(attempts: int = 30, delay: float = 5.0) -> None:
    """Background task used at startup: the core service may still be booting."""
    for attempt in range(1, attempts + 1):
        try:
            stats = await sync_once()
            print(f"[sync] OK -> {stats}")
            return
        except Exception as e:
            print(f"[sync] core service not ready yet ({attempt}/{attempts}): {e!r}")
            await asyncio.sleep(delay)
    print("[sync] gave up. Run POST /ai/sync once the core service is up.")
