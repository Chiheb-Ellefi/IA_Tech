"""Index lexical (FTS5 / BM25), langage de requete, visibilite, facettes, extraits, suggestions.

Regle de confidentialite : TOUTE lecture publique part de visible_clause(), appliquee dans la
requete SQL avant le classement, les facettes, les suggestions et les documents similaires.
"""
import json
import math
import re
from collections import Counter
from datetime import date

from . import db, enrich, semantic
from .textutil import STOPWORDS, WORD, content_words, fold, stem, stem_text, strip_accents, words

PUBLIC_LEVELS = ("PUBLIC", "PUBLIC_RESUME")
EFFECTIVE = ("(CASE WHEN d.embargo_fin IS NOT NULL AND d.embargo_fin <= :today AND d.visibilite_apres IS NOT NULL"
             " THEN d.visibilite_apres ELSE d.visibilite END)")
RRF_K = 60


# ─── Droits ──────────────────────────────────────────────────────────────────
def allowed_levels(user, settings):
    if user and user["role"] == "ADMIN":
        return ("PUBLIC", "PUBLIC_RESUME", "INTERNE", "PRIVE")
    if user and user["role"] in settings.internal_roles:
        return ("PUBLIC", "PUBLIC_RESUME", "INTERNE")
    return PUBLIC_LEVELS


def effective_visibility(doc, today=None):
    today = today or date.today().isoformat()
    if doc["embargo_fin"] and doc["embargo_fin"] <= today and doc["visibilite_apres"]:
        return doc["visibilite_apres"]
    return doc["visibilite"]


def visible_clause(user, settings):
    levels = allowed_levels(user, settings)          # constantes du code, jamais des saisies
    quoted = ",".join(f"'{v}'" for v in levels)
    params = {"today": date.today().isoformat()}
    if user and user.get("email") and "PRIVE" not in levels:
        params["viewer_email"] = user["email"]
        return f"d.statut = 'PUBLIE' AND ({EFFECTIVE} IN ({quoted}) OR d.cree_par = :viewer_email)", params
    return f"d.statut = 'PUBLIE' AND {EFFECTIVE} IN ({quoted})", params


def snippets_allowed(doc, user, settings):
    """« Public – resume seul » : les extraits se limitent au resume (sauf administrateur)."""
    return effective_visibility(doc) != "PUBLIC_RESUME" or bool(user and user["role"] == "ADMIN")


def can_download(doc, user, settings):
    level = effective_visibility(doc)
    if user and user["role"] == "ADMIN":
        return True
    if doc["statut"] != "PUBLIE":
        return False
    if user and user.get("email") and doc.get("cree_par") == user["email"]:
        return True
    return level == "PUBLIC" or (level == "INTERNE" and "INTERNE" in allowed_levels(user, settings))


# ─── Indexation ──────────────────────────────────────────────────────────────
def index_document(con, doc_id):
    doc = db.decode(con.execute("SELECT * FROM documents WHERE id=?", (doc_id,)).fetchone())
    lang = doc["langue"] or "en"
    passages = con.execute("SELECT texte, biblio FROM passages WHERE document_id=? ORDER BY ordre", (doc_id,)).fetchall()

    def both(text):                      # champs courts : peuvent melanger francais et anglais
        return f"{stem_text(text, 'fr')} ᛫ {stem_text(text, 'en')}"

    abstracts = " ".join(filter(None, [doc["resume_fr"], doc["resume_en"]])) or doc["resume_auto"] or ""
    remove_document(con, doc_id)
    con.execute(
        "INSERT INTO doc_fts(rowid, titre, mots_cles, resume, auteurs, texte, biblio) VALUES (?,?,?,?,?,?,?)",
        (doc_id, both(doc["titre"]), both(" ᛫ ".join(doc["mots_cles"])), both(abstracts),
         " ᛫ ".join(f"{fold(a['nom'])} ᛫ {both(a['nom'])}" for a in doc["auteurs"]),
         stem_text(" ".join(p["texte"] for p in passages if not p["biblio"]), lang),
         stem_text(" ".join(p["texte"] for p in passages if p["biblio"]), lang)))


