"""Ingestion asynchrone : extraction (sous-processus), enrichissement, statuts, reprise."""
import json
import logging
import re
import subprocess
import sys
import tempfile
import threading
import time
from collections import Counter
from pathlib import Path

from . import db, enrich, notify, semantic
from .config import PIPELINE_VERSION, ROOT
from .textutil import fold, stem, content_words

log = logging.getLogger("search.pipeline")
MAX_ATTEMPTS = 3
FICHE_RESOURCE = {"publication": "publications", "these": "theses", "master": "masters-soutenus"}


def run_extraction(path, doc_type, timeout):
    with tempfile.TemporaryDirectory() as tmp:
        out = Path(tmp) / "result.json"
        try:
            subprocess.run([sys.executable, "-m", "app.extraction", str(path), str(out), doc_type],
                           cwd=ROOT, timeout=timeout, capture_output=True, check=False)
        except subprocess.TimeoutExpired:
            return {"ok": False, "permanent": False, "message": "Délai d'extraction dépassé."}
        if not out.exists():
            return {"ok": False, "permanent": False, "message": "L'extraction s'est arrêtée (mémoire ?)."}
        return json.loads(out.read_text(encoding="utf-8"))


def fiche_values(core, fiche_type, fiche_id):
    """Titre, annee, auteurs... repris de la fiche existante (pas de double saisie)."""
    if not fiche_type or not fiche_id:
        return {}
    fiche = next((f for f in core.public(FICHE_RESOURCE[fiche_type]) if f.get("id") == fiche_id), None)
    if not fiche:
        return {}
    people = fiche.get("chercheurs") or fiche.get("encadrants") or []
    role = "auteur" if fiche_type == "publication" else "encadrant"
    authors = [{"nom": f"{p.get('prenom', '')} {p.get('nom', '')}".strip(),
                "chercheur_id": p.get("id"), "role": role} for p in people]
    # La liste saisie sur la publication contient aussi les auteurs externes, dans le bon ordre
    typed = [n.strip() for n in re.split(r";|,|\band\b|\bet\b", fiche.get("auteursTexte") or "") if len(n.strip()) > 2]
    if typed and len(typed) >= len(authors):
        authors = [{"nom": n, "role": role,
                    "chercheur_id": next((a["chercheur_id"] for a in enrich.match_authors(n, people)), None)}
                   for n in typed]
    values = {
        "titre": fiche.get("titre") or fiche.get("sujet"),
        "annee": fiche.get("annee") or fiche.get("anneeSoutenance"),
        "doi": fiche.get("doi"), "venue": fiche.get("venue"), "classement": fiche.get("classement"),
        "auteurs": authors,
    }
    return {k: v for k, v in values.items() if v}


def document_frequency(con):
    df, n = Counter(), 0
    for row in con.execute("SELECT titre, resume_fr, resume_en, langue FROM documents WHERE statut='PUBLIE'"):
        text = " ".join(filter(None, row[:3]))
        df.update({stem(w, row["langue"] or "en") for w in content_words(text)})
        n += 1
    return df, n


def process(database, settings, core, doc_id):
    started = time.time()
    with database.connect() as con:
        # Prise en charge atomique du document
        claimed = con.execute("UPDATE documents SET statut='EN_TRAITEMENT', tentatives=tentatives+1, message=NULL"
                              " WHERE id=? AND statut='TELEVERSE'", (doc_id,)).rowcount
        if not claimed:
            return
        doc = db.decode(con.execute("SELECT * FROM documents WHERE id=?", (doc_id,)).fetchone())
        file = con.execute("SELECT chemin FROM fichiers WHERE document_id=? AND courant=1", (doc_id,)).fetchone()
    try:
        resumed = doc.get("etape") == "EXTRACTION" and bool(doc.get("extraction_json"))
        if resumed:
            data = json.loads(doc["extraction_json"])
        else:
            result = run_extraction(settings.files_dir / file["chemin"], doc["type"], settings.extract_timeout)
            if not result["ok"]:
                fail(database, doc_id, result["message"], doc["tentatives"], result["permanent"], started)
                notify.processing_finished(database, settings, doc_id)
                return
            data = result["data"]
            with database.connect() as con:
                db.update(con, doc_id, etape="EXTRACTION", extraction_json=json.dumps(data, ensure_ascii=False))
        store(database, settings, core, doc, data)
        with database.connect() as con:
            msg = "; ".join(data["avertissements"]) or None
            if resumed:
                msg = f"Reprise depuis enrichissement{(' — ' + msg) if msg else ''}"
            db.log(con, "TRAITEMENT", doc_id, duree_ms=int((time.time() - started) * 1000), message=msg)
    except Exception as exc:                                    # erreur temporaire ou imprevue
        log.exception("Traitement du document %s", doc_id)
        fail(database, doc_id, f"{type(exc).__name__}: {exc}", doc["tentatives"], False, started)
    notify.processing_finished(database, settings, doc_id)


