"""Back-office : depot, verification, publication, lexique, index, statistiques."""
import csv
import hashlib
import io
import json
import shlex
import subprocess
import uuid
from datetime import date
from typing import Annotated, Literal

from fastapi import APIRouter, Depends, File, Form, HTTPException, Request, UploadFile
from pydantic import BaseModel, Field

from . import db, office, search
from .api_common import load, require_admin
from .pipeline import FICHE_RESOURCE
from .textutil import fold, words

router = APIRouter(prefix="/api")
Admin = Annotated[dict, Depends(require_admin)]
Visibility = Literal["PUBLIC", "PUBLIC_RESUME", "INTERNE", "PRIVE"]
DocType = Literal["ARTICLE", "CONFERENCE", "CHAPITRE", "THESE", "MEMOIRE", "RAPPORT"]


def antivirus(settings, path):
    if not settings.antivirus_cmd:
        return "NON_ANALYSE"
    try:
        code = subprocess.run([*shlex.split(settings.antivirus_cmd), str(path)], capture_output=True,
                              timeout=120).returncode
    except (OSError, subprocess.TimeoutExpired):
        raise HTTPException(503, "Analyse antivirus indisponible : fichier refusé.")
    # Convention ClamAV : 1 = virus trouvé, tout autre code non nul = l'analyse a échoué.
    if code == 1:
        raise HTTPException(400, "Fichier rejeté par l'antivirus.")
    if code != 0:
        raise HTTPException(503, "Analyse antivirus indisponible : fichier refusé.")
    return "SAIN"


def receive(settings, upload: UploadFile):
    """Controle le type reel et la taille, calcule l'empreinte, stocke hors racine web.

    Un DOCX est analyse puis converti en PDF ; l'empreinte reste celle du fichier recu (doublons)."""
    stem = uuid.uuid4().hex
    word = (upload.filename or "").lower().endswith(".docx")
    path = settings.files_dir / f"{stem}.pdf"
    incoming = settings.files_dir / f"{stem}.docx" if word else path
    digest, size, limit = hashlib.sha256(), 0, settings.max_file_mb * 1024 * 1024
    try:
        with open(incoming, "wb") as out:
            while chunk := upload.file.read(1024 * 1024):
                if size == 0 and not word and b"%PDF-" not in chunk[:1024]:
                    raise HTTPException(400, "Format non accepté : le fichier n'est pas un PDF (ni un .docx).")
                size += len(chunk)
                if size > limit:
                    raise HTTPException(413, f"Fichier trop lourd (maximum {settings.max_file_mb} Mo).")
                digest.update(chunk)
                out.write(chunk)
        if size == 0:
            raise HTTPException(400, "Fichier vide.")
        if word and not office.is_docx(incoming):
            raise HTTPException(400, "Format non accepté : le fichier n'est pas un DOCX valide.")
        scan = antivirus(settings, incoming)
        if word:
            office.to_pdf(settings.office_cmd, incoming, path)
            size = path.stat().st_size
    except Exception:
        path.unlink(missing_ok=True)
        raise
    finally:
        if word:
            incoming.unlink(missing_ok=True)
    return path.name, digest.hexdigest(), size, scan


def add_file(con, doc_id, version, stored, original, user):
    name, sha, size, scan = stored
    con.execute("UPDATE fichiers SET courant=0 WHERE document_id=?", (doc_id,))
    con.execute("INSERT INTO fichiers(document_id, version, chemin, nom_origine, sha256, taille, antivirus,"
                " televerse_le, televerse_par) VALUES (?,?,?,?,?,?,?,?,?)",
                (doc_id, version, name, original, sha, size, scan, db.now(), user["email"]))


def duplicate_of(con, sha):
    row = con.execute("SELECT f.document_id FROM fichiers f WHERE f.sha256=?", (sha,)).fetchone()
    return row[0] if row else None