def remove_document(con, doc_id):
    con.execute("DELETE FROM doc_fts WHERE rowid=?", (doc_id,))


# ─── Langage de requete ──────────────────────────────────────────────────────
TOKEN = re.compile(r'(-)?(?:([A-Za-zéÉ]+):)?(?:"([^"]*)"|([^\s"]+))')
FIELDS = {"auteur": "auteur", "annee": "annee", "année": "annee", "type": "type", "axe": "axe", "langue": "langue"}


def parse_query(text):
    """-> (groupes positifs (ET) de termes alternatifs (OU), exclus, filtres de champ)."""
    groups, excluded, filters = [], [], {}
    join_or, negate = False, False
    for m in TOKEN.finditer((text or "")[:500]):
        minus, field, phrase, bare = m.groups()
        raw = phrase if phrase is not None else bare
        if phrase is None and not field and not minus:
            if raw in ("OU", "OR"):
                join_or = bool(groups)
                continue
            if raw in ("SAUF", "NOT"):
                negate = True
                continue
            if raw in ("ET", "AND"):
                continue
        if field and fold(field) in ("auteur", "annee", "type", "axe", "langue"):
            filters.setdefault(FIELDS[fold(field)], []).append(raw)
            continue
        if field:
            raw = f"{field} {raw}"
        prefix = phrase is None and raw.endswith("*")
        toks = words(raw)
        if not toks:
            continue
        term = {"words": toks, "prefix": prefix, "phrase": phrase is not None}
        if minus or negate:
            excluded.append(term)
            negate = False
        elif join_or:
            groups[-1].append(term)
            join_or = False
        else:
            groups.append([term])
    # Les mots vides isoles n'apportent rien a une requete en langage naturel
    useful = [g for g in groups if not all(len(t["words"]) == 1 and not t["phrase"] and not t["prefix"]
                                           and strip_accents(t["words"][0]) in STOPWORDS for t in g)]
    return useful or groups, excluded, filters


def _fts_term(term):
    """Expression FTS5 d'un terme. Tout est cite : aucune injection d'operateur possible."""
    variants = set()
    for lang in ("fr", "en"):
        if term["prefix"]:
            parts = [stem(w, lang) for w in term["words"][:-1]] + [strip_accents(term["words"][-1])]
            variants.add('"' + " ".join(parts) + '" *')
        else:
            variants.add('"' + " ".join(stem(w, lang) for w in term["words"]) + '"')
    variants = sorted(variants)
    return variants[0] if len(variants) == 1 else "(" + " OR ".join(variants) + ")"


def load_lexicon(con):
    return [{"id": r["id"], "terme": r["terme"], "variantes": json.loads(r["variantes"]), "axe": r["axe"]}
            for r in con.execute("SELECT * FROM lexique ORDER BY terme")]


def expand(groups, lexicon):
    """Remplace les expressions connues du lexique par leurs variantes (FR / EN / sigles)."""
    entries = []
    for entry in lexicon:
        forms = [words(v) for v in [entry["terme"], *entry["variantes"]] if words(v)]
        entries.append((entry["terme"], forms))
    flat = [(i, g[0]) for i, g in enumerate(groups) if len(g) == 1 and not g[0]["phrase"] and not g[0]["prefix"]]
    simple = {i: t["words"] for i, t in flat}
    result, used, i = [], [], 0

    def key(ws):
        return [stem(w, "fr") for w in ws if strip_accents(w) not in STOPWORDS]

    while i < len(groups):
        best = None
        for terme, forms in entries:
            for form in forms:
                target, taken, j, collected = key(form), 0, i, []
                while j < len(groups) and j in simple and len(collected) < len(target):
                    collected += key(simple[j])
                    j += 1
                    taken += 1
                phrase_hit = len(groups[i]) == 1 and groups[i][0]["phrase"] and key(groups[i][0]["words"]) == target
                if phrase_hit and (not best or best[0] < 1):
                    best = (1, terme, forms)
                elif target and collected == target and (not best or taken > best[0]):
                    best = (taken, terme, forms)
        if best:
            result.append([{"words": f, "prefix": False, "phrase": True} for f in best[2]])
            used.append(best[1])
            i += best[0]
        else:
            result.append(groups[i])
            i += 1
    return result, used


