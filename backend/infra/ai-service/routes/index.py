from fastapi import APIRouter, HTTPException

from models.schemas import IndexRequest, IndexResponse
from services.sync_service import sync_once
from services.vector_store import vector_store

router = APIRouter()


@router.post("/index", response_model=IndexResponse)
async def index_publication(request: IndexRequest):
    combined_text = f"{request.title} {request.abstract} " + " ".join(request.keywords)
    vector_store.index_publication(request.publicationId, combined_text)
    return IndexResponse(message="Publication indexed successfully")


@router.delete("/index/{publication_id}", response_model=IndexResponse)
async def remove_publication(publication_id: str):
    vector_store.delete_publication(publication_id)
    return IndexResponse(message="Publication removed from index")


@router.post("/sync")
async def sync_index():
    """Re-synchronise the whole index with the core service's publications."""
    try:
        return await sync_once()
    except Exception as e:
        raise HTTPException(status_code=502, detail=f"Could not reach core service: {e!r}")
