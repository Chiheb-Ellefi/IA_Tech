#!/usr/bin/env python3
"""
Extracts the data tables of the LIMTIC "Rapport d'activité 2025" (.docx) into clean CSV files
that the Spring back-office can import (Admin > Import).

Usage:
    pip install python-docx
    python extract_rapport_2025.py "rapport_activite_2025_v01032026.docx" out/

WHY THIS IS NOT A TRIVIAL TABLE READ
  The report was typed by hand. Every page break cuts a record into *fragments* that end up in
  separate Word tables (e.g. one thesis = 3 tables). We therefore read the document in order, keep
  track of the current section from the headings, and glue the fragments of one record together.
  A record starts on the row that has its "key" cell (CIN for people, year for everything else).

PRIVACY
  The output contains national ID numbers (CIN). The cahier des charges forbids real personal data
  in the public repository: keep `out/` OUT of git (it is listed in .gitignore).

The script prints a self-check against the totals written in the report itself and against the
expected values of the cahier des charges (Annexe E).
"""
import csv
import json
import re
import sys
import unicodedata
from pathlib import Path

import docx
from docx.table import Table
from docx.text.paragraph import Paragraph

# ───────────────────────── helpers ─────────────────────────
def clean(s: str) -> str:
    return re.sub(r"\s+", " ", (s or "").replace("\u00a0", " ")).strip()


def fold(s: str) -> str:
    """lower-case, accents removed, punctuation -> space (for matching only)."""
    s = unicodedata.normalize("NFD", s or "")
    s = "".join(c for c in s if unicodedata.category(c) != "Mn")
    s = re.sub(r"[^a-zA-Z0-9]+", " ", s.lower())
    return s.strip()


SECTION_RULES = [  # (predicate on the folded paragraph text, section id)
    (lambda t: t == "corps a", "corps_a"),
    (lambda t: t == "corps b", "corps_b"),
    (lambda t: t.startswith("dotorants") or t.startswith("doctorants"), "doctorants"),
    (lambda t: t.startswith("cadres ayant"), "cadres"),
    (lambda t: t.startswith("etudiants en master"), "etudiants_master"),
    (lambda t: t.startswith("liste des publications impactees"), "publications"),
    (lambda t: t.startswith("liste des ouvrages"), "ouvrages"),
    (lambda t: t.startswith("liste des chapitres"), "chapitres"),
    (lambda t: t.startswith("liste des brevets"), "brevets"),
    (lambda t: t.startswith("liste des obtentions"), "obtentions"),
    (lambda t: t.startswith("liste des habilit"), "habilitations"),
    (lambda t: t.startswith("liste des theses"), "theses"),
    (lambda t: t.startswith("liste des masteres"), "masters"),
    (lambda t: t.startswith("seminiares") or t.startswith("seminaires"), "evenements"),
    (lambda t: t.startswith("liste des conventions"), "conventions"),
    (lambda t: t.startswith("liste des projets"), "projets"),
    (lambda t: t.startswith("situaion du reliquat") or t.startswith("situation du reliquat"), "budget"),
]

HEADER_TO_LABEL = {
    "grades": "grade", "grade": "grade", "nom et prenom": "nom", "n c i n": "cin",
    "etablissement": "etablissement", "universite": "universite",
    "titre": "titre", "titre du journal": "venue", "annee": "annee", "indexation": "indexation",
    "auteurs": "auteurs", "editeur": "editeur", "edition": "edition",
    "annee de la premiere inscription": "annee_insc", "sujet": "sujet", "encadrant": "encadrant",
    "organisateurs": "organisateurs", "lieu": "lieu", "reference": "reference", "type": "type",
    "intitule": "intitule", "coordinateur du projet": "coordinateur",
}

DEFAULT_SCHEMA = {
    "corps_a": ["grade", "nom", "cin", "etablissement", "universite"],
    "corps_b": ["grade", "nom", "cin", "etablissement", "universite"],
    "cadres": ["grade", "nom", "cin", "etablissement", "universite"],
    "doctorants": ["nom", "cin", "etablissement", "universite"],
    "etudiants_master": ["nom", "cin", "etablissement", "universite"],
    "publications": ["titre", "venue", "annee", "indexation", "auteurs"],
    "ouvrages": ["titre", "annee", "editeur", "edition", "auteurs"],
    "chapitres": ["titre", "annee", "editeur", "edition", "auteurs"],
    "theses": ["titre", "annee", "annee_insc", "sujet", "encadrant"],
    "masters": ["annee", "annee_insc", "sujet", "encadrant"],
    "evenements": ["titre", "annee", "organisateurs", "lieu"],
    "conventions": ["annee", "reference", "type"],
    "projets": ["intitule", "coordinateur"],
}
# the cell that proves "a new record starts on this row"
KEY_LABEL = {
    "corps_a": "cin", "corps_b": "cin", "cadres": "cin", "doctorants": "cin", "etudiants_master": "cin",
    "publications": "annee", "ouvrages": "annee", "chapitres": "annee", "theses": "annee",
    "masters": "annee", "evenements": "annee", "conventions": "annee", "projets": "coordinateur",
}
KEY_REGEX = {"cin": re.compile(r"^\d{6,8}$"), "annee": re.compile(r"^(19|20)\d{2}$")}

