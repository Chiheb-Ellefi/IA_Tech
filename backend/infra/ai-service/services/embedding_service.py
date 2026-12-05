from sentence_transformers import SentenceTransformer

from config import settings


class EmbeddingService:
    def __init__(self):
        self.model = SentenceTransformer(settings.MODEL_NAME)
        # Les modèles E5 attendent les préfixes « query: » et « passage: ».
        self.e5 = "e5" in settings.MODEL_NAME.lower()

    def encode(self, text: str, kind: str = "passage") -> list[float]:
        if self.e5:
            text = f"{kind}: {text}"
        return self.model.encode(text, normalize_embeddings=True).tolist()


embedding_service = EmbeddingService()