def fts_expression(groups, excluded):
    parts = []
    for group in groups:
        alts = [_fts_term(t) for t in group]
        parts.append(alts[0] if len(alts) == 1 else "(" + " OR ".join(alts) + ")")
    if not parts:
        return None
    expr = " AND ".join(parts)
    if excluded:
        expr = f"({expr}) NOT ({' OR '.join(_fts_term(t) for t in excluded)})"
    return expr


# ─── Filtres et facettes ─────────────────────────────────────────────────────
FACETS = ("type", "annee", "axe", "langue", "auteur", "directeur", "classement")


def facet_values(doc, name):
    if name == "axe":
        return [a["nom"] for a in doc["axes"] if a.get("valide")]
    if name == "auteur":
        return [a["nom"] for a in doc["auteurs"] if a.get("role", "auteur") == "auteur"]
    if name == "directeur":
        return [a["nom"] for a in doc["auteurs"] if a.get("role") in ("directeur", "encadrant")]
    value = doc.get(name)
    return [str(value)] if value else []


def matches(doc, filters):
    for name, wanted in filters.items():
        values = [fold(v) for v in facet_values(doc, name)]
        targets = [fold(str(w)) for w in wanted]
        partial = name in ("auteur", "axe", "directeur")
        if not any((t in v) if partial else (t == v) for t in targets for v in values):
            return False
    return True


# ─── Extraits surlignes ──────────────────────────────────────────────────────
def query_matcher(groups):
    exact, prefixes = set(), []
    for term in (t for g in groups for t in g):
        for i, w in enumerate(term["words"]):
            if term["prefix"] and i == len(term["words"]) - 1:
                prefixes.append(strip_accents(w))
            elif len(term["words"]) == 1 or strip_accents(w) not in STOPWORDS:
                exact.update((stem(w, "fr"), stem(w, "en")))

    def match(word):
        w = word.lower()
        s = {stem(w, "fr"), stem(w, "en")} & exact
        if s:
            return next(iter(s))
        return next((p for p in prefixes if strip_accents(w).startswith(p)), None)

    return match


def highlight(text, match, width=300):
    """Segments [{t, m}] (pas de HTML : l'affichage reste sans injection) et mots trouves."""
    hits = [(m.start(), m.end(), match(m.group())) for m in WORD.finditer(text)]
    hits = [h for h in hits if h[2]]
    start = 0
    if hits:
        def density(h):
            return len({k for s, _, k in hits if h[0] <= s < h[0] + width})
        start = max(0, max(hits, key=density)[0] - 60)
    if start:
        start = text.find(" ", start) + 1
    end = min(len(text), start + width)
    if end < len(text):
        end = text.rfind(" ", start, end) if " " in text[start:end] else end
    segments, pos = [], start
    for s, e, _ in hits:
        if s >= start and e <= end:
            if s > pos:
                segments.append({"t": text[pos:s], "m": False})
            segments.append({"t": text[s:e], "m": True})
            pos = e
    segments.append({"t": text[pos:end] + ("…" if end < len(text) else ""), "m": False})
    if start:
        segments.insert(0, {"t": "…", "m": False})
    return segments, sorted({text[s:e].lower() for s, e, _ in hits})