GRADES = {  # folded text -> (canonical label, corps)
    "professeur d enseignement superieur": ("Professeur d'Enseignement Supérieur", "A"),
    "professeur": ("Professeur d'Enseignement Supérieur", "A"),
    "maitre de conferences": ("Maître de Conférences", "A"),
    "maitre technologue": ("Maître Technologue", "A"),
    "maitre assistant": ("Maître Assistant", "B"),
    "technologue": ("Technologue", "B"),
    "assistant technologue": ("Assistant Technologue", "B"),
    "assistant": ("Assistant", "B"),
}

PARTICLES = {"ben", "bel", "el", "abdel", "abd", "bou", "ould", "al", "belhaj", "ez", "es", "ech"}


def split_name(full: str):
    """'BEN JABRA SAOUSSEN' -> ('BEN JABRA', 'Saoussen', needs_review).
    The report gives 'NOM PRENOM' in one cell with no separator, so this is a heuristic:
    surname = first token (+ following token(s) after a particle), the rest is the first name."""
    toks = clean(full).split(" ")
    if len(toks) == 1:
        return toks[0].upper(), "", True
    i = 1
    while i < len(toks) - 1 and fold(toks[i - 1]) in PARTICLES:
        i += 1
    nom = " ".join(toks[:i]).upper()
    prenom = " ".join(t.capitalize() for t in toks[i:])
    review = len(toks) > 3 or i > 2
    return nom, prenom, review


# ───────────────────────── reading the docx ─────────────────────────
def iter_blocks(document):
    for el in document.element.body.iterchildren():
        tag = el.tag.split("}")[1]
        if tag == "p":
            yield "p", Paragraph(el, document)
        elif tag == "tbl":
            yield "t", Table(el, document)


def grid_cells(row, ncols):
    """{grid_position: tc} (a merged cell is repeated by python-docx at every position it spans)."""
    cells = row.cells
    return [(i, cells[i]) for i in range(min(ncols, len(cells)))]


def table_records(table, section, state):
    """Feed the rows of one table into `state` (the records of the current section)."""
    schema = DEFAULT_SCHEMA[section]
    key = KEY_LABEL.get(section)
    ncols = len(table.columns)

    # column mapping: from the header row when there is one, otherwise from the default schema
    colmap, header_norms = {}, set()
    first = grid_cells(table.rows[0], ncols)
    guess = {i: HEADER_TO_LABEL.get(fold(c.text)) for i, c in first}
    if sum(1 for v in guess.values() if v) >= 2:
        colmap = {i: v for i, v in guess.items() if v}
        header_norms = {fold(c.text) for _, c in first if fold(c.text)}
        body_rows = table.rows[1:]
    else:
        colmap = {i: schema[i] for i in range(min(ncols, len(schema)))}
        body_rows = table.rows
    if not header_norms:  # still recognise repeated headers inside the table
        header_norms = {k for k in HEADER_TO_LABEL}

    earlier_rows = set()  # cells already met on a previous row = vertically merged continuation
    for row in body_rows:
        parts, seen = {}, set()
        this_row = set()
        key_cell_is_new = False  # is the "key" cell a real cell of this row (not a merged continuation)?
        for i, cell in grid_cells(row, ncols):
            label = colmap.get(i)
            tc = cell._tc  # keep a reference: lxml proxies are compared by identity
            this_row.add(tc)
            if label == key and tc not in earlier_rows:
                key_cell_is_new = True
            # a merged cell counts once, under the label of the FIRST column it covers
            if not label or tc in earlier_rows or tc in seen:
                continue
            seen.add(tc)
            txt = clean(cell.text)
            if txt:
                parts[label] = (parts.get(label, "") + " " + txt).strip()
        earlier_rows |= this_row
        if not parts:
            continue
        if all(fold(v) in header_norms for v in parts.values()):  # repeated header row
            continue
        starts = bool(key) and key in parts and KEY_REGEX.get(key, re.compile(".+")).match(parts[key].replace(" ", ""))
        # People without a CIN (e.g. foreign students): the CIN cell is empty but it is the row's own
        # cell, whereas on a wrapped fragment it is a vertical merge of the previous record's cell.
        if not starts and key == "cin" and key_cell_is_new and parts.get("nom") and key not in parts:
            starts = True
        if starts or not state["records"]:
            state["records"].append(dict(parts))
        else:  # continuation fragment of the previous record
            last = state["records"][-1]
            for label, txt in parts.items():
                last[label] = (last.get(label, "") + " " + txt).strip()


