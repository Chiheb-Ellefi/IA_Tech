import re

import chromadb

from config import settings
from services.embedding_service import embedding_service


class VectorStore:
    def __init__(self):
        self.client = chromadb.PersistentClient(path=settings.CHROMA_DB_DIR)
        # Un index par modèle : des vecteurs de modèles différents ne sont pas comparables.
        slug = re.sub(r"[^a-zA-Z0-9]+", "-", settings.MODEL_NAME).strip("-")[:48]
        self.collection = self.client.get_or_create_collection(name=f"publications-{slug}")

    # ── write ────────────────────────────────────────────────────────────────
    def index_publication(self, publication_id: str, text: str):
        embedding = embedding_service.encode(text)
        try:
            self.collection.upsert(
                ids=[publication_id],
                embeddings=[embedding],
                documents=[text],
            )
        except Exception as e:
            print(f"Error indexing publication: {e!r}")

    def delete_publication(self, publication_id: str) -> None:
        try:
            self.collection.delete(ids=[publication_id])
        except Exception as e:
            print(f"Error deleting publication {publication_id}: {e!r}")

    # ── read ─────────────────────────────────────────────────────────────────
    def indexed_documents(self) -> dict[str, str]:
        """Return {publication_id: indexed_text} for everything in the index."""
        try:
            data = self.collection.get(include=["documents"])
            ids = data.get("ids") or []
            docs = data.get("documents")
            docs = [] if docs is None else list(docs)
            return {pid: (docs[i] if i < len(docs) else "") or "" for i, pid in enumerate(ids)}
        except Exception as e:
            print(f"Error listing index: {e!r}")
            return {}

    def search(self, query: str, n_results: int = 20):
        embedding = embedding_service.encode(query, kind="query")
        try:
            count = self.collection.count()
            if count == 0:
                return {"ids": [[]], "distances": [[]]}
            return self.collection.query(
                query_embeddings=[embedding],
                n_results=min(n_results, count),
                include=["distances", "documents", "metadatas"],
            )
        except Exception as e:
            print(f"Error searching: {e!r}")
            return {"ids": [[]], "distances": [[]]}

    def recommend(self, publication_id: str, n_results: int = 5):
        try:
            count = self.collection.count()
            if count == 0:
                return []

            result = self.collection.get(ids=[publication_id], include=["embeddings"])

            # NOTE: Chroma returns embeddings as a numpy array. Never use
            # `not result["embeddings"]` on it -- that raises "truth value of an
            # array is ambiguous" and (previously) made every call return [].
            embeddings = result.get("embeddings") if result else None
            if embeddings is None or len(embeddings) == 0:
                return []

            embedding = embeddings[0]
            if hasattr(embedding, "tolist"):
                embedding = embedding.tolist()

            # Ask for one extra neighbour: the closest match is the publication itself.
            results = self.collection.query(
                query_embeddings=[embedding],
                n_results=min(n_results + 1, count),
            )

            recommended_ids = []
            if results and results.get("ids"):
                for pid in results["ids"][0]:
                    if pid != publication_id:
                        recommended_ids.append(pid)
            return recommended_ids[:n_results]
        except Exception as e:
            print(f"Error recommending: {e!r}")
            return []


vector_store = VectorStore()
