"""Conversion DOCX vers PDF par LibreOffice : la suite du traitement ne manipule que des PDF."""
import shlex
import subprocess
import tempfile
import zipfile
from pathlib import Path

from fastapi import HTTPException


def is_docx(path):
    try:
        with zipfile.ZipFile(path) as archive:
            return "word/document.xml" in archive.namelist()
    except (OSError, zipfile.BadZipFile):
        return False


def to_pdf(command, source, target):
    if not command:
        raise HTTPException(400, "DOCX non pris en charge sur ce serveur (LibreOffice absent) : déposez un PDF.")
    with tempfile.TemporaryDirectory() as tmp:
        # Profil propre : la conversion fonctionne même si LibreOffice est déjà ouvert.
        profile = Path(tmp, "profil").as_uri()
        try:
            subprocess.run([*shlex.split(command), f"-env:UserInstallation={profile}", "--headless",
                            "--convert-to", "pdf", "--outdir", tmp, str(source)], capture_output=True, timeout=120)
        except (OSError, subprocess.TimeoutExpired):
            raise HTTPException(503, "Conversion du DOCX indisponible.")
        result = Path(tmp, Path(source).stem + ".pdf")
        if not result.exists():
            raise HTTPException(400, "Le fichier DOCX n'a pas pu être converti.")
        target.write_bytes(result.read_bytes())