@router.post("/documents", status_code=201)
def upload(request: Request, user: Admin, files: list[UploadFile] = File(...), type: DocType = Form("ARTICLE"),
           fiche_type: str | None = Form(None), fiche_id: int | None = Form(None)):
    state = request.app.state
    if len(files) > 20:
        raise HTTPException(400, "20 fichiers au plus par lot.")
    if fiche_type and (fiche_type not in FICHE_RESOURCE or len(files) > 1):
        raise HTTPException(400, "Rattachement invalide (un seul fichier par fiche).")
    results = []
    for item in files:
        try:
            stored = receive(state.settings, item)
        except HTTPException as exc:
            results.append({"fichier": item.filename, "erreur": exc.detail})
            continue
        with state.database.connect() as con:
            existing = duplicate_of(con, stored[1])
            if existing:
                (state.settings.files_dir / stored[0]).unlink(missing_ok=True)
                results.append({"fichier": item.filename, "erreur": f"Doublon : identique au document n° {existing}."})
                continue
            doc_id = con.execute(
                "INSERT INTO documents(type, titre, fiche_type, fiche_id, cree_par, cree_le) VALUES (?,?,?,?,?,?)",
                (type, (item.filename or "document")[:300], fiche_type or None, fiche_id if fiche_type else None,
                 user["email"], db.now())).lastrowid
            add_file(con, doc_id, 1, stored, item.filename, user)
            db.log(con, "DEPOT", doc_id, utilisateur=user["email"], message=item.filename)
        results.append({"fichier": item.filename, "id": doc_id})
    state.worker.wake.set()
    return {"resultats": results}


@router.post("/documents/{doc_id}/versions", status_code=201)
def new_version(request: Request, user: Admin, doc_id: int, file: UploadFile = File(...)):
    state = request.app.state
    with state.database.connect() as con:
        if load(con, doc_id)["statut"] == "EN_TRAITEMENT":
            raise HTTPException(409, "Traitement en cours.")
    stored = receive(state.settings, file)
    with state.database.connect() as con:
        if duplicate_of(con, stored[1]):
            (state.settings.files_dir / stored[0]).unlink(missing_ok=True)
            raise HTTPException(409, "Ce fichier a déjà été déposé.")
        version = con.execute("SELECT MAX(version) FROM fichiers WHERE document_id=?", (doc_id,)).fetchone()[0] + 1
        add_file(con, doc_id, version, stored, file.filename, user)
        search.remove_document(con, doc_id)             # seule la version courante est indexee
        db.update(con, doc_id, statut="TELEVERSE", tentatives=0, attestation=0, attestation_le=None,
                  visibilite="PRIVE", visibilite_apres=None, embargo_fin=None)
        db.log(con, "NOUVELLE_VERSION", doc_id, utilisateur=user["email"], message=f"version {version}")
    state.worker.wake.set()
    return {"id": doc_id, "version": version}


@router.get("/admin/documents")
def list_documents(request: Request, user: Admin, statut: str | None = None, type: str | None = None):
    with request.app.state.database.connect() as con:
        docs = [db.decode(r) for r in con.execute("SELECT * FROM documents ORDER BY id DESC")]
    keys = ("id", "titre", "type", "annee", "statut", "visibilite", "message", "cree_par", "cree_le")
    return [{k: d[k] for k in keys} for d in docs
            if (not statut or d["statut"] == statut) and (not type or d["type"] == type)]


