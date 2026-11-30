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
                    if any(strip_accents(w) in STOPWORDS or len(w) < 2 or w.isdigit() for w in (gram[0], gram[-1])):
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


def extractive_summary(passages, lang, max_sentences=6, max_words=250):
    """Selection des phrases les plus representatives (score par frequence des termes)."""
    text = " ".join(p["texte"] for p in passages if not p["biblio"])[:60000]
    sentences = [s.strip() for s in re.split(r"(?<=[.!?])\s+(?=[A-ZÀ-Ý])", text) if 8 <= len(s.split()) <= 60]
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
