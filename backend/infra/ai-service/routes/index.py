from fastapi import APIRouter, Header, HTTPException

from models.schemas import IndexRequest, IndexResponse
from services.guard import require_admin
from services.sync_service import sync_once
from services.vector_store import vector_store

router = APIRouter()


@router.post("/index", response_model=IndexResponse)
async def index_publication(request: IndexRequest, authorization: str | None = Header(None)):
    await require_admin(authorization)
    combined_text = f"{request.title} {request.abstract} " + " ".join(request.keywords)
    vector_store.index_publication(request.publicationId, combined_text)
    return IndexResponse(message="Publication indexed successfully")


@router.delete("/index/{publication_id}", response_model=IndexResponse)
async def remove_publication(publication_id: str, authorization: str | None = Header(None)):
    await require_admin(authorization)
    vector_store.delete_publication(publication_id)
    return IndexResponse(message="Publication removed from index")


@router.post("/sync")
async def sync_index(authorization: str | None = Header(None)):
    """Re-synchronise the whole index with the core service's publications."""
    await require_admin(authorization)
    try:
        return await sync_once()
    except Exception as e:
        raise HTTPException(status_code=502, detail=f"Could not reach core service: {e!r}")
