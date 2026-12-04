from fastapi import APIRouter, File, Form, Header, HTTPException, UploadFile

from config import settings
from models.schemas import SummarizeResponse
from services.guard import require_admin, require_external_ai
from services.rag_service import summarize_pdf

router = APIRouter()


@router.get("/summarize/config")
async def summarize_config():
    """Mode du résumé génératif, pour adapter l'interface (aucune donnée sensible)."""
    provider = settings.LLM_PROVIDER if settings.LLM_PROVIDER in ("ollama", "groq") else "aucun"
    if provider == "groq" and not settings.GROQ_API_KEY:
        provider = "aucun"
    model = settings.OLLAMA_MODEL if provider == "ollama" else settings.GROQ_MODEL if provider == "groq" else None
    return {"provider": provider, "modele": model, "externe": provider == "groq"}


@router.post("/summarize", response_model=SummarizeResponse)
async def summarize_publication_pdf(file: UploadFile = File(...), publique: bool = Form(False),
                                    authorization: str | None = Header(None)):
    """
    Résumé génératif d'un PDF (option RS-31), toujours relu avant enregistrement (§30.3).
    - ollama : modèle local, tout document (rien ne quitte le serveur) ;
    - groq : service en ligne, publications publiques seulement, après activation par le super-administrateur (§23.3).
    """
    provider = (await summarize_config())["provider"]
    if provider == "aucun":
        raise HTTPException(503, "Résumé génératif désactivé sur ce serveur.")
    if provider == "groq":
        await require_external_ai(authorization)
        if not publique:
            raise HTTPException(400, "Réservé aux publications publiques : passez d'abord le statut à « Publié ».")
    else:
        await require_admin(authorization)
    if not (file.filename or "").lower().endswith(".pdf"):
        raise HTTPException(400, "Seuls les fichiers PDF sont acceptés.")
    file_bytes = await file.read()
    if not file_bytes:
        raise HTTPException(400, "Fichier vide.")
    try:
        return SummarizeResponse(resume=await summarize_pdf(file_bytes, settings.GROQ_API_KEY))
    except ValueError as e:
        raise HTTPException(422, str(e))
    except RuntimeError as e:
        raise HTTPException(502, str(e))
