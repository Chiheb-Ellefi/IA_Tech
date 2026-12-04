from keybert import KeyBERT
from sklearn.feature_extraction.text import ENGLISH_STOP_WORDS

from services.embedding_service import embedding_service

# Mots vides français : les publications du laboratoire sont en français et en anglais.
FRENCH_STOP_WORDS = set("""
a afin ai ainsi alors au aucun aussi autre aux avec avoir bien c ce cela ces cet cette ceux chaque comme
comment d dans de des deux donc dont du elle elles en encore entre est et etc été être eux fait faire il ils
je l la le les leur leurs lors lui m ma mais me même mes moins mon n ne ni nos notre nous on ont ou où par
parmi pas peu peut plus pour pourquoi qu quand que quel quelle quelles quels qui sa sans se selon ses si
son sont sous sur ta te tes ton tous tout toute toutes très tu un une vers via vos votre vous y à ça ès
article approche méthode résultats proposons proposé proposée présente présentons travail papier
""".split())
STOP_WORDS = sorted(FRENCH_STOP_WORDS | set(ENGLISH_STOP_WORDS))


class KeywordService:
    def __init__(self):
        # Re-use the sentence-transformer that is already loaded for search,
        # instead of loading a second copy of the same model into memory.
        self.kw_model = KeyBERT(model=embedding_service.model)

    def extract_keywords(self, text: str, top_n: int = 8) -> list[str]:
        keywords = self.kw_model.extract_keywords(
            text, keyphrase_ngram_range=(1, 2), stop_words=STOP_WORDS, top_n=top_n,
            use_mmr=True, diversity=0.5,   # évite huit variantes du même mot-clé
        )
        return [kw[0] for kw in keywords]


keyword_service = KeywordService()
