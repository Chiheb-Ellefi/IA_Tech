"""Garde-fous de l'IA externe (cahier des charges §23.3 et §30.3)."""
import httpx
from fastapi import HTTPException

from config import settings


async def require_external_ai(authorization: str | None):
    """Administrateur connecté (vérifié par le core-service) et IA externe activée par le super-administrateur."""
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(401, "Connexion administrateur requise.")
    base = settings.CORE_SERVICE_URL.rstrip("/")
    try:
        async with httpx.AsyncClient(timeout=10) as client:
            profile = await client.get(f"{base}/api/user/profile", headers={"Authorization": authorization})
            params = await client.get(f"{base}/api/public/parametres")
    except httpx.HTTPError:
        raise HTTPException(503, "Service principal injoignable.")
    role = str(profile.json().get("role", "")) if profile.status_code == 200 else ""
    if role.removeprefix("ROLE_") not in ("ADMIN", "SUPER_ADMIN"):
        raise HTTPException(403, "Réservé aux administrateurs.")
    if params.status_code != 200 or not params.json().get("iaExterneActive"):
        raise HTTPException(403, "IA externe désactivée : le super-administrateur peut l'activer dans Paramètres du site.")
