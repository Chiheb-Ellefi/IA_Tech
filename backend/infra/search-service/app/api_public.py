"""API de consultation. Chaque reponse est filtree selon la visibilite de l'appelant."""
import csv
import io
import re
import time
from collections import Counter
from typing import Annotated

from fastapi import APIRouter, Depends, HTTPException, Query, Request
from fastapi.responses import FileResponse, Response
from pydantic import BaseModel

from . import db, search
from .api_common import current_user, load
from .textutil import fold, words

router = APIRouter(prefix="/api")
User = Annotated[dict | None, Depends(current_user)]
Multi = Annotated[list[str] | None, Query()]


def filters_from(type, annee, axe, langue, auteur, directeur, classement):
    return {"type": type, "annee": annee, "axe": axe, "langue": langue, "auteur": auteur,
            "directeur": directeur, "classement": classement}


@router.get("/search")
def do_search(request: Request, user: User, q: str = "", mode: str | None = None, tri: str = "pertinence",
              page: int = Query(1, ge=1), taille: int = Query(10), synonymes: bool = True,
              type: Multi = None, annee: Multi = None, axe: Multi = None, langue: Multi = None,
              auteur: Multi = None, directeur: Multi = None, classement: Multi = None):
    state = request.app.state
    if taille not in (10, 20, 50):
        taille = 10
    if mode not in (None, "lexical", "semantic", "hybrid"):
        raise HTTPException(400, "Mode inconnu.")
    started = time.perf_counter()
    with state.database.connect() as con:
        result = search.search(con, user, state.settings, q[:500], mode,
                               filters_from(type, annee, axe, langue, auteur, directeur, classement),
                               tri, page, taille, synonymes)
        result["duree_ms"] = int((time.perf_counter() - started) * 1000)
        if q.strip() and page == 1:
            result["requete_id"] = con.execute(
                "INSERT INTO requetes(date, texte, mode, nb_resultats, duree_ms) VALUES (?,?,?,?,?)",
                (db.now(), q[:200], result["mode"], result["total"], result["duree_ms"])).lastrowid
    return result


class Click(BaseModel):
    requete_id: int
    document_id: int


@router.post("/search/click", status_code=204)
def click(request: Request, body: Click):
    with request.app.state.database.connect() as con:
        con.execute("UPDATE requetes SET clic=? WHERE id=? AND clic IS NULL", (body.document_id, body.requete_id))


@router.get("/search/suggest")
def suggest(request: Request, user: User, q: str = ""):
    state = request.app.state
    with state.database.connect() as con:
        return {"suggestions": search.suggest(con, user, state.settings, q[:80]),
                "vouliez_vous_dire": search.correct(q[:80], search.vocabulary(
                    search.visible_documents(con, user, state.settings)))}


def bibtex(docs):
    def clean(value):
        return re.sub(r"[{}\\]", "", str(value))

    entries = []
    kinds = {"ARTICLE": "article", "CONFERENCE": "inproceedings", "CHAPITRE": "incollection",
             "THESE": "phdthesis", "MEMOIRE": "mastersthesis", "RAPPORT": "techreport"}
    for d in docs:
        authors = [a["nom"] for a in d["auteurs"] if a.get("role", "auteur") == "auteur"]
        key = (words(fold(authors[0]))[-1] if authors and words(fold(authors[0])) else "limtic") + str(d["annee"] or "")
        fields = {"title": d["titre"], "author": " and ".join(authors), "year": d["annee"], "doi": d["doi"]}
        if d["venue"]:
            fields["journal" if d["type"] == "ARTICLE" else "booktitle"] = d["venue"]
        body = ",\n".join(f"  {k} = {{{clean(v)}}}" for k, v in fields.items() if v)
        entries.append(f"@{kinds.get(d['type'], 'misc')}{{{key}-{d['id']},\n{body}\n}}")
    return "\n\n".join(entries) + "\n"


@router.get("/search/export")
def export(request: Request, user: User, format: str = "csv", q: str = "", mode: str | None = None,
           type: Multi = None, annee: Multi = None, axe: Multi = None, langue: Multi = None,
           auteur: Multi = None, directeur: Multi = None, classement: Multi = None):
    state = request.app.state
    with state.database.connect() as con:
        docs = search.search(con, user, state.settings, q[:500], mode,
                             filters_from(type, annee, axe, langue, auteur, directeur, classement),
                             size=1000, snippets=False)["resultats"]
    if format == "bibtex":
        return Response(bibtex(docs), media_type="application/x-bibtex",
                        headers={"Content-Disposition": 'attachment; filename="resultats.bib"'})
    out = io.StringIO()
    writer = csv.writer(out, delimiter=";")
    writer.writerow(["titre", "auteurs", "annee", "type", "venue", "doi", "axes"])
    for d in docs:
        row = [d["titre"], ", ".join(a["nom"] for a in d["auteurs"]), d["annee"] or "", d["type"],
               d["venue"] or "", d["doi"] or "", ", ".join(d["axes"])]
        # Neutralise l'injection de formules dans un tableur
        writer.writerow([f"'{v}" if str(v).startswith(("=", "+", "-", "@")) else v for v in row])
    return Response("﻿" + out.getvalue(), media_type="text/csv; charset=utf-8",
                    headers={"Content-Disposition": 'attachment; filename="resultats.csv"'})