@router.get("/admin/documents/{doc_id}")
def admin_detail(request: Request, user: Admin, doc_id: int):
    state = request.app.state
    with state.database.connect() as con:
        doc = load(con, doc_id)
        doc["versions"] = [dict(r) for r in con.execute(
            "SELECT version, nom_origine, sha256, taille, courant, antivirus, televerse_le FROM fichiers"
            " WHERE document_id=? ORDER BY version DESC", (doc_id,))]
        doc["journal"] = [dict(r) for r in con.execute(
            "SELECT date, action, statut, duree_ms, message FROM journal WHERE document_id=? ORDER BY id DESC LIMIT 20",
            (doc_id,))]
        title = " ".join(words(fold(doc["titre"])))
        doc["doublons_possibles"] = [
            {"id": r["id"], "titre": r["titre"]}
            for r in con.execute("SELECT id, titre, doi FROM documents WHERE id<>?", (doc_id,))
            if (doc["doi"] and r["doi"] == doc["doi"]) or (title and " ".join(words(fold(r["titre"]))) == title)]
    doc["apercu_url"] = state.links.sign(doc_id, ttl=1800) + "&apercu=true"
    doc["axes_disponibles"] = [a.get("nom") for a in state.core.public("domaines")]
    return doc


@router.get("/admin/fiches/{fiche_type}")
def fiches(request: Request, user: Admin, fiche_type: str):
    if fiche_type not in FICHE_RESOURCE:
        raise HTTPException(404, "Type de fiche inconnu.")
    return [{"id": f.get("id"), "libelle": (f.get("titre") or f.get("sujet") or "")[:150]}
            for f in request.app.state.core.public(FICHE_RESOURCE[fiche_type])]


class Author(BaseModel):
    nom: str = Field(min_length=1, max_length=150)
    chercheur_id: int | None = None
    role: Literal["auteur", "directeur", "encadrant"] = "auteur"


class Axis(BaseModel):
    nom: str
    score: float = 0
    valide: bool = False


class Patch(BaseModel):
    titre: str | None = Field(None, min_length=1, max_length=500)
    type: DocType | None = None
    auteurs: list[Author] | None = None
    annee: int | None = Field(None, ge=1950, le=2100)
    langue: Literal["fr", "en", "ar"] | None = None
    doi: str | None = None
    venue: str | None = None
    classement: str | None = None
    resume_fr: str | None = None
    resume_en: str | None = None
    mots_cles: list[str] | None = None
    axes: list[Axis] | None = None
    visibilite: Visibility | None = None
    embargo_fin: date | None = None
    visibilite_apres: Visibility | None = None
    attestation: bool | None = None
    fiche_type: Literal["publication", "these", "master"] | None = None
    fiche_id: int | None = None


NOT_NULL = ("titre", "type", "auteurs", "mots_cles", "axes", "visibilite", "attestation")
TRACKED = ("titre", "annee", "doi", "langue", "resume_fr", "resume_en", "mots_cles", "auteurs", "axes", "venue", "classement")


def check_rights(doc):
    """Sans attestation de droits, pas de diffusion publique du fichier (cahier 23.3)."""
    if not doc["attestation"] and "PUBLIC" in (doc["visibilite"], doc["visibilite_apres"]):
        raise HTTPException(400, "Cochez l'attestation « J'ai le droit de diffuser ce fichier » "
                                 "ou choisissez « Public – résumé seul » ou « Interne ».")


@router.patch("/documents/{doc_id}")
def patch(request: Request, user: Admin, doc_id: int, body: Patch):
    values = body.model_dump(exclude_unset=True, mode="json")
    values = {k: v for k, v in values.items() if not (v is None and k in NOT_NULL)}
    with request.app.state.database.connect() as con:
        doc = load(con, doc_id)
        if doc["statut"] == "EN_TRAITEMENT":
            raise HTTPException(409, "Traitement en cours.")
        if "attestation" in values:
            values["attestation"] = int(values["attestation"])
            values["attestation_le"] = (doc["attestation_le"] or db.now()) if values["attestation"] else None
        changed = {k for k in values if k in TRACKED and values[k] != doc[k]}
        check_rights(doc | values)
        if changed:
            values["champs_manuels"] = sorted(set(doc["champs_manuels"]) | changed)
        db.update(con, doc_id, **values)
        if doc["statut"] == "PUBLIE":
            search.index_document(con, doc_id)
        db.log(con, "MODIFICATION", doc_id, utilisateur=user["email"], message=", ".join(sorted(values)))
    return {"id": doc_id}