def read_report(path):
    document = docx.Document(path)
    sections, totals, section = {}, {}, None
    for kind, obj in iter_blocks(document):
        if kind == "p":
            t = fold(obj.text)
            if not t:
                continue
            for pred, sid in SECTION_RULES:
                if pred(t):
                    section = sid
                    sections.setdefault(sid, {"records": []})
                    break
            m = re.search(r"nombre total des enseignants chercheurs corps ([ab]) (\d+)", t)
            if m:
                totals["corps_" + m.group(1)] = int(m.group(2))
            m = re.search(r"nombre total de doctorants (\d+)", t)
            if m:
                totals["doctorants"] = int(m.group(1))
            m = re.search(r"nombre total des cadres (\d+)", t)
            if m:
                totals["cadres"] = int(m.group(1))
        elif section and section in DEFAULT_SCHEMA:
            table_records(obj, section, sections[section])
    return {k: v["records"] for k, v in sections.items()}, totals


# ───────────────────────── post-processing ─────────────────────────
def build_members(sections):
    members, by_cin = [], {}
    for sec, categorie in [("corps_a", "ENSEIGNANT_CHERCHEUR"), ("corps_b", "ENSEIGNANT_CHERCHEUR"),
                           ("cadres", "CADRE_ASSISTANT"), ("doctorants", "DOCTORANT"),
                           ("etudiants_master", "MASTERIEN")]:
        for r in sections.get(sec, []):
            nom, prenom, review = split_name(r.get("nom", ""))
            grade_raw = r.get("grade", "")
            canon = GRADES.get(fold(grade_raw))
            grade = canon[0] if canon else grade_raw
            if grade_raw and not canon:
                review = True
            m = {
                "categorie": categorie, "grade": grade, "nom": nom, "prenom": prenom,
                "cin": re.sub(r"\D", "", r.get("cin", "")), "etablissement": r.get("etablissement", ""),
                "universite": r.get("universite", ""), "section_source": sec,
                "a_verifier": "oui" if review else "",
            }
            members.append(m)
            by_cin[m["cin"]] = m
    return members, by_cin


def display(m):
    return f"{m['nom']} {m['prenom']}".strip()


def find_internal(text, members, chercheurs_only=True):
    """Internal authors found in a raw 'Nom Prénom Nom Prénom …' string."""
    hay = " " + fold(text) + " "
    found = []
    for m in members:
        if chercheurs_only and m["categorie"] not in ("ENSEIGNANT_CHERCHEUR", "CADRE_ASSISTANT"):
            continue
        a, b = fold(m["nom"]), fold(m["prenom"])
        for variant in {f"{a} {b}".strip(), f"{b} {a}".strip()}:
            if variant and f" {variant} " in hay:
                if display(m) not in found:
                    found.append(display(m))
                break
    return found


def supervisors(text, by_cin, members):
    """'ZAGROUBA 03576440 Jarray 05746099' -> ['ZAGROUBA Ezzeddine', 'JARRAY Fethi'] (via the CIN)."""
    out = [display(by_cin[c]) for c in re.findall(r"\d{8}", text) if c in by_cin]
    if not out:
        out = find_internal(text, members) or ([clean(text)] if clean(text) else [])
    seen = []
    for o in out:
        if o not in seen:
            seen.append(o)
    return seen


def write_csv(path, rows, cols):
    with open(path, "w", newline="", encoding="utf-8-sig") as f:  # utf-8-sig: opens correctly in Excel
        w = csv.DictWriter(f, fieldnames=cols, extrasaction="ignore", delimiter=";")
        w.writeheader()
        w.writerows(rows)


