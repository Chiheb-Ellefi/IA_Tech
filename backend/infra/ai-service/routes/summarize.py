from fastapi import APIRouter, File, Form, Header, HTTPException, UploadFile

from config import settings
from models.schemas import SummarizeResponse
from services.guard import require_external_ai
from services.rag_service import summarize_pdf

router = APIRouter()


@router.post("/summarize", response_model=SummarizeResponse)
async def summarize_publication_pdf(file: UploadFile = File(...), publique: bool = Form(False),
                                    authorization: str | None = Header(None)):
    """
    Résumé génératif d'un PDF par Groq (service externe), option RS-31 du cahier des charges.
    Conditions (§23.3) : administrateur, IA externe activée par le super-administrateur, publication publique.
    Le résultat doit être relu et validé avant enregistrement (§30.3).
    """
    await require_external_ai(authorization)
    if not publique:
        raise HTTPException(400, "Réservé aux publications publiques : passez d'abord le statut à « Publié ».")
    if not settings.GROQ_API_KEY:
        raise HTTPException(503, "GROQ_API_KEY n'est pas configurée sur le serveur (fichier .env).")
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
