"""Lecture des donnees du site (binomes A et B) par l'API de core-service. Lecture seule."""
import hashlib
import time

import httpx


class CoreClient:
    def __init__(self, base_url):
        self.base_url = base_url
        self._cache = {}

    def _get(self, path, token=None):
        headers = {"Authorization": f"Bearer {token}"} if token else {}
        return httpx.get(self.base_url + path, headers=headers, timeout=10, trust_env=False)

    def user(self, token):
        """Utilisateur du jeton (verifie par Spring), ou None. Mis en cache 60 s."""
        key = hashlib.sha256(token.encode()).hexdigest()
        cached = self._cache.get(key)
        if cached and cached[0] > time.time():
            return cached[1]
        try:
            res = self._get("/api/user/profile", token)
        except httpx.HTTPError:
            return None              # core indisponible : on retombe sur les droits « visiteur »
        user = None
        if res.status_code == 200:
            body = res.json()
            user = {"email": body.get("email"), "role": str(body.get("role", "")).removeprefix("ROLE_")}
        if len(self._cache) > 1000:
            self._cache.clear()
        self._cache[key] = (time.time() + 60, user)
        return user

    def public(self, resource):
        """Liste publique : publications, chercheurs, domaines, theses, masters-soutenus."""
        try:
            res = self._get(f"/api/public/{resource}")
            return res.json() if res.status_code == 200 else []
        except (httpx.HTTPError, ValueError):
            return []
