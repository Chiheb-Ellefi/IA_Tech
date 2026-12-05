"""API de consultation. Chaque reponse est filtree selon la visibilite de l'appelant."""
import csv
import io
import re
import time
from collections import Counter
from typing import Annotated

import httpx
from fastapi import APIRouter, Depends, HTTPException, Query, Request
from fastapi.responses import FileResponse, Response
from pydantic import BaseModel, Field

from . import db, search
from .api_common import current_user, load, require_user
from .pipeline import FICHE_RESOURCE
from .textutil import fold, words

router = APIRouter(prefix="/api")
User = Annotated[dict | None, Depends(current_user)]
AuthUser = Annotated[dict, Depends(require_user)]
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
    owner = bool(user and user.get("email") and doc.get("cree_par") == user["email"])
    if not admin and (doc["statut"] != "PUBLIE"
                      or (not owner and search.effective_visibility(doc) not in search.allowed_levels(user, settings))):
        raise HTTPException(404, "Document introuvable.")
    return doc


@router.get("/documents/by-fiche/{fiche_type}/{fiche_id}")
def by_fiche(request: Request, user: User, fiche_type: str, fiche_id: int):
    state = request.app.state
    clause, params = search.visible_clause(user, state.settings)
    with state.database.connect() as con:
        rows = con.execute(
            f"SELECT d.* FROM documents d WHERE d.fiche_type = :ft AND d.fiche_id = :fid AND {clause} ORDER BY d.id DESC",
            params | {"ft": fiche_type, "fid": fiche_id},
        ).fetchall()
    return [search.summary_row(db.decode(r), user, state.settings) for r in rows]


@router.get("/documents/{doc_id}")
def detail(request: Request, user: User, doc_id: int):
    state = request.app.state
    with state.database.connect() as con:
        doc = visible_or_404(con, doc_id, user, state.settings)
        con.execute("UPDATE documents SET consultations=consultations+1 WHERE id=?", (doc_id,))
        annexes = ([dict(r) for r in con.execute(
            "SELECT id, nom_origine, taille FROM annexes WHERE document_id=? ORDER BY id", (doc_id,))]
            if search.can_download(doc, user, state.settings) else [])
    resumes = [{"langue": lang, "origine": "Résumé de l'auteur", "texte": doc[f"resume_{lang}"]}
               for lang in ("fr", "en") if doc[f"resume_{lang}"]]
    if not resumes and doc["resume_auto"]:
        resumes = [{"langue": doc["langue"], "origine": "Résumé automatique (extractif)", "texte": doc["resume_auto"]}]
    full = search.snippets_allowed(doc, user, state.settings)
    return search.summary_row(doc, user, state.settings) | {
        "resumes": resumes, "mots_cles": doc["mots_cles"], "sommaire": doc["sommaire"] if full else [],
        "nb_pages": doc["nb_pages"], "bibtex": bibtex([doc]), "annexes": annexes}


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


@router.get("/documents/{doc_id}/annexes/{annexe_id}")
def download_annexe(request: Request, user: User, doc_id: int, annexe_id: int):
    state = request.app.state
    with state.database.connect() as con:
        downloadable(con, doc_id, user, state.settings)
        row = con.execute("SELECT nom_origine, chemin FROM annexes WHERE id=? AND document_id=?",
                          (annexe_id, doc_id)).fetchone()
        if not row:
            raise HTTPException(404, "Annexe introuvable.")
    return FileResponse(state.settings.files_dir / row["chemin"], filename=row["nom_origine"],
                        content_disposition_type="attachment", headers={"X-Content-Type-Options": "nosniff"})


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


@router.get("/themes/carte")
def thematic_map(request: Request, user: User):
    """Carte thématique interactive (RS-27, §26.6) : regroupements par axe/thème et évolution par année."""
    state = request.app.state
    with state.database.connect() as con:
        docs = search.visible_documents(con, user, state.settings)
        lexicon = search.load_lexicon(con)
    groups = {}
    for d in docs:
        axe_names = [a["nom"] for a in d["axes"] if a.get("valide")] or (
            [e["terme"] for e in lexicon if any(k.lower() == e["terme"].lower() for k in d["mots_cles"])][:1]
        ) or ["Non classé"]
        for name in axe_names:
            bucket = groups.setdefault(name, {"docs": [], "years": Counter(), "keywords": Counter()})
            bucket["docs"].append(d)
            if d.get("annee"):
                bucket["years"][int(d["annee"])] += 1
            for kw in (d["mots_cles"] or d["mots_cles_auto"]):
                bucket["keywords"][kw] += 1
    max_n = max((len(b["docs"]) for b in groups.values()), default=1)
    clusters = []
    for name, b in sorted(groups.items(), key=lambda kv: -len(kv[1]["docs"])):
        count = len(b["docs"])
        clusters.append({
            "nom": name,
            "nombre": count,
            "poids": round(count / max_n, 2),
            "mots_cles": [k for k, _ in b["keywords"].most_common(6)],
            "evolution": [{"annee": y, "nombre": n} for y, n in sorted(b["years"].items())],
            "exemples": [{"id": d["id"], "titre": d["titre"], "annee": d["annee"]} for d in b["docs"][:3]],
        })
    return {"total_documents": len(docs), "clusters": clusters}


