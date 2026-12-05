"""Garde-fous du résumé génératif (cahier des charges §23.3 et §30.3)."""
import httpx
from fastapi import HTTPException

from config import settings


async def _get(path: str, authorization: str | None = None):
    headers = {"Authorization": authorization} if authorization else {}
    try:
        async with httpx.AsyncClient(timeout=10) as client:
            return await client.get(settings.CORE_SERVICE_URL.rstrip("/") + path, headers=headers)
    except httpx.HTTPError:
        raise HTTPException(503, "Service principal injoignable.")


async def require_admin(authorization: str | None):
    """Administrateur connecté, vérifié par le core-service."""
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(401, "Connexion administrateur requise.")
    profile = await _get("/api/user/profile", authorization)
    role = str(profile.json().get("role", "")) if profile.status_code == 200 else ""
    if role.removeprefix("ROLE_") not in ("ADMIN", "SUPER_ADMIN"):
        raise HTTPException(403, "Réservé aux administrateurs.")


async def require_external_ai(authorization: str | None):
    """Service en ligne : administrateur et activation explicite par le super-administrateur."""
    await require_admin(authorization)
    params = await _get("/api/public/parametres")
    if params.status_code != 200 or not params.json().get("iaExterneActive"):
        raise HTTPException(403, "IA externe désactivée : le super-administrateur peut l'activer dans Paramètres du site.")