def best_snippet(con, doc, match, full_text, passage_id=None):
    abstract = doc["resume_fr"] or doc["resume_en"] or doc["resume_auto"] or ""
    if full_text:
        rows = con.execute("SELECT * FROM passages WHERE document_id=? AND biblio=0 ORDER BY ordre", (doc["id"],)).fetchall()
        chosen = next((r for r in rows if r["id"] == passage_id), None)
        if chosen is None:
            scored = []
            for r in rows:
                found = [match(w) for w in WORD.findall(r["texte"])]
                found = [f for f in found if f]
                if found:
                    scored.append((len(set(found)), len(found), -r["ordre"], r))
            chosen = max(scored, key=lambda x: x[:3])[3] if scored else None
        if chosen:
            segments, found = highlight(chosen["texte"], match)
            return {"segments": segments, "page": chosen["page_debut"], "section": chosen["section"] or None,
                    "source": "texte"}, found
    segments, found = highlight(abstract, match)
    return {"segments": segments, "page": None, "section": None, "source": "resume"}, found


def summary_row(doc, user, settings):
    return {k: doc[k] for k in ("id", "type", "titre", "annee", "langue", "venue", "classement", "doi")} | {
        "auteurs": doc["auteurs"], "axes": [a["nom"] for a in doc["axes"] if a.get("valide")],
        "visibilite": effective_visibility(doc), "telechargeable": can_download(doc, user, settings),
        "fiche_type": doc["fiche_type"], "fiche_id": doc["fiche_id"],
    }


# ─── Recherche ───────────────────────────────────────────────────────────────
def visible_documents(con, user, settings):
    clause, params = visible_clause(user, settings)
    return [db.decode(r) for r in con.execute(f"SELECT d.* FROM documents d WHERE {clause}", params)]


def lexical_rank(con, user, settings, expression):
    clause, params = visible_clause(user, settings)
    weights = ",".join(str(float(w)) for w in settings.weights)
    sql = (f"SELECT d.*, -bm25(doc_fts, {weights}) AS score FROM doc_fts JOIN documents d ON d.id = doc_fts.rowid"
           f" WHERE doc_fts MATCH :q AND {clause} ORDER BY score DESC")
    return [db.decode(r) for r in con.execute(sql, params | {"q": expression})]


def vocabulary(documents):
    """Mots issus des SEULS documents autorises (pas de fuite par les suggestions)."""
    vocab = Counter()
    for d in documents:
        vocab.update(content_words(" ".join([d["titre"], " ".join(d["mots_cles"]), d["resume_fr"] or "",
                                             d["resume_en"] or "", " ".join(a["nom"] for a in d["auteurs"])])))
    return vocab


def edit_distance(a, b, limit=2):
    if abs(len(a) - len(b)) > limit:
        return limit + 1
    previous2, previous = None, list(range(len(b) + 1))
    for i, ca in enumerate(a, 1):
        current = [i]
        for j, cb in enumerate(b, 1):
            cost = min(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + (ca != cb))
            if previous2 and i > 1 and j > 1 and ca == b[j - 2] and a[i - 2] == cb:
                cost = min(cost, previous2[j - 2] + 1)          # inversion de deux lettres
            current.append(cost)
        previous2, previous = previous, current
    return previous[-1]


def correct(query, vocab):
    """« Vouliez-vous dire… » : tolerance d'une ou deux lettres."""
    folded = {}
    for w, n in vocab.items():
        key = strip_accents(w)
        if n > folded.get(key, ("", 0))[1]:
            folded[key] = (w, n)
    changed = False

    def fix(m):
        nonlocal changed
        word = m.group()
        key = strip_accents(word.lower())
        if len(key) < 4 or key in folded or key in STOPWORDS or word in ("SAUF",):
            return word
        limit = 1 if len(key) < 6 else 2
        options = [(edit_distance(key, k, limit), -n, w) for k, (w, n) in folded.items()]
        options = [o for o in options if o[0] <= limit]
        if not options:
            return word
        changed = True
        return min(options)[2]

    result = re.sub(r"(?<![:\w])[^\W\d_]+(?![\w:*])", fix, query)
    return result if changed else None


