from app import pipeline, semantic
from conftest import make_pdf


def test_by_fiche_endpoint_respects_visibility(api):
    pdf = make_pdf("Linked publication PDF", "Content about deep learning in medical imaging. " * 25)
    doc_id = api.upload(pdf, "linked.pdf", type="ARTICLE", fiche_type="publication", fiche_id="7")["id"]
    api.process(doc_id)

    # Non publié -> invisible
    assert api.get("/api/documents/by-fiche/publication/7").json() == []

    # Publié en INTERNE -> visible uniquement pour le chercheur, pas pour le visiteur anonyme
    assert api.send("PATCH", f"/api/documents/{doc_id}", json={"visibilite": "INTERNE"}).status_code == 200
    assert api.send("POST", f"/api/documents/{doc_id}/publish").status_code == 200
    assert api.get("/api/documents/by-fiche/publication/7").json() == []
    assert [d["id"] for d in api.get("/api/documents/by-fiche/publication/7", "chercheur").json()] == [doc_id]

    # Passé en PUBLIC -> visible pour tous
    assert api.send("PATCH", f"/api/documents/{doc_id}", json={"visibilite": "PUBLIC", "attestation": True}).status_code == 200
    assert [d["id"] for d in api.get("/api/documents/by-fiche/publication/7").json()] == [doc_id]


def test_batch_actions_visibility_publish_withdraw(api):
    d1 = api.upload(make_pdf("Batch doc one", "First document text. " * 25), "b1.pdf")["id"]
    d2 = api.upload(make_pdf("Batch doc two", "Second document text. " * 25), "b2.pdf")["id"]
    api.process(d1)
    api.process(d2)

    vis = api.send("POST", "/api/admin/documents/batch", json={"ids": [d1, d2], "action": "visibility", "visibilite": "INTERNE"})
    assert vis.status_code == 200
    assert vis.json() == {"ok": [d1, d2], "erreurs": []}

    pub = api.send("POST", "/api/admin/documents/batch", json={"ids": [d1, d2, 999999], "action": "publish"})
    assert pub.status_code == 200
    assert pub.json()["ok"] == [d1, d2]
    assert len(pub.json()["erreurs"]) == 1
    assert d1 in api.ids(who="chercheur") and d2 in api.ids(who="chercheur")

    wdr = api.send("POST", "/api/admin/documents/batch", json={"ids": [d1, d2], "action": "withdraw"})
    assert wdr.status_code == 200
    assert api.ids(who="chercheur") == []


def test_resume_skips_extraction_after_enrichment_failure(api, monkeypatch):
    doc_id = api.upload(make_pdf("Resumable paper", "Resumable pipeline text. " * 25), "res.pdf")["id"]
    calls = {"extract": 0}
    real_extract = pipeline.run_extraction

    def tracked_extract(*args, **kwargs):
        calls["extract"] += 1
        return real_extract(*args, **kwargs)

    def failing_encode(*args, **kwargs):
        raise RuntimeError("Simulated encoder outage")

    monkeypatch.setattr(pipeline, "run_extraction", tracked_extract)
    monkeypatch.setattr(semantic, "encode_passages", failing_encode)

    # 1er essai : extraction réussit, enrichissement échoue
    pipeline.process(api.app.state.database, api.settings, api.app.state.core, doc_id)
    assert calls["extract"] == 1
    row = api.get(f"/api/admin/documents/{doc_id}", "admin").json()
    assert row["etape"] == "EXTRACTION"

    # Rétablissement + reprise : run_extraction ne doit PAS être rappelé
    monkeypatch.setattr(semantic, "encode_passages", lambda *a, **kw: None)
    assert api.send("POST", f"/api/documents/{doc_id}/reprocess").status_code == 200
    pipeline.process(api.app.state.database, api.settings, api.app.state.core, doc_id)
    assert calls["extract"] == 1
    row2 = api.get(f"/api/admin/documents/{doc_id}", "admin").json()
    assert row2["statut"] == "A_VERIFIER"
    assert row2["etape"] == "TERMINE"
