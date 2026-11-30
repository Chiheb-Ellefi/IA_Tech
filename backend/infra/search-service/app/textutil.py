"""Normalisation, racinisation FR/EN, detection de langue."""
import re
import unicodedata
from functools import lru_cache

import snowballstemmer

_FR = snowballstemmer.stemmer("french")
_EN = snowballstemmer.stemmer("english")
WORD = re.compile(r"[^\W_]+", re.UNICODE)

STOP_FR = set("""a ai afin ainsi alors apres au aucun aussi autre aux avec avoir c ce cela ces cet cette comme comment d
dans de des deux donc dont du elle elles en encore entre est et etc ete etre eu fait font il ils j je l la le les leur
leurs lors lui m mais meme n ne nos notre nous on ont ou par pas peut plus pour qu que quel quelle qui s sa sans se
selon ses si son sont sous sur t ta tant te tel telle tels tes tous tout toute toutes tres un une uns vers via vos
votre vous y chaque certains plusieurs permet permettent propose proposons presente these memoire travail travaux""".split())
STOP_EN = set("""a about above after again against all also am an and any are as at be because been before being below
between both but by can could did do does doing down during each few for from further had has have having he her here
hers him his how i if in into is it its itself just may me more most my no nor not now of off on once only or other
our ours out over own same she should so some such than that the their theirs them then there these they this those
through to too under until up upon very via was we were what when where which while who whom why will with would you
your however thus therefore paper propose proposed approach based results show using used use method study new""".split())
STOPWORDS = STOP_FR | STOP_EN


def strip_accents(text: str) -> str:
    return "".join(c for c in unicodedata.normalize("NFKD", text) if not unicodedata.combining(c))


def fold(text: str) -> str:
    """Minuscules sans accents."""
    return strip_accents(unicodedata.normalize("NFKC", text or "")).lower()


def words(text: str) -> list[str]:
    return WORD.findall(unicodedata.normalize("NFKC", text or "").lower())


@lru_cache(maxsize=200_000)
def stem(word: str, lang: str) -> str:
    stemmer = _FR if lang == "fr" else _EN
    return strip_accents(stemmer.stemWord(word))


def stems(text: str, lang: str) -> list[str]:
    return [stem(w, lang) for w in words(text)]


def stem_text(text: str, lang: str) -> str:
    return " ".join(stems(text, lang))


def detect_language(text: str) -> str:
    sample = words(text[:20000])
    fr = sum(1 for w in sample if strip_accents(w) in STOP_FR and w not in ("a", "on"))
    en = sum(1 for w in sample if w in STOP_EN and w not in ("a", "on"))
    return "fr" if fr > en else "en"


def content_words(text: str) -> list[str]:
    return [w for w in words(text) if len(w) > 2 and not w.isdigit() and strip_accents(w) not in STOPWORDS]