class AskBody(BaseModel):
    question: str = Field(min_length=3, max_length=500)


def _ollama_answer(settings, question: str, sources: list[dict]) -> str | None:
    if not settings.ollama_model:
        return None
    context = "\n\n".join(
        f"[Doc #{s['document_id']}{', p. ' + str(s['page']) if s['page'] else ''}] {s['titre']}\n{s['extrait']}"
        for s in sources
    )
    prompt = (
        "Réponds en français uniquement à partir des extraits suivants, de façon concise, "
        "en citant systématiquement tes sources sous la forme [Doc #ID, p. X]. "
        "Si les extraits ne suffisent pas, indique-le clairement.\n\n"
        f"Question : {question}\n\nSources :\n{context}"
    )
    try:
        r = httpx.post(
            f"{settings.ollama_url}/api/generate",
            json={"model": settings.ollama_model, "prompt": prompt, "stream": False},
            timeout=20,
        )
        if r.status_code == 200:
            txt = (r.json().get("response") or "").strip()
            if txt:
                return txt
    except httpx.HTTPError:
        return None
    return None


@router.post("/search/ask")
def ask_corpus(request: Request, user: User, body: AskBody):
    """Questions-réponses sur les documents accessibles, avec citations obligatoires (RS-28, §26.7)."""
    state = request.app.state
    warning = "Réponse générée automatiquement : vérifier dans les sources."
    with state.database.connect() as con:
        res = search.search(con, user, state.settings, body.question, mode=None, size=5, snippets=True)
    sources = []
    for row in res.get("resultats", []):
        ext = row.get("extrait")
        if not ext:
            continue
        text = "".join(seg["t"] for seg in ext.get("segments", [])).strip()
        if not text:
            continue
        sources.append({
            "document_id": row["id"],
            "titre": row["titre"],
            "page": ext.get("page"),
            "source": ext.get("source"),
            "extrait": text,
        })
    if not sources:
        return {
            "reponse": "Aucune source suffisante trouvée dans les documents accessibles pour répondre à cette question.",
            "citations": [],
            "avertissement": warning,
            "mode": "refus",
        }
    llm_answer = _ollama_answer(state.settings, body.question, sources)
    if llm_answer:
        return {"reponse": llm_answer, "citations": sources, "avertissement": warning, "mode": "ollama"}
    bullets = "\n".join(
        f"• {s['titre']} ({'p. ' + str(s['page']) if s['page'] else 'résumé'}) : {s['extrait']}"
        for s in sources[:3]
    )
    return {
        "reponse": f"Synthèse extractive issue des passages les plus pertinents :\n{bullets}",
        "citations": sources,
        "avertissement": warning,
        "mode": "extractif",
    }


class AlerteBody(BaseModel):
    requete: str = Field(min_length=2, max_length=200)
    mode: str | None = None
    frequence: str = "HEBDO"


@router.get("/alertes")
def list_alertes(request: Request, user: AuthUser):
    with request.app.state.database.connect() as con:
        return [dict(r) for r in con.execute(
            "SELECT id, requete, mode, frequence, derniere_execution, cree_le FROM alertes WHERE utilisateur=? ORDER BY id DESC",
            (user["email"],),
        )]


@router.post("/alertes", status_code=201)
def create_alerte(request: Request, user: AuthUser, body: AlerteBody):
    freq = body.frequence.upper() if body.frequence.upper() in ("HEBDO", "QUOTIDIEN") else "HEBDO"
    with request.app.state.database.connect() as con:
        alerte_id = con.execute(
            "INSERT INTO alertes(utilisateur, role, requete, mode, frequence, cree_le) VALUES (?,?,?,?,?,?)",
            (user["email"], user["role"], body.requete.strip(), body.mode or None, freq, db.now()),
        ).lastrowid
    return {"id": alerte_id, "requete": body.requete.strip(), "mode": body.mode, "frequence": freq}


@router.delete("/alertes/{alerte_id}", status_code=204)
def delete_alerte(request: Request, user: AuthUser, alerte_id: int):
    with request.app.state.database.connect() as con:
        deleted = con.execute("DELETE FROM alertes WHERE id=? AND utilisateur=?", (alerte_id, user["email"])).rowcount
    if not deleted:
        raise HTTPException(404, "Alerte introuvable.")