@router.post("/documents/{doc_id}/publish")
def publish(request: Request, user: Admin, doc_id: int):
    with request.app.state.database.connect() as con:
        doc = load(con, doc_id)
        if doc["statut"] not in ("A_VERIFIER", "RETIRE", "PUBLIE"):
            raise HTTPException(409, f"Publication impossible au statut {doc['statut']}.")
        if not con.execute("SELECT 1 FROM passages WHERE document_id=? LIMIT 1", (doc_id,)).fetchone():
            raise HTTPException(409, "Aucun texte extrait : relancez le traitement.")
        check_rights(doc)
        db.update(con, doc_id, statut="PUBLIE", publie_le=db.now())
        search.index_document(con, doc_id)
        db.log(con, "PUBLICATION", doc_id, utilisateur=user["email"], message=doc["visibilite"])
    return {"id": doc_id, "statut": "PUBLIE"}


@router.post("/documents/{doc_id}/reprocess")
def reprocess(request: Request, user: Admin, doc_id: int):
    state = request.app.state
    with state.database.connect() as con:
        if load(con, doc_id)["statut"] == "EN_TRAITEMENT":
            raise HTTPException(409, "Traitement déjà en cours.")
        search.remove_document(con, doc_id)
        db.update(con, doc_id, statut="TELEVERSE", tentatives=0, message=None)
        db.log(con, "RELANCE", doc_id, utilisateur=user["email"])
    state.worker.wake.set()
    return {"id": doc_id, "statut": "TELEVERSE"}


@router.delete("/documents/{doc_id}")
def withdraw(request: Request, user: Admin, doc_id: int):
    with request.app.state.database.connect() as con:
        if load(con, doc_id)["statut"] == "EN_TRAITEMENT":
            raise HTTPException(409, "Traitement en cours.")
        search.remove_document(con, doc_id)             # effet immediat
        db.update(con, doc_id, statut="RETIRE")
        db.log(con, "RETRAIT", doc_id, utilisateur=user["email"])
    return {"id": doc_id, "statut": "RETIRE"}


# ─── Lexique thematique ──────────────────────────────────────────────────────
class Term(BaseModel):
    terme: str = Field(min_length=2, max_length=100)
    variantes: list[str] = []
    axe: str | None = None


def upsert(con, term: Term):
    con.execute("INSERT INTO lexique(terme, variantes, axe) VALUES (?,?,?) ON CONFLICT(terme)"
                " DO UPDATE SET variantes=excluded.variantes, axe=excluded.axe",
                (term.terme.strip(), json.dumps([v.strip() for v in term.variantes if v.strip()], ensure_ascii=False),
                 term.axe or None))


@router.get("/admin/lexique")
def lexicon(request: Request, user: Admin):
    with request.app.state.database.connect() as con:
        return search.load_lexicon(con)


@router.post("/admin/lexique", status_code=201)
def save_term(request: Request, user: Admin, term: Term):
    with request.app.state.database.connect() as con:
        upsert(con, term)
    return {"ok": True}


@router.delete("/admin/lexique/{term_id}", status_code=204)
def delete_term(request: Request, user: Admin, term_id: int):
    with request.app.state.database.connect() as con:
        con.execute("DELETE FROM lexique WHERE id=?", (term_id,))


@router.post("/admin/lexique/import")
def import_terms(request: Request, user: Admin, file: UploadFile = File(...)):
    """CSV « terme;variante1|variante2;axe »."""
    text = file.file.read(1_000_000).decode("utf-8-sig", errors="replace")
    count = 0
    with request.app.state.database.connect() as con:
        for row in csv.reader(io.StringIO(text), delimiter=";"):
            if not row or len(row[0].strip()) < 2 or row[0].strip().lower() == "terme":
                continue
            upsert(con, Term(terme=row[0][:100], variantes=row[1].split("|") if len(row) > 1 else [],
                             axe=row[2].strip() if len(row) > 2 else None))
            count += 1
    return {"importes": count}


