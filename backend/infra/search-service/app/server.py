"""Point d'entree : uvicorn app.server:app --port 8086"""
from .main import create_app

app = create_app()