def main():
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    src, out = sys.argv[1], Path(sys.argv[2])
    out.mkdir(parents=True, exist_ok=True)
    sections, totals = read_report(src)
    members, by_cin = build_members(sections)

    write_csv(out / "membres.csv", members, ["categorie", "grade", "nom", "prenom", "cin", "etablissement",
                                             "universite", "a_verifier", "section_source"])

    pubs, anomalies = [], []
    for r in sections.get("publications", []):
        internes = find_internal(r.get("auteurs", ""), members)
        pubs.append({"titre": r.get("titre", ""), "type": "JOURNAL_OU_CONFERENCE", "venue": r.get("venue", ""),
                     "annee": r.get("annee", ""), "indexation": r.get("indexation", ""),
                     "auteurs_texte": r.get("auteurs", ""), "auteurs_internes": ";".join(internes),
                     "est_impactee": "oui"})
        if not r.get("indexation") or not r.get("auteurs"):
            anomalies.append(f"Publication incomplète (indexation/auteurs manquants) : {r.get('titre','')[:70]}")
    for sec in ("ouvrages", "chapitres"):
        for r in sections.get(sec, []):
            internes = find_internal(r.get("auteurs", ""), members)
            pubs.append({"titre": r.get("titre", ""), "type": "CHAPITRE" if sec == "chapitres" else "OUVRAGE",
                         "venue": (r.get("edition", "") or r.get("editeur", "")), "annee": r.get("annee", ""),
                         "indexation": "", "auteurs_texte": re.sub(r"\b\d{8}\b", "", r.get("auteurs", "")).strip(),
                         "auteurs_internes": ";".join(internes), "est_impactee": "",
                         "editeur": r.get("editeur", "")})
    write_csv(out / "publications.csv", pubs, ["titre", "type", "venue", "annee", "indexation", "auteurs_texte",
                                               "auteurs_internes", "est_impactee", "editeur"])

    theses = [{"titre": r.get("titre", ""), "annee_soutenance": r.get("annee", ""),
               "annee_premiere_inscription": r.get("annee_insc", ""), "sujet": r.get("sujet", ""),
               "encadrants": ";".join(supervisors(r.get("encadrant", ""), by_cin, members))}
              for r in sections.get("theses", [])]
    write_csv(out / "theses.csv", theses, ["titre", "annee_soutenance", "annee_premiere_inscription", "sujet", "encadrants"])

    masters = [{"annee_soutenance": r.get("annee", ""), "annee_premiere_inscription": r.get("annee_insc", ""),
                "sujet": r.get("sujet", ""), "encadrants": ";".join(supervisors(r.get("encadrant", ""), by_cin, members))}
               for r in sections.get("masters", [])]
    write_csv(out / "masters_soutenus.csv", masters, ["annee_soutenance", "annee_premiere_inscription", "sujet", "encadrants"])

    events = [{"titre": r.get("titre", ""), "annee": r.get("annee", ""), "organisateurs": r.get("organisateurs", ""),
               "lieu": r.get("lieu", ""), "type": "JOURNEE_RECHERCHE", "organise_par_labo": "oui"}
              for r in sections.get("evenements", [])]
    write_csv(out / "evenements.csv", events, ["titre", "annee", "organisateurs", "lieu", "type", "organise_par_labo"])

    # not imported by the back-office (belongs to the "rapport" module) but exported for the other team
    write_csv(out / "conventions.csv", sections.get("conventions", []), ["annee", "reference", "type"])
    write_csv(out / "projets.csv", sections.get("projets", []), ["intitule", "coordinateur"])

    # ── self-check ──
    count = lambda k: len(sections.get(k, []))
    expected = [  # (label, found, expected-from-report-or-annexe-E)
        ("Enseignants-chercheurs corps A", count("corps_a"), totals.get("corps_a", 12)),
        ("Enseignants-chercheurs corps B", count("corps_b"), totals.get("corps_b", 30)),
        ("Doctorants", count("doctorants"), totals.get("doctorants", 27)),
        ("Cadres équivalent assistant", count("cadres"), totals.get("cadres", 15)),
        ("Étudiants en mastère", count("etudiants_master"), 15),
        ("Publications impactées (liste)", count("publications"), "47 (récap) / 46 (bilan)"),
        ("Ouvrages", count("ouvrages"), 0),
        ("Chapitres d'ouvrage / articles", count("chapitres"), 3),
        ("Thèses soutenues", count("theses"), 7),
        ("Mastères soutenus", count("masters"), 14),
        ("Séminaires / journées", count("evenements"), 1),
        ("Conventions socio-éco", count("conventions"), 5),
        ("Projets listés", count("projets"), 5),
    ]
    print("\nCONTRÔLE (trouvé vs attendu)")
    ok = True
    for label, found, exp in expected:
        flag = "OK " if (isinstance(exp, int) and found == exp) else ("?? " if not isinstance(exp, int) else "KO ")
        ok &= flag != "KO "
        print(f"  {flag}{label:<34} trouvé={found:<4} attendu={exp}")
    review = [m for m in members if m["a_verifier"]]
    withlink = sum(1 for p in pubs if p["auteurs_internes"])
    print(f"\n  {len(members)} membres ; {len(review)} noms à vérifier (coupure nom/prénom ambiguë)")
    print(f"  {withlink}/{len(pubs)} publications avec au moins un auteur interne reconnu")
    for a in anomalies:
        print("  ⚠", a)
    (out / "controle.json").write_text(json.dumps(
        {"expected": [[l, f, str(e)] for l, f, e in expected], "anomalies": anomalies}, ensure_ascii=False, indent=2),
        encoding="utf-8")
    print(f"\nFichiers écrits dans {out}/ (NE PAS commiter : contiennent des CIN)")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
