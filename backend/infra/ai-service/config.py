from pathlib import Path

from pydantic_settings import BaseSettings, SettingsConfigDict

BASE_DIR = Path(__file__).resolve().parent


class Settings(BaseSettings):
    APP_NAME: str = "ai-service"
    PORT: int = 8085

    # Résumé génératif (RS-31) : « ollama » = modèle local, rien ne quitte le serveur (§23.3) ;
    # « groq » = service en ligne, publications publiques seulement, après activation par le super-administrateur ;
    # « aucun » = fonction désactivée.
    LLM_PROVIDER: str = "ollama"
    OLLAMA_URL: str = "http://localhost:11434"
    OLLAMA_MODEL: str = "qwen3.5:2b"
    OLLAMA_TIMEOUT: int = 300

    GROQ_API_KEY: str = ""
    # Groq a retiré les modèles Llama 3.x le 16 août 2026 : modèles modifiables sans toucher au code.
    GROQ_MODEL: str = "openai/gpt-oss-120b"
    GROQ_FALLBACK_MODEL: str = "openai/gpt-oss-20b"

    # Vector store + embedding model. The path is anchored to this folder so the
    # same database is used no matter where uvicorn is launched from.
    CHROMA_DB_DIR: str = str(BASE_DIR / "chroma_db")
    # Modèle de représentation local et multilingue (français et anglais, RS-19).
    # Changer de modèle crée un nouvel index, rempli automatiquement au démarrage.
    MODEL_NAME: str = "intfloat/multilingual-e5-small"
    # Distance maximale (L2 au carré, vecteurs normalisés) pour qu'un résultat sémantique soit gardé ; vide = selon le modèle.
    SEARCH_MAX_DISTANCE: float | None = None

    # The Spring Boot monolith. The AI service pulls the publication list from its
    # public API so the vector index always mirrors the database.
    CORE_SERVICE_URL: str = "http://localhost:8082"
    SYNC_ON_STARTUP: bool = True

    # Browser origins allowed to call this service (comma-separated).
    CORS_ORIGINS: str = "http://localhost:4200,http://127.0.0.1:4200"

    model_config = SettingsConfigDict(
        env_file=str(BASE_DIR / ".env"),
        extra="ignore",
    )

    @property
    def cors_origins_list(self) -> list[str]:
        return [o.strip() for o in self.CORS_ORIGINS.split(",") if o.strip()]


settings = Settings()
