"""
RAG pipeline for PDF summarization.
Extracts text from a PDF, retrieves the most relevant chunks via
sentence-transformers, then calls the Groq LLM (free tier) to generate
a concise academic abstract.
"""

import sys

import re

import httpx

from config import settings

# ─── Constants ──────────────────────────────────────────────────────────────

CHUNK_SIZE    = 1800
CHUNK_OVERLAP = 200
TOP_K         = 8

GROQ_API_URL   = "https://api.groq.com/openai/v1/chat/completions"

SYSTEM_PROMPT = (
    "You are an expert academic assistant. You receive the beginning of a document (title page, "
    "introduction, table of contents) and passages taken from all along it. Based ONLY on this material, "
    "write an abstract of the WHOLE document in 4 to 7 sentences and at most 250 words. "
    "Describe it for what it is (article, thesis, report, book, course notes): never invent experiments, "
    "results or a study that the material does not show. Do not focus on a single section. "
    "Write in the same language as the document, in plain text: no formulas, no LaTeX, no markdown, "
    "no title and no label."
)
HEAD_CHARS = 6000      # titre, présentation, sommaire
SECTIONS   = 6         # un passage par portion du document


# ─── Text Extraction ─────────────────────────────────────────────────────────

def extract_text_from_pdf(file_bytes: bytes) -> str:
    try:
        import fitz  # pymupdf
    except ModuleNotFoundError:
        raise RuntimeError("pymupdf is not installed. Run: pip install pymupdf")

    doc = fitz.open(stream=file_bytes, filetype="pdf")
    pages = [page.get_text() for page in doc]
    doc.close()
    return "\n\n".join(pages)


# ─── Chunking ────────────────────────────────────────────────────────────────

def chunk_text(text: str) -> list[str]:
    if not text.strip():
        return []
    chunks = []
    start = 0
    while start < len(text):
        end = start + CHUNK_SIZE
        chunk = text[start:end]
        if end < len(text):
            last_period = chunk.rfind(". ")
            if last_period > CHUNK_SIZE // 2:
                chunk = chunk[: last_period + 1]
                end = start + last_period + 1
        chunks.append(chunk.strip())
        start = end - CHUNK_OVERLAP
    return [c for c in chunks if c]


# ─── Retrieval ───────────────────────────────────────────────────────────────

def retrieve_top_chunks(chunks: list[str], query: str, top_k: int = TOP_K) -> list[str]:
    """Use sentence-transformers if available, else fall back to keyword scoring."""
    try:
        from sentence_transformers import util as st_util
        # Re-use the already-loaded model (loading a new one per request is slow).
        from services.embedding_service import embedding_service
        model = embedding_service.model
        chunk_embeddings = model.encode(chunks, convert_to_tensor=True, show_progress_bar=False)
        query_embedding  = model.encode(query, convert_to_tensor=True)
        scores = st_util.cos_sim(query_embedding, chunk_embeddings)[0]
        top_indices = scores.topk(min(top_k, len(chunks))).indices.tolist()
        return [chunks[i] for i in top_indices]
    except Exception:
        # Keyword fallback
        query_words = set(query.lower().split())
        ranked = sorted(
            chunks,
            key=lambda c: len(query_words & set(c.lower().split())),
            reverse=True,
        )
        return ranked[:top_k]


# ─── LLM Call (Groq) ─────────────────────────────────────────────────────────

async def call_groq(context: str, api_key: str, kind: str = "") -> str:
    user_msg = (
        f"{kind}Source material:\n\"\"\"\n{context}\n\"\"\"\n\n"
        "Write the academic abstract now."
    )
    payload = {
        "messages": [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user",   "content": user_msg},
        ],
        "temperature": 0.4,
        # Les modèles gpt-oss raisonnent avant de répondre : ces jetons comptent dans max_tokens.
        "max_tokens":  2048,
        "reasoning_effort": "low",
    }
    headers = {
        "Authorization": f"Bearer {api_key}",
        "Content-Type":  "application/json",
        "User-Agent":    "IAtech-RAG/1.0",
    }

    last_error = "All Groq models are rate-limited. Please wait a moment and retry."
    for model in dict.fromkeys([settings.GROQ_MODEL, settings.GROQ_FALLBACK_MODEL]):
        payload["model"] = model
        async with httpx.AsyncClient(timeout=90) as client:
            resp = await client.post(GROQ_API_URL, json=payload, headers=headers)
        # 429 : quota atteint ; 404 : modèle retiré ou inaccessible → modèle de secours.
        if resp.status_code in (404, 429):
            print(f"[rag] {model} : HTTP {resp.status_code}, essai du modèle de secours", file=sys.stderr)
            last_error = f"Groq API error {resp.status_code}: {resp.text[:200]}"
            continue
        if resp.status_code >= 400:
            raise RuntimeError(f"Groq API error {resp.status_code}: {resp.text[:200]}")
        content = (resp.json()["choices"][0]["message"].get("content") or "").strip()
        if content:
            return content
        last_error = "Réponse vide du modèle (limite de longueur atteinte)."
    raise RuntimeError(last_error)


