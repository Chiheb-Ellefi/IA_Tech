"""Recherche semantique multilingue (niveau 2), facultative et 100 % locale.

Active seulement si SEMANTIC_MODEL est defini et sentence-transformers installe.
"""
import logging
from array import array

log = logging.getLogger("search.semantic")
_model = None
_encoder = None          # remplacable dans les tests : callable(list[str]) -> list[list[float]]
_cross_model = None
_reranker = None         # remplacable dans les tests : callable(str, list[str]) -> list[float]


def set_encoder(function):
    global _encoder
    _encoder = function


def set_reranker(function):
    global _reranker
    _reranker = function


def _encode(settings, texts, prefix):
    global _model
    if _encoder:
        return _encoder(texts)
    if not settings.semantic_model:
        return None
    try:
        if _model is None:
            from sentence_transformers import SentenceTransformer
            _model = SentenceTransformer(settings.semantic_model)
        if "e5" in settings.semantic_model:                  # convention des modeles E5
            texts = [prefix + t for t in texts]
        return _model.encode(texts, normalize_embeddings=True).tolist()
    except Exception as exc:
        log.warning("Recherche sémantique indisponible : %s", exc)
        return None


def available(settings):
    if _encoder:
        return True
    if not settings.semantic_model:
        return False
    try:
        import sentence_transformers  # noqa: F401
        return True
    except ImportError:
        return False


def encode_passages(settings, texts):
    vectors = _encode(settings, texts, "passage: ") if texts else None
    return [array("f", v).tobytes() for v in vectors] if vectors else None


def rank(settings, con, query, doc_ids):
    """{doc_id: (similarite, passage_id)} — uniquement parmi les documents autorises fournis."""
    vectors = _encode(settings, [query], "query: ")
    if not vectors or not doc_ids:
        return {}
    q, best = vectors[0], {}
    marks = ",".join("?" * len(doc_ids))
    for row in con.execute(f"SELECT id, document_id, vecteur FROM passages WHERE biblio=0 AND vecteur IS NOT NULL"
                           f" AND document_id IN ({marks})", list(doc_ids)):
        v = array("f")
        v.frombytes(row["vecteur"])
        score = sum(a * b for a, b in zip(q, v))
        if score >= settings.semantic_threshold and score > best.get(row["document_id"], (-1,))[0]:
            best[row["document_id"]] = (score, row["id"])
    return best


def rerank_available(settings):
    if _reranker:
        return True
    if not getattr(settings, "cross_encoder_model", ""):
        return False
    try:
        from sentence_transformers import CrossEncoder  # noqa: F401
        return True
    except ImportError:
        return False


def rerank(settings, query: str, candidates: list[tuple[int, str]]) -> dict[int, float]:
    """Reclasse les meilleurs candidats par cross-encoder (RS-30). Retourne {doc_id: score}."""
    global _cross_model
    if not candidates or not rerank_available(settings):
        return {}
    texts = [text for _, text in candidates]
    try:
        if _reranker:
            scores = _reranker(query, texts)
        else:
            if _cross_model is None:
                from sentence_transformers import CrossEncoder
                _cross_model = CrossEncoder(settings.cross_encoder_model)
            scores = _cross_model.predict([(query, t) for t in texts]).tolist()
        return {doc_id: float(sc) for (doc_id, _), sc in zip(candidates, scores)}
    except Exception as exc:
        log.warning("Reclassement cross-encoder indisponible : %s", exc)
        return {}
