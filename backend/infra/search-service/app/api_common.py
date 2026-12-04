from fastapi import HTTPException, Request

from . import db


def current_user(request: Request):
    header = request.headers.get("authorization", "")
    user = request.app.state.core.user(header[7:]) if header.startswith("Bearer ") else None
    # Le super-administrateur du core-service a ici les droits de l'administrateur, tout en gardant le drapeau super_admin.
    if user and user.get("role") == "SUPER_ADMIN":
        user = {**user, "role": "ADMIN", "super_admin": True}
    return user


def require_admin(request: Request):
    user = current_user(request)
    if not user:
        raise HTTPException(401, "Authentification requise.")
    if user["role"] != "ADMIN":
        raise HTTPException(403, "Réservé aux administrateurs.")
    return user


def require_super_admin(request: Request):
    user = require_admin(request)
    if not user.get("super_admin"):
        raise HTTPException(403, "Réservé au super-administrateur.")
    return user


def require_depositor(request: Request):
    user = current_user(request)
    if not user:
        raise HTTPException(401, "Authentification requise.")
    if user["role"] not in ("ADMIN", "CHERCHEUR"):
        raise HTTPException(403, "Réservé aux chercheurs et administrateurs.")
    return user


def require_user(request: Request):
    user = current_user(request)
    if not user:
        raise HTTPException(401, "Authentification requise.")
    return user


def load(con, doc_id):
    row = con.execute("SELECT * FROM documents WHERE id=?", (doc_id,)).fetchone()
    if not row:
        raise HTTPException(404, "Document introuvable.")
    return db.decode(row)