def visible_or_404(con, doc_id, user, settings):
    """Un document non autorise repond comme un document inexistant."""
    doc = load(con, doc_id)
    admin = bool(user and user["role"] == "ADMIN")
    if not admin and (doc["statut"] != "PUBLIE"
                      or search.effective_visibility(doc) not in search.allowed_levels(user, settings)):
        raise HTTPException(404, "Document introuvable.")
    return doc


@router.get("/documents/{doc_id}")
def detail(request: Request, user: User, doc_id: int):
    state = request.app.state
    with state.database.connect() as con:
        doc = visible_or_404(con, doc_id, user, state.settings)
        con.execute("UPDATE documents SET consultations=consultations+1 WHERE id=?", (doc_id,))
    resumes = [{"langue": lang, "origine": "Résumé de l'auteur", "texte": doc[f"resume_{lang}"]}
               for lang in ("fr", "en") if doc[f"resume_{lang}"]]
    if not resumes and doc["resume_auto"]:
        resumes = [{"langue": doc["langue"], "origine": "Résumé automatique (extractif)", "texte": doc["resume_auto"]}]
    full = search.snippets_allowed(doc, user, state.settings)
    return search.summary_row(doc, user, state.settings) | {
        "resumes": resumes, "mots_cles": doc["mots_cles"], "sommaire": doc["sommaire"] if full else [],
        "nb_pages": doc["nb_pages"], "bibtex": bibtex([doc])}


@router.get("/documents/{doc_id}/similar")
def similar(request: Request, user: User, doc_id: int):
    state = request.app.state
    with state.database.connect() as con:
        visible_or_404(con, doc_id, user, state.settings)
        return search.similar(con, user, state.settings, doc_id)


def downloadable(con, doc_id, user, settings):
    doc = visible_or_404(con, doc_id, user, settings)
    if not search.can_download(doc, user, settings):
        raise HTTPException(403, "Fichier non diffusable : accès sur demande auprès du laboratoire.")
    return doc


@router.get("/documents/{doc_id}/file-link")
def file_link(request: Request, user: User, doc_id: int):
    state = request.app.state
    with state.database.connect() as con:
        downloadable(con, doc_id, user, state.settings)
    return {"url": state.links.sign(doc_id), "expire_dans": 300}


@router.get("/documents/{doc_id}/file")
def file(request: Request, user: User, doc_id: int, exp: int = 0, sig: str = "", apercu: bool = False):
    state = request.app.state
    with state.database.connect() as con:
        if not (sig and state.links.valid(doc_id, exp, sig)):
            downloadable(con, doc_id, user, state.settings)
        row = con.execute("SELECT chemin FROM fichiers WHERE document_id=? AND courant=1", (doc_id,)).fetchone()
        if not row:
            raise HTTPException(404, "Fichier introuvable.")
        db.log(con, "TELECHARGEMENT", doc_id, utilisateur=user["email"] if user else None)
    return FileResponse(state.settings.files_dir / row["chemin"], media_type="application/pdf",
                        filename=f"document-{doc_id}.pdf",
                        content_disposition_type="inline" if apercu else "attachment",
                        headers={"X-Content-Type-Options": "nosniff"})


@router.get("/themes")
def themes(request: Request, user: User):
    state = request.app.state
    with state.database.connect() as con:
        docs = search.visible_documents(con, user, state.settings)
        lexicon = search.load_lexicon(con)
        recent = lambda items: [search.summary_row(d, user, state.settings)
                                for d in sorted(items, key=lambda d: d["publie_le"] or "", reverse=True)[:3]]
        axes = {}
        for d in docs:
            for a in d["axes"]:
                if a.get("valide"):
                    axes.setdefault(a["nom"], []).append(d)
        names = dict.fromkeys([a.get("nom") for a in state.core.public("domaines")] + list(axes))
        out_axes = [{"nom": name, "nombre": len(axes.get(name, [])), "recents": recent(axes.get(name, [])),
                     "mots_cles": [k for k, _ in Counter(k for d in axes.get(name, []) for k in d["mots_cles"]).most_common(8)]}
                    for name in names if name]
        out_themes = []
        for entry in lexicon:
            groups, _ = search.expand(search.parse_query(f'"{entry["terme"]}"')[0], [entry])
            ids = {d["id"] for d in search.lexical_rank(con, user, state.settings, search.fts_expression(groups, []))}
            if ids:
                found = [d for d in docs if d["id"] in ids]
                out_themes.append({"nom": entry["terme"], "variantes": entry["variantes"], "axe": entry["axe"],
                                   "nombre": len(found), "recents": recent(found)})
    return {"axes": out_axes, "themes": sorted(out_themes, key=lambda t: -t["nombre"])}
