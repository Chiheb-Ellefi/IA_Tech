"""Extraction d'un PDF : texte page par page, nettoyage, metadonnees, resumes, passages.

Execute dans un sous-processus (python -m app.extraction fichier.pdf sortie.json) pour qu'un
PDF piege ne puisse pas bloquer le serveur. Aucun contenu actif du fichier n'est execute.
"""
import json
import re
import shutil
import subprocess
import sys
import tempfile
import unicodedata
from collections import Counter
from pathlib import Path

import pymupdf

from .textutil import detect_language, fold

OCR_MIN_CHARS = 200      # moyenne par page en dessous de laquelle on tente l'OCR
PASSAGE_WORDS, OVERLAP = 250, 45

DOI_RE = re.compile(r"\b10\.\d{4,9}/[^\s\"<>]+", re.I)
YEAR_RE = re.compile(r"\b(?:19[89]\d|20[0-4]\d)\b")
BIBLIO_RE = re.compile(r"^(?:[\dIVX]+[.\s]\s*)?(references?|bibliograph(?:y|ie)|r[ée]f[ée]rences(?: bibliographiques)?)\s*:?$", re.I)
ABSTRACT_RE = re.compile(r"^(r[ée]sum[ée]|abstract|summary)\b\s*[:.\-—–]*\s*", re.I)
KEYWORDS_RE = re.compile(r"^(keywords?|key words|mots[\s\-]*cl[ée]s?|index terms)\b\s*[:.\-—–]*\s*", re.I)
HEADING_RE = re.compile(
    r"^(?:(?:\d{1,2}(?:\.\d{1,2}){0,2}\.?|[IVX]{1,5}\.)\s+[A-ZÀ-Ý].{1,80}|"
    r"(?:chapitre|chapter)\s+[\dIVX]+.{0,80}|"
    r"introduction(?: g[ée]n[ée]rale)?|conclusion(?: g[ée]n[ée]rale)?s?|related works?|"
    r"table des mati[èe]res|contents|remerciements|acknowledg\w+)$", re.I)


class PermanentError(Exception):
    """Echec qui ne sera pas resolu par une nouvelle tentative."""


def _reading_order(blocks, width):
    """Lecture correcte des articles en deux colonnes."""
    mid = width / 2
    out, left, right = [], [], []

    def flush():
        out.extend(sorted(left, key=lambda b: b[1]))
        out.extend(sorted(right, key=lambda b: b[1]))
        left.clear()
        right.clear()

    for b in sorted(blocks, key=lambda b: (b[1], b[0])):
        x0, x1 = b[0], b[2]
        if x1 <= mid + 10:
            left.append(b)
        elif x0 >= mid - 10:
            right.append(b)
        else:               # bloc pleine largeur : separe les zones
            flush()
            out.append(b)
    flush()
    return out


def _ocr_page(page) -> str:
    with tempfile.TemporaryDirectory() as tmp:
        png = Path(tmp) / "page.png"
        page.get_pixmap(dpi=200).save(png)
        res = subprocess.run(["tesseract", str(png), "stdout", "-l", "fra+eng"],
                             capture_output=True, timeout=180)
        if res.returncode != 0:
            raise PermanentError("OCR illisible : " + res.stderr.decode(errors="ignore")[:200])
        return res.stdout.decode("utf-8", errors="ignore")


def read_pages(path):
    """Retourne (pages: list[list[str]], metadonnees, titre devine, ocr, avertissements)."""
    try:
        pdf = pymupdf.open(path, filetype="pdf")
    except Exception as exc:
        raise PermanentError(f"Fichier PDF corrompu ou illisible ({exc})")
    with pdf:
        if pdf.needs_pass:
            raise PermanentError("PDF protégé par mot de passe : retirez la protection puis redéposez-le.")
        if pdf.page_count == 0:
            raise PermanentError("PDF vide ou corrompu.")
        pages = []
        for page in pdf:
            height = page.rect.height
            blocks = [b for b in page.get_text("blocks") if b[6] == 0]
            lines = []
            for b in _reading_order(blocks, page.rect.width):
                zone = "top" if b[3] < height * 0.09 else "bottom" if b[1] > height * 0.91 else "body"
                lines += [(zone, ln.strip()) for ln in b[4].split("\n") if ln.strip()]
            pages.append(lines)
        warnings, ocr = [], False
        if sum(len(t) for p in pages for _, t in p) / pdf.page_count < OCR_MIN_CHARS:
            if shutil.which("tesseract"):
                pages = [[("body", ln.strip()) for ln in _ocr_page(pg).split("\n") if ln.strip()] for pg in pdf]
                ocr = True
            else:
                warnings.append("Document numérisé et Tesseract absent : texte quasi vide.")
        title = "" if ocr else _guess_title(pdf[0])
        meta = dict(pdf.metadata or {})
    if not any(t for p in pages for _, t in p):
        raise PermanentError("Aucun texte extractible (document numérisé illisible ou vide).")
    return pages, meta, title, ocr, warnings


