from pathlib import Path

from pydantic_settings import BaseSettings, SettingsConfigDict

BASE_DIR = Path(__file__).resolve().parent


class Settings(BaseSettings):
    APP_NAME: str = "ai-service"
    PORT: int = 8085

    # Groq : résumé génératif optionnel des PDF de publications publiques (activé par le super-administrateur).
    GROQ_API_KEY: str = ""
    # Groq a retiré les modèles Llama 3.x le 16 août 2026 : modèles modifiables sans toucher au code.
    GROQ_MODEL: str = "openai/gpt-oss-120b"
    GROQ_FALLBACK_MODEL: str = "openai/gpt-oss-20b"

    # Vector store + embedding model. The path is anchored to this folder so the
    # same database is used no matter where uvicorn is launched from.
    CHROMA_DB_DIR: str = str(BASE_DIR / "chroma_db")
    MODEL_NAME: str = "all-MiniLM-L6-v2"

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
