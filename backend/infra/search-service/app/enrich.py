"""NLP local leger (niveau 2) : mots-cles, resume extractif, axes, rattachement des auteurs."""
import math
import re
from collections import Counter

from .textutil import STOPWORDS, content_words, fold, stem, strip_accents, words


def auto_keywords(title, text, lang, document_frequency=None, n_docs=0, limit=8):
    """TF-IDF sur des expressions de 1 a 3 mots, le titre comptant davantage."""
    scores, forms = Counter(), {}
    for source, boost in ((title, 5), (text[:80000], 1)):
        for chunk in re.split(r"[.;:!?,()\[\]\"«»\n]", source):
            toks = words(chunk)
            for size in (1, 2, 3):
                for i in range(len(toks) - size + 1):
                    gram = toks[i:i + size]
                    if any(strip_accents(w) in STOPWORDS or strip_accents(w) in GENERIC or len(w) < 2 or w.isdigit()
                           for w in (gram[0], gram[-1])):
                        continue
                    # A l'interieur d'une expression, seuls les liens francais « de / des / d » sont admis
                    if any(strip_accents(w) in STOPWORDS and w not in ("de", "des", "d") for w in gram[1:-1]):
                        continue
                    if size == 1 and len(gram[0]) < 3:
                        continue
                    key = " ".join(stem(w, lang) for w in gram)
                    scores[key] += boost
                    forms.setdefault(key, " ".join(gram))
    ranked = []
    for key, freq in scores.items():
        if freq < 2:
            continue
        df = (document_frequency or {}).get(key.split()[0], 0)
        idf = math.log((n_docs + 1) / (df + 1)) + 1
        ranked.append((freq * idf * (1 + 0.7 * key.count(" ")), key))
    chosen = []
    for _, key in sorted(ranked, reverse=True):
        if not any(set(key.split()) & set(other.split()) for other in chosen):
            chosen.append(key)
        if len(chosen) == limit:
            break
    return [forms[k] for k in chosen]


# Mots trop génériques pour être des mots-clés (début ou fin d'expression).
GENERIC = set("""exemple exemples example examples figure figures fig tableau tableaux table tables chapitre chapitres
chapter chapters section sections page pages equation equations annexe annexes partie parties composante composantes
cas al manuscrit thesis paper article one two three first second third new""".split())
CAPTION_RE = re.compile(r"^(fig(?:ure)?|tableau|table|algorithme?|equation|éq)\.?\s*[\dIVX]"
                        r"|^(de gauche à droite|from left to right|à gauche|left\s*:|right\s*:)", re.I)
# Reste de liste des figures sans points de conduite : « … en 27 1.4 Image d'une loutre »
FIGURE_LIST_RE = re.compile(r"\b\d{1,3}\s+\d{1,2}\.\d{1,2}\s+[A-ZÀ-Ý]")
BOILERPLATE_RE = re.compile(r"HAL\b.{0,40}(archive|Id\b)|archive ouverte|open access archive|to cite this version"
                            r"|submitted on|tous droits r[ée]serv[ée]s|all rights reserved", re.I)


def usable_sentence(sentence, title_key=""):
    """Écarte titres en majuscules, légendes, références, mentions légales et restes de sommaire."""
    letters = [c for c in sentence if c.isalpha()]
    if not letters or sum(c.isupper() for c in letters) > 0.5 * len(letters):
        return False
    if sum(c.isdigit() for c in sentence) > 0.12 * len(sentence) or re.search(r"\.\s?\.\s?\.", sentence):
        return False
    if CAPTION_RE.match(sentence) or BOILERPLATE_RE.search(sentence) or sentence.count("et al") >= 2:
        return False
    if FIGURE_LIST_RE.search(sentence) or re.search(r"\(a\).{0,120}\(b\)", sentence):   # légende en (a), (b)…
        return False
    return not (title_key and fold(sentence).startswith(title_key))


def join_passages(passages):
    """Texte continu : les passages se chevauchent de quelques mots, qu'il ne faut pas répéter."""
    out = []
    for p in passages:
        if p["biblio"]:
            continue
        cur = p["texte"].split()
        k = next((k for k in range(min(len(out), len(cur), 120), 0, -1) if out[-k:] == cur[:k]), 0)
        out += cur[k:]
    return " ".join(out)


