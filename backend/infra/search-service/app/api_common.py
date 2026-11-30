from fastapi import HTTPException, Request

from . import db


def current_user(request: Request):
    header = request.headers.get("authorization", "")
    return request.app.state.core.user(header[7:]) if header.startswith("Bearer ") else None


def require_admin(request: Request):
    user = current_user(request)
    if not user:
        raise HTTPException(401, "Authentification requise.")
    if user["role"] != "ADMIN":
        raise HTTPException(403, "Réservé aux administrateurs.")
    return user


def load(con, doc_id):
    row = con.execute("SELECT * FROM documents WHERE id=?", (doc_id,)).fetchone()
    if not row:
        raise HTTPException(404, "Document introuvable.")
    return db.decode(row)