def search(con, user, settings, q="", mode=None, filters=None, sort="pertinence", page=1, size=10,
           synonyms=True, snippets=True, correction=True):
    filters = {k: list(v) for k, v in (filters or {}).items() if v}
    groups, excluded, field_filters = parse_query(q)
    for name, values in field_filters.items():
        filters.setdefault(name, []).extend(values)
    used_synonyms = []
    if synonyms and groups:
        groups, used_synonyms = expand(groups, load_lexicon(con))
    semantic_ok = semantic.available(settings)
    mode = mode or ("hybrid" if semantic_ok else "lexical")
    if mode != "lexical" and not semantic_ok:
        mode = "lexical"

    expression = fts_expression(groups, excluded)
    passage_hint, contributions = {}, {}
    if expression is None:                       # pas de mots : exploration par filtres
        ranked = sorted(visible_documents(con, user, settings), key=lambda d: d["publie_le"] or "", reverse=True)
        if excluded:
            ranked = []
        for d in ranked:
            d["score"] = 0.0
    else:
        lexical = lexical_rank(con, user, settings, expression) if mode != "semantic" else []
        ranked = lexical
        for i, d in enumerate(lexical):
            contributions[d["id"]] = {"lexical": round(d["score"], 3), "rang_lexical": i + 1}
        if mode != "lexical":
            documents = {d["id"]: d for d in visible_documents(con, user, settings)}
            plain = " ".join(w for g in parse_query(q)[0] for w in g[0]["words"])
            # En resume seul, un passage semantique ne doit jamais etre affiche (voir best_snippet)
            sem = semantic.rank(settings, con, plain, set(documents))
            order = sorted(sem, key=lambda i: -sem[i][0])
            for i, doc_id in enumerate(order):
                contributions.setdefault(doc_id, {}).update(semantique=round(sem[doc_id][0], 3), rang_semantique=i + 1)
                passage_hint[doc_id] = sem[doc_id][1]
            if excluded and order:               # SAUF reste applique en mode semantique
                clause, params = visible_clause(user, settings)
                banned = " OR ".join(_fts_term(t) for t in excluded)
                bad = {r[0] for r in con.execute("SELECT rowid FROM doc_fts WHERE doc_fts MATCH ?", (banned,))}
                order = [i for i in order if i not in bad]
            fused = Counter()
            rrf_k = getattr(settings, "rrf_k", RRF_K)
            for ids in ([d["id"] for d in lexical], order):
                for rank_, doc_id in enumerate(ids, 1):
                    fused[doc_id] += 1 / (rrf_k + rank_)
            ranked = []
            for doc_id, score in fused.most_common():
                ranked.append(documents[doc_id] | {"score": score})

    did_you_mean = corrected = None
    if not ranked and expression is not None and correction:
        did_you_mean = correct(q, vocabulary(visible_documents(con, user, settings)))
        if did_you_mean:
            retry = search(con, user, settings, did_you_mean, mode, filters, sort, page, size, synonyms,
                           snippets, correction=False)
            if retry["total"]:
                return retry | {"requete": q, "corrigee": did_you_mean}

    if ranked and expression is not None and semantic.rerank_available(settings):
        top_docs = ranked[:50]
        plain_q = " ".join(w for g in parse_query(q)[0] for w in g[0]["words"]) or q
        candidates = [(d["id"], f"{d['titre']} {d['resume_fr'] or d['resume_en'] or d['resume_auto'] or ''}") for d in top_docs]
        reranked = semantic.rerank(settings, plain_q, candidates)
        if reranked:
            for d in top_docs:
                if d["id"] in reranked:
                    d["score"] = reranked[d["id"]]
                    contributions.setdefault(d["id"], {})["reclassement"] = round(reranked[d["id"]], 3)
            ranked = sorted(top_docs, key=lambda d: -d["score"]) + ranked[50:]

    recency_bonus = float(getattr(settings, "recency_bonus", 0.0) or 0.0)
    if ranked and expression is not None and recency_bonus > 0 and sort == "pertinence":
        current_year = date.today().year
        for d in ranked:
            if d.get("annee"):
                decay = max(0.0, 1.0 - max(0, current_year - int(d["annee"])) / 10.0)
                bonus = recency_bonus * decay
                d["score"] += bonus
                contributions.setdefault(d["id"], {})["recence"] = round(bonus, 3)
        ranked.sort(key=lambda d: -d["score"])

    facets = {}
    for name in FACETS:                       # chaque facette ignore son propre filtre
        others = {k: v for k, v in filters.items() if k != name}
        counts = Counter(v for d in ranked if matches(d, others) for v in set(facet_values(d, name)))
        facets[name] = [{"valeur": v, "nombre": n} for v, n in sorted(counts.items(), key=lambda x: (-x[1], x[0]))[:30]]
    results = [d for d in ranked if matches(d, filters)]
    if sort == "annee":
        results.sort(key=lambda d: (-(d["annee"] or 0), -d["score"]))
    elif sort == "titre":
        results.sort(key=lambda d: fold(d["titre"]))

    total = len(results)
    match = query_matcher(groups)
    items = []
    for d in results[(page - 1) * size: page * size]:
        item = summary_row(d, user, settings) | {"score": round(d["score"], 4)}
        if snippets:
            full = snippets_allowed(d, user, settings)
            item["extrait"], found = best_snippet(con, d, match, full, passage_hint.get(d["id"]))
            in_title = highlight(d["titre"], match)[1]
            in_keywords = highlight(" , ".join(d["mots_cles"]), match)[1]
            item["pourquoi"] = {"termes": sorted(set(found) | set(in_title) | set(in_keywords)),
                                "dans_titre": bool(in_title), "dans_mots_cles": bool(in_keywords),
                                "themes": item["axes"], "scores": contributions.get(d["id"], {})}
        items.append(item)
    return {"requete": q, "corrigee": corrected, "vouliez_vous_dire": did_you_mean if not total else None,
            "synonymes": used_synonyms, "mode": mode, "modes_disponibles":
                ["lexical", "semantic", "hybrid"] if semantic_ok else ["lexical"],
            "total": total, "page": page, "taille": size, "facettes": facets, "resultats": items}