# ─── Public entry-point ───────────────────────────────────────────────────────

def build_context(text: str, head_chars: int = HEAD_CHARS, sections: int = SECTIONS) -> str:
    """Début du document + le passage le plus informatif de chaque portion : l'IA voit tout le document."""
    head, rest = text[:head_chars], text[head_chars:]
    chunks = chunk_text(rest)
    parts = [head]
    if chunks:
        size = max(1, -(-len(chunks) // sections))
        for start in range(0, len(chunks), size):
            parts += retrieve_top_chunks(chunks[start:start + size],
                                         query="main topic objectives methods contributions conclusion", top_k=1)
    return "\n\n---\n\n".join(parts)


def limit_words(text: str, limit: int = 250) -> str:
    words = text.split()
    if len(words) <= limit:
        return text
    cut = " ".join(words[:limit])
    return cut[: cut.rfind(".") + 1] if "." in cut else cut


async def call_ollama(context: str, kind: str = "") -> str:
    """Modèle local servi par Ollama : aucune donnée ne quitte le serveur (§23.3)."""
    url = settings.OLLAMA_URL.rstrip("/") + "/api/chat"
    payload = {
        "model": settings.OLLAMA_MODEL,
        "messages": [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user", "content": f"{kind}Source material:\n\"\"\"\n{context}\n\"\"\"\n\nWrite the abstract now."},
        ],
        "stream": False,
        "think": False,   # pas de raisonnement : bien plus rapide sur processeur
        "options": {"temperature": 0.3, "num_ctx": 8192, "num_predict": 700},
    }
    try:
        async with httpx.AsyncClient(timeout=settings.OLLAMA_TIMEOUT) as client:
            resp = await client.post(url, json=payload)
            if resp.status_code == 400 and "think" in resp.text.lower():
                payload.pop("think")   # modèle sans mode de raisonnement
                resp = await client.post(url, json=payload)
    except httpx.ConnectError:
        raise RuntimeError("Ollama ne répond pas : vérifiez « systemctl status ollama ».")
    except httpx.TimeoutException:
        raise RuntimeError(f"Ollama n'a pas répondu en {settings.OLLAMA_TIMEOUT} s (machine trop chargée ?).")
    if resp.status_code == 404:
        raise RuntimeError(f"Modèle {settings.OLLAMA_MODEL} absent : lancez « ollama pull {settings.OLLAMA_MODEL} ».")
    if resp.status_code >= 400:
        raise RuntimeError(f"Ollama error {resp.status_code}: {resp.text[:200]}")
    content = resp.json().get("message", {}).get("content") or ""
    content = re.sub(r"<think>.*?</think>", "", content, flags=re.S).strip()
    if not content:
        raise RuntimeError("Réponse vide du modèle local.")
    return content


async def summarize_pdf(file_bytes: bytes, api_key: str = "") -> str:
    import fitz  # pymupdf
    pages = fitz.open(stream=file_bytes, filetype="pdf").page_count
    text = extract_text_from_pdf(file_bytes)
    if not text.strip():
        raise ValueError("Aucun texte lisible dans le PDF.")
    kind = (f"Note: this document has {pages} pages; it is probably a book, a thesis or a long report, "
            "not a single research article.\n\n" if pages > 40 else f"Note: this document has {pages} pages.\n\n")
    if settings.LLM_PROVIDER == "ollama":
        # Contexte plus court : un petit modèle sur processeur traite environ 4 000 jetons en une minute.
        return limit_words(await call_ollama(build_context(text, 4000, 5), kind))
    return limit_words(await call_groq(build_context(text), api_key, kind))
