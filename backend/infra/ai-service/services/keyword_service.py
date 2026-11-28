from keybert import KeyBERT

from services.embedding_service import embedding_service


class KeywordService:
    def __init__(self):
        # Re-use the sentence-transformer that is already loaded for search,
        # instead of loading a second copy of the same model into memory.
        self.kw_model = KeyBERT(model=embedding_service.model)

    def extract_keywords(self, text: str, top_n: int = 8) -> list[str]:
        keywords = self.kw_model.extract_keywords(
            text, keyphrase_ngram_range=(1, 2), stop_words="english", top_n=top_n
        )
        return [kw[0] for kw in keywords]


keyword_service = KeywordService()