@router.post("/admin/lexique/depuis-publications")
def from_publications(request: Request, user: Admin):
    """Amorce le lexique avec les mots-cles des publications deja saisies (cahier 25.5)."""
    state = request.app.state
    created = 0
    with state.database.connect() as con:
        known = {fold(v) for e in search.load_lexicon(con) for v in [e["terme"], *e["variantes"]]}
        for pub in state.core.public("publications"):
            for kw in (pub.get("motsCles") or "").replace(";", ",").split(","):
                kw = kw.strip()
                if 2 < len(kw) <= 100 and fold(kw) not in known:
                    upsert(con, Term(terme=kw, axe=(pub.get("domaine") or {}).get("nom")))
                    known.add(fold(kw))
                    created += 1
    return {"crees": created}


# ─── Index et statistiques ───────────────────────────────────────────────────
@router.get("/admin/index/status")
def index_status(request: Request, user: Admin):
    with request.app.state.database.connect() as con:
        return {
            "documents_indexes": con.execute("SELECT COUNT(*) FROM doc_fts").fetchone()[0],
            "passages": con.execute("SELECT COUNT(*) FROM passages").fetchone()[0],
            "par_statut": dict(con.execute("SELECT statut, COUNT(*) FROM documents GROUP BY statut").fetchall()),
        }


@router.post("/admin/index/rebuild")
def rebuild(request: Request, user: Admin):
    with request.app.state.database.connect() as con:
        con.execute("DELETE FROM doc_fts")
        ids = [r[0] for r in con.execute("SELECT id FROM documents WHERE statut='PUBLIE'")]
        for doc_id in ids:
            search.index_document(con, doc_id)
        db.log(con, "REINDEXATION", utilisateur=user["email"], message=f"{len(ids)} documents")
    return {"documents_indexes": len(ids)}


@router.get("/admin/search/stats")
def stats(request: Request, user: Admin):
    with request.app.state.database.connect() as con:
        def rows(sql):
            return [dict(r) for r in con.execute(sql)]

        docs = [db.decode(r) for r in con.execute("SELECT * FROM documents WHERE statut='PUBLIE'")]
        total, avg, clicked = con.execute(
            "SELECT COUNT(*), AVG(duree_ms), COUNT(clic) FROM requetes").fetchone()
        return {
            "requetes": total, "temps_moyen_ms": round(avg or 0), "taux_clic": round(clicked / total, 2) if total else 0,
            "frequentes": rows("SELECT lower(texte) texte, COUNT(*) nombre FROM requetes GROUP BY lower(texte) ORDER BY nombre DESC LIMIT 10"),
            "sans_resultat": rows("SELECT lower(texte) texte, COUNT(*) nombre FROM requetes WHERE nb_resultats=0 GROUP BY lower(texte) ORDER BY nombre DESC LIMIT 10"),
            "modes": rows("SELECT mode, COUNT(*) nombre FROM requetes GROUP BY mode"),
            "plus_consultes": rows("SELECT id, titre, consultations FROM documents WHERE consultations>0 ORDER BY consultations DESC LIMIT 10"),
            "couverture": {
                "publies": len(docs),
                "avec_resume": sum(1 for d in docs if d["resume_fr"] or d["resume_en"] or d["resume_auto"]),
                "avec_mots_cles": sum(1 for d in docs if d["mots_cles"]),
                "avec_axes": sum(1 for d in docs if any(a.get("valide") for a in d["axes"])),
                "echecs": con.execute("SELECT COUNT(*) FROM documents WHERE statut='ECHEC'").fetchone()[0],
            },
        }