def suggest(con, user, settings, q, limit=8):
    needle = fold(q).strip()
    if len(needle) < 2:
        return []
    seen, out = set(), []
    docs = visible_documents(con, user, settings)
    candidates = [("titre", d["titre"]) for d in docs]
    candidates += [("auteur", a["nom"]) for d in docs for a in d["auteurs"]]
    candidates += [("mot-clé", k) for d in docs for k in d["mots_cles"]]
    candidates += [("thème", e["terme"]) for e in load_lexicon(con)]
    candidates.sort(key=lambda c: (not fold(c[1]).startswith(needle), len(c[1])))
    for kind, text in candidates:
        f = fold(text)
        if f not in seen and re.search(r"\b" + re.escape(needle), f):
            seen.add(f)
            out.append({"texte": text, "type": kind})
        if len(out) == limit:
            break
    return out


def similar(con, user, settings, doc_id, limit=5):
    docs = visible_documents(con, user, settings)

    def text(d):
        return " ".join([d["titre"], d["titre"], d["resume_fr"] or "", d["resume_en"] or d["resume_auto"] or "",
                         " ".join(d["mots_cles"] or d["mots_cles_auto"])])

    vectors = {d["id"]: enrich.vector(text(d)) for d in docs}
    if doc_id not in vectors:
        return []
    df = Counter(k for v in vectors.values() for k in v)
    idf = {k: math.log((len(docs) + 1) / n) for k, n in df.items()}
    scored = [(enrich.cosine(vectors[doc_id], vectors[d["id"]], idf), d) for d in docs if d["id"] != doc_id]
    return [summary_row(d, user, settings) | {"score": round(s, 3)}
            for s, d in sorted(scored, key=lambda x: -x[0])[:limit] if s > 0.05]
