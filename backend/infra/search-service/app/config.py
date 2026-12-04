"""Configuration par variables d'environnement (aucun service externe)."""
import os
import secrets
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PIPELINE_VERSION = "1.0"


class Settings:
    def __init__(self, **overrides):
        env = os.environ.get
        self.data_dir = Path(env("SEARCH_DATA_DIR", str(ROOT / "data")))
        self.core_url = env("CORE_URL", "http://localhost:8082").rstrip("/")
        self.cors_origins = env("CORS_ORIGINS", "http://localhost:4200,http://127.0.0.1:4200").split(",")
        self.max_file_mb = int(env("MAX_FILE_MB", "100"))
        self.extract_timeout = int(env("EXTRACT_TIMEOUT", "600"))
        # Roles (cote core-service) qui voient les documents « Interne ». CHERCHEUR est attribue par
        # l'administration ; UTILISATEUR est exclu par
        # defaut : l'inscription est libre, un compte ne prouve pas l'appartenance au laboratoire.
        self.internal_roles = set(env("INTERNAL_ROLES", "ADMIN,MODERATEUR,CHERCHEUR").split(","))
        self.rate_per_minute = int(env("RATE_PER_MINUTE", "240"))
        self.link_secret = env("SEARCH_LINK_SECRET") or secrets.token_hex(32)
        # DOCX : converti en PDF par LibreOffice ; vide = DOCX refuse.
        self.office_cmd = env("OFFICE_CMD", shutil.which("soffice") or "")
        # E-mail de fin de traitement ; desactive tant que SMTP_HOST est vide.
        self.smtp_host = env("SMTP_HOST", "")
        self.smtp_port = int(env("SMTP_PORT", "587"))
        self.smtp_user = env("SMTP_USER", "")
        self.smtp_password = env("SMTP_PASSWORD", "")
        self.smtp_from = env("SMTP_FROM", "") or self.smtp_user
        self.antivirus_cmd = env("ANTIVIRUS_CMD", "")          # ex. "clamdscan --no-summary"
        self.semantic_model = env("SEMANTIC_MODEL", "")        # ex. "intfloat/multilingual-e5-small"
        self.semantic_threshold = float(env("SEMANTIC_THRESHOLD", "0.80"))
        self.rrf_k = int(env("RRF_K", "60"))
        self.recency_bonus = float(env("RECENCY_BONUS", "0.0"))
        self.cross_encoder_model = env("CROSS_ENCODER_MODEL", "")
        self.ollama_url = env("OLLAMA_URL", "http://localhost:11434").rstrip("/")
        self.ollama_model = env("OLLAMA_MODEL", "")
        self.run_worker = env("RUN_WORKER", "1") == "1"
        # Ponderation des champs (cahier 26.2) : titre, mots-cles, resume, auteurs, texte, bibliographie
        self.weights = tuple(float(x) for x in env("FIELD_WEIGHTS", "3,2.5,2,2,1,0.2").split(","))
        for key, value in overrides.items():
            setattr(self, key, value)
        self.files_dir = self.data_dir / "files"      # hors de toute racine web
        self.db_path = self.data_dir / "search.db"
        self.files_dir.mkdir(parents=True, exist_ok=True)