def extractive_summary(passages, lang, max_sentences=6, max_words=250, title=""):
    """Selection des phrases les plus representatives (score par frequence des termes)."""
    text = join_passages(passages)[:60000]
    title_key = fold(title)[:60] if title and len(title.split()) >= 3 else ""
    sentences, seen = [], set()
    for s in re.split(r"(?<=[.!?])\s+(?=[A-ZÀ-Ý])", text):
        s = s.strip()
        key = fold(s)[:80]
        if 8 <= len(s.split()) <= 60 and key not in seen and usable_sentence(s, title_key):
            seen.add(key)
            sentences.append(s)
    if not sentences:
        return None
    freq = Counter(stem(w, lang) for w in content_words(text))
    scored = []
    for i, sentence in enumerate(sentences):
        toks = [stem(w, lang) for w in content_words(sentence)]
        if toks:
            scored.append((sum(freq[t] for t in toks) / len(toks) * (1.2 if i < 10 else 1), i))
    picked, total = [], 0
    for _, i in sorted(scored, reverse=True):
        size = len(sentences[i].split())
        if total + size > max_words or len(picked) == max_sentences:
            continue
        picked.append(i)
        total += size
    return " ".join(sentences[i] for i in sorted(picked)) or None


def vector(text):
    """Sac de racines (FR et EN confondus) pour la similarite cosinus."""
    out = Counter()
    for w in content_words(text):
        out[min(stem(w, "fr"), stem(w, "en"), key=len)] += 1
    return out


def cosine(a, b, idf=None):
    def weight(v, k):
        return (1 + math.log(v[k])) * (idf.get(k, 1.0) if idf else 1.0)

    common = a.keys() & b.keys()
    if not common:
        return 0.0
    dot = sum(weight(a, k) * weight(b, k) for k in common)
    norm = math.sqrt(sum(weight(a, k) ** 2 for k in a)) * math.sqrt(sum(weight(b, k) ** 2 for k in b))
    return dot / norm if norm else 0.0


def propose_axes(text, axes, lexicon, limit=2, threshold=0.05):
    """Axes proches du document, a partir de leur description et du lexique thematique."""
    doc_vec, folded = vector(text), f" {' '.join(words(fold(text)))} "
    results = []
    for axe in axes:
        name = axe.get("nom") or ""
        reference = f"{name} {axe.get('description') or ''}"
        bonus = 0.0
        for entry in lexicon:
            if entry.get("axe") and fold(entry["axe"]) == fold(name):
                reference += " " + " ".join([entry["terme"], *entry["variantes"]])
                if any(f" {' '.join(words(fold(v)))} " in folded for v in [entry["terme"], *entry["variantes"]]):
                    bonus += 0.15
        score = min(1.0, cosine(doc_vec, vector(reference)) + bonus)
        if score >= threshold:
            results.append({"nom": name, "score": round(score, 2), "valide": False})
    return sorted(results, key=lambda a: -a["score"])[:limit]


def authors_from(names, head_text, researchers):
    """Noms lus sous le titre, dans l'ordre, reliés aux fiches membres ; membres repérés ailleurs en tête ajoutés."""
    result = []
    for name in names:
        member = next(iter(match_authors(name, researchers)), None)
        result.append({"nom": member["nom"] if member else name, "role": "auteur",
                       "chercheur_id": member["chercheur_id"] if member else None})
    known = {a["chercheur_id"] for a in result if a["chercheur_id"]}
    result += [a for a in match_authors(head_text, researchers) if a["chercheur_id"] not in known]
    return result


def match_authors(head_text, researchers):
    """Rapproche les noms presents en premiere page des fiches membres."""
    head = " " + " ".join(words(fold(head_text))) + " "
    found = []
    for person in researchers:
        nom = " ".join(words(fold(person.get("nom") or "")))
        prenom = " ".join(words(fold(person.get("prenom") or "")))
        if not nom or not prenom:
            continue
        positions = [head.find(f" {v} ") for v in (f"{prenom} {nom}", f"{nom} {prenom}", f"{prenom[0]} {nom}")]
        positions = [p for p in positions if p >= 0]
        if positions:
            found.append((min(positions), {"nom": f"{person['prenom']} {person['nom']}",
                                           "chercheur_id": person.get("id"), "role": "auteur"}))
    return [a for _, a in sorted(found, key=lambda x: x[0])]