def _guess_title(page) -> str:
    """Texte de plus grande taille sur la premiere page."""
    lines = []
    for block in page.get_text("dict")["blocks"]:
        for line in block.get("lines", []):
            text = "".join(s["text"] for s in line["spans"]).strip()
            if len(text) > 3 and abs(line["dir"][1]) < 0.1:
                lines.append((max(s["size"] for s in line["spans"]), line["bbox"][1], text))
    if not lines:
        return ""
    biggest = max(s for s, _, _ in lines)
    chosen = [t for s, y, t in sorted(lines, key=lambda x: x[1]) if s >= biggest - 0.5]
    return _normalize(" ".join(chosen[:4]))[:400]


def _normalize(text: str) -> str:
    return re.sub(r"\s+", " ", unicodedata.normalize("NFKC", text)).strip()


def clean_pages(pages):
    """Supprime en-tetes / pieds repetes et numeros de page, recolle les mots coupes."""
    def key(text):
        return re.sub(r"\d+", "#", fold(text))

    repeated = Counter()
    for page in pages:
        repeated.update({key(t) for z, t in page if z != "body"})
    threshold = max(2, len(pages) // 3)
    cleaned = []
    for page in pages:
        kept = []
        for zone, text in page:
            if zone != "body" and (repeated[key(text)] >= threshold or re.fullmatch(r"[\s\-–]*(\d+|[ivxl]+)[\s\-–]*", text, re.I)):
                continue
            text = unicodedata.normalize("NFKC", text).replace("­", "-").replace("\x00", "")
            if kept and re.search(r"[a-zà-ÿ]-$", kept[-1]) and re.match(r"[a-zà-ÿ]", text):
                first, _, rest = text.partition(" ")
                kept[-1] = kept[-1][:-1] + first
                text = rest
            if text:
                kept.append(text)
        cleaned.append(kept)
    return cleaned


def find_abstracts(pages, limit):
    """Resumes de l'auteur, un par langue."""
    lines = [ln for page in pages[:limit] for ln in page]
    found = {}
    for i, line in enumerate(lines):
        m = ABSTRACT_RE.match(line)
        if not m:
            continue
        rest = line[m.end():]
        # « Abstract » seul sur sa ligne, ou suivi d'un separateur : sinon c'est une phrase ordinaire
        if rest and not re.match(r"^\S+\s*[:.\-—–]", line):
            continue
        body, count = [rest] if rest else [], len(rest.split())
        for nxt in lines[i + 1:]:
            if KEYWORDS_RE.match(nxt) or ABSTRACT_RE.match(nxt) or HEADING_RE.match(nxt) or BIBLIO_RE.match(nxt):
                break
            body.append(nxt)
            count += len(nxt.split())
            if count > 600:
                break
        text = _normalize(" ".join(body))
        if len(text.split()) >= 15:
            found.setdefault(detect_language(text), text)
    return found


def find_keywords(pages, limit):
    lines = [ln for page in pages[:limit] for ln in page]
    result = []
    for i, line in enumerate(lines):
        m = KEYWORDS_RE.match(line)
        if not m:
            continue
        text = line[m.end():]
        for nxt in lines[i + 1:i + 4]:
            if text and not re.search(r"[,;·•-]$", text.strip()):
                break
            if HEADING_RE.match(nxt) or ABSTRACT_RE.match(nxt):
                break
            text += " " + nxt
        for kw in re.split(r"[,;·•]|\s[—–]\s", text):
            kw = kw.strip(" .")
            if 1 < len(kw) <= 60 and fold(kw) not in map(fold, result):
                result.append(kw)
    return result[:15]


def split_sections(pages):
    """[(section, page, ligne, est_bibliographie)] ; la bibliographie est indexee a part."""
    flat = [(n, ln) for n, page in enumerate(pages, 1) for ln in page]
    biblio_at = None
    for idx in range(len(flat) - 1, -1, -1):
        if BIBLIO_RE.match(flat[idx][1]) and idx >= len(flat) * 0.4:
            biblio_at = idx
            break
    section, out = "", []
    for idx, (page, line) in enumerate(flat):
        in_biblio = biblio_at is not None and idx >= biblio_at
        if len(line) <= 90 and (HEADING_RE.match(line) or BIBLIO_RE.match(line) or ABSTRACT_RE.fullmatch(line)):
            section = line
        out.append((section, page, line, in_biblio))
    return out


def build_passages(rows):
    """Passages d'environ 250 mots, avec chevauchement, sans traverser les sections."""
    passages, buffer, current = [], [], None

    def emit(final):
        nonlocal buffer
        while len(buffer) >= PASSAGE_WORDS or (final and buffer):
            chunk = buffer[:PASSAGE_WORDS]
            passages.append({"section": current[0], "biblio": current[1], "page_debut": chunk[0][1],
                             "page_fin": chunk[-1][1], "texte": " ".join(w for w, _ in chunk)})
            if len(buffer) <= PASSAGE_WORDS:
                buffer = []
            else:
                buffer = buffer[PASSAGE_WORDS - OVERLAP:]

    for section, page, line, biblio in rows:
        if current != (section, biblio):
            if current:
                emit(True)
            current = (section, biblio)
        buffer += [(w, page) for w in line.split()]
        emit(False)
    if current:
        emit(True)
    return passages


def extract(path, doc_type="ARTICLE"):
    raw, meta, title, ocr, warnings = read_pages(path)
    pages = clean_pages(raw)
    long_doc = doc_type in ("THESE", "MEMOIRE") or len(pages) > 40
    limit = 15 if long_doc else 3
    first = " ".join(pages[0]) if pages else ""
    full_head = " ".join(" ".join(p) for p in pages[:limit])
    full = " ".join(" ".join(p) for p in pages)
    rows = split_sections(pages)

    confidence = {}
    meta_title = _normalize(meta.get("title") or "")
    if title and len(title.split()) >= 3:
        confidence["titre"] = "vert" if not meta_title or fold(meta_title) == fold(title) else "orange"
    else:
        title = meta_title if len(meta_title.split()) >= 3 else (pages[0][0] if pages and pages[0] else "")
        confidence["titre"] = "orange" if title else "rouge"

    doi = DOI_RE.search(first) or DOI_RE.search(full_head)
    years = YEAR_RE.findall(first)
    year = int(max(years)) if years else None
    confidence["annee"] = "vert" if len(set(years)) == 1 else "orange"
    if year is None:
        m = re.match(r"D:(\d{4})", meta.get("creationDate") or "")
        year, confidence["annee"] = (int(m.group(1)), "orange") if m else (None, "rouge")

    abstracts = find_abstracts(pages, limit)
    keywords = find_keywords(pages, limit)
    confidence["resume"] = "vert" if abstracts else "rouge"
    confidence["mots_cles"] = "vert" if keywords else "rouge"

    toc, seen = [], set()
    if long_doc:
        for section, page, line, _ in rows:
            if section == line and section and section not in seen:
                seen.add(section)
                toc.append({"titre": section, "page": page})

    return {
        "nb_pages": len(pages), "ocr": ocr, "avertissements": warnings,
        "titre": title[:500], "doi": doi.group(0).rstrip(".,;)") if doi else None, "annee": year,
        "langue": detect_language(full), "resume_fr": abstracts.get("fr"), "resume_en": abstracts.get("en"),
        "mots_cles": keywords, "confiance": confidence, "sommaire": toc[:200],
        "tete": "\n".join("\n".join(p) for p in pages[:2])[:6000],
        "passages": build_passages(rows),
    }


def main(argv):
    path, out, doc_type = argv[0], argv[1], argv[2] if len(argv) > 2 else "ARTICLE"
    try:
        import resource                      # Linux / macOS : limite de memoire
        resource.setrlimit(resource.RLIMIT_AS, (3 * 1024 ** 3, 3 * 1024 ** 3))
    except Exception:
        pass
    try:
        result = {"ok": True, "data": extract(path, doc_type)}
    except PermanentError as exc:
        result = {"ok": False, "permanent": True, "message": str(exc)}
    except Exception as exc:
        result = {"ok": False, "permanent": False, "message": f"{type(exc).__name__}: {exc}"}
    Path(out).write_text(json.dumps(result), encoding="utf-8")


if __name__ == "__main__":
    main(sys.argv[1:])