def fail(database, doc_id, message, attempts, permanent, started):
    retry = not permanent and attempts < MAX_ATTEMPTS
    with database.connect() as con:
        db.update(con, doc_id, statut="TELEVERSE" if retry else "ECHEC", message=message)
        db.log(con, "TRAITEMENT", doc_id, "NOUVELLE_TENTATIVE" if retry else "ECHEC",
               int((time.time() - started) * 1000), message=message)


def store(database, settings, core, doc, data):
    researchers = core.public("chercheurs")
    with database.connect() as con:
        lexicon = [{"terme": r["terme"], "variantes": json.loads(r["variantes"]), "axe": r["axe"]}
                   for r in con.execute("SELECT * FROM lexique")]
        df, n_docs = document_frequency(con)
    lang = data["langue"]
    body = " ".join(p["texte"] for p in data["passages"] if not p["biblio"])
    abstract = data["resume_fr"] or data["resume_en"]

    extracted = {
        "titre": data["titre"], "annee": data["annee"], "doi": data["doi"], "langue": lang,
        "resume_fr": data["resume_fr"], "resume_en": data["resume_en"],
        "mots_cles": data["mots_cles"], "auteurs": enrich.authors_from(data["auteurs_texte"], data["tete"], researchers),
        "venue": data["venue"],
        "resume_auto": enrich.extractive_summary(data["passages"], lang, title=data["titre"]),
    }
    fiche = fiche_values(core, doc["fiche_type"], doc["fiche_id"])
    gaps = {k: {"fiche": v, "extrait": extracted.get(k)} for k, v in fiche.items()
            if k in ("titre", "annee", "doi") and extracted.get(k) and fold(str(extracted[k])) != fold(str(v))}
    values = {**extracted, **fiche}
    # Les corrections humaines ne sont jamais ecrasees par un retraitement
    values = {k: v for k, v in values.items() if k not in doc["champs_manuels"]}

    title = values.get("titre") or doc["titre"]
    keywords_text = " ".join(data["mots_cles"])
    values.update(
        mots_cles_auto=enrich.auto_keywords(title, f"{abstract or ''} {body}", lang, df, n_docs),
        nb_pages=data["nb_pages"], ocr=int(data["ocr"]), confiance=data["confiance"], ecarts=gaps,
        sommaire=data["sommaire"], statut="A_VERIFIER", etape="TERMINE", extraction_json=None,
        version_pipeline=PIPELINE_VERSION, message="; ".join(data["avertissements"]) or None,
    )
    if "axes" not in doc["champs_manuels"]:
        values["axes"] = enrich.propose_axes(f"{title} {abstract or body[:5000]} {keywords_text}",
                                             core.public("domaines"), lexicon)

    vectors = semantic.encode_passages(settings, [p["texte"] for p in data["passages"]])
    with database.connect() as con:
        db.update(con, doc["id"], **values)
        con.execute("DELETE FROM passages WHERE document_id=?", (doc["id"],))
        con.executemany(
            "INSERT INTO passages(document_id, ordre, section, page_debut, page_fin, texte, biblio, vecteur)"
            " VALUES (?,?,?,?,?,?,?,?)",
            [(doc["id"], i, p["section"], p["page_debut"], p["page_fin"], p["texte"], int(p["biblio"]),
              vectors[i] if vectors else None) for i, p in enumerate(data["passages"])])


class Worker(threading.Thread):
    def __init__(self, database, settings, core):
        super().__init__(daemon=True, name="search-worker")
        self.database, self.settings, self.core = database, settings, core
        self.wake, self.stopping = threading.Event(), False
        self._last_alerts = 0.0

    def run(self):
        with self.database.connect() as con:          # reprise apres un arret brutal
            con.execute("UPDATE documents SET statut='TELEVERSE' WHERE statut='EN_TRAITEMENT'")
        while not self.stopping:
            try:
                with self.database.connect() as con:
                    row = con.execute("SELECT id FROM documents WHERE statut='TELEVERSE' ORDER BY id LIMIT 1").fetchone()
                if row:
                    process(self.database, self.settings, self.core, row["id"])
                    continue
                if time.monotonic() - self._last_alerts >= 3600:
                    notify.run_alerts(self.database, self.settings)
                    self._last_alerts = time.monotonic()
            except Exception:
                log.exception("File de traitement")
            self.wake.wait(2)
            self.wake.clear()
