import sys
from pathlib import Path

import pymupdf
import pytest
from fastapi.testclient import TestClient

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from app import pipeline, semantic          # noqa: E402
from app.config import Settings             # noqa: E402
from app.main import create_app             # noqa: E402

USERS = {"admin": {"email": "admin@x.tn", "role": "ADMIN"}, "mod": {"email": "mod@x.tn", "role": "MODERATEUR"},
         "user": {"email": "u@x.tn", "role": "UTILISATEUR"}, "super": {"email": "s@x.tn", "role": "SUPER_ADMIN"},
         "chercheur": {"email": "c@x.tn", "role": "CHERCHEUR"}}


class FakeCore:
    """Remplace core-service (donnees fictives)."""
    data = {
        "chercheurs": [{"id": 1, "nom": "Ben Salah", "prenom": "Amira"}, {"id": 2, "nom": "Trabelsi", "prenom": "Karim"}],
        "domaines": [{"nom": "Intelligence artificielle", "description": "deep learning, neural networks, apprentissage"}],
        "publications": [{"id": 7, "titre": "Titre officiel de la fiche", "annee": 2024, "venue": "Revue X",
                          "motsCles": "stéganographie, ECG", "chercheurs": [{"id": 2, "nom": "Trabelsi", "prenom": "Karim"}]}],
    }

    def user(self, token):
        return USERS.get(token)

    def public(self, resource):
        return self.data.get(resource, [])


def make_pdf(title, body, abstract=None, keywords=None, resume=None, authors="Amira Ben Salah, Karim Trabelsi",
             pages=2, password=None):
    doc = pymupdf.open()
    for n in range(pages):
        page = doc.new_page()
        page.insert_text((60, 30), "Journal of Fictive Research", fontsize=8)
        page.insert_text((290, 825), str(n + 1), fontsize=8)
        if n == 0:
            page.insert_textbox((60, 60, 540, 120), title, fontsize=18)
            parts = [authors, "2025   doi: 10.1234/limtic.test"]
            if resume:
                parts += ["Résumé", resume]
            if abstract:
                parts += ["Abstract", abstract]
            if keywords:
                parts += [f"Keywords: {keywords}"]
            parts += ["1. Introduction", body]
            page.insert_textbox((60, 130, 540, 780), "\n".join(parts), fontsize=10)
        else:
            page.insert_textbox((60, 60, 540, 780),
                                f"{n + 1}. Section {n}\n{body}\nThe zebrafish keyword appears only on page {n + 1}.",
                                fontsize=10)
    options = {"encryption": pymupdf.PDF_ENCRYPT_AES_256, "user_pw": password, "owner_pw": password} if password else {}
    return doc.tobytes(**options)


class Api:
    def __init__(self, tmp_path):
        self.settings = Settings(data_dir=tmp_path, run_worker=False, rate_per_minute=100000, semantic_model="")
        self.app = create_app(self.settings, FakeCore())
        self.client = TestClient(self.app)

    @staticmethod
    def auth(who):
        return {"Authorization": f"Bearer {who}"} if who else {}

    def get(self, url, who=None, **params):
        return self.client.get(url, params=params, headers=self.auth(who))

    def send(self, method, url, who="admin", **kw):
        return self.client.request(method, url, headers=self.auth(who), **kw)

    def upload(self, content, name="a.pdf", **data):
        res = self.send("POST", "/api/documents", files=[("files", (name, content, "application/pdf"))], data=data)
        assert res.status_code == 201, res.text
        return res.json()["resultats"][0]

    def process(self, doc_id):
        pipeline.process(self.app.state.database, self.settings, self.app.state.core, doc_id)
        return self.get(f"/api/admin/documents/{doc_id}", "admin").json()

    def publish(self, content, visibility="PUBLIC", name="a.pdf", attest=True, **patch):
        doc_id = self.upload(content, name)["id"]
        doc = self.process(doc_id)
        assert doc["statut"] == "A_VERIFIER", doc
        body = {"visibilite": visibility, "attestation": attest, **patch}
        assert self.send("PATCH", f"/api/documents/{doc_id}", json=body).status_code == 200
        res = self.send("POST", f"/api/documents/{doc_id}/publish")
        assert res.status_code == 200, res.text
        return doc_id

    def ids(self, q="", who=None, **params):
        return [r["id"] for r in self.get("/api/search", who, q=q, **params).json()["resultats"]]


@pytest.fixture
def api(tmp_path):
    semantic.set_encoder(None)
    yield Api(tmp_path)
    semantic.set_encoder(None)
