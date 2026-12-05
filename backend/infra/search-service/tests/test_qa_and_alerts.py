from conftest import make_pdf


def test_ask_corpus_returns_citations_and_refuses_when_absent_or_private(api):
    pub_id = api.publish(make_pdf(
        "Robust video watermarking",
        "Video watermarking uses spatiotemporal transformers and mosaic embedding. " * 25
    ), "PUBLIC")
    priv_id = api.publish(make_pdf(
        "Secret quantum secretkey",
        "Confidential quantum key distribution protocol. " * 25
    ), "PRIVE")

    # Question sur un sujet public -> synthèse extractive avec citation et avertissement
    res = api.client.post("/api/search/ask", json={"question": "spatiotemporal transformers watermarking"})
    assert res.status_code == 200
    body = res.json()
    assert body["mode"] == "extractif"
    assert "vérifier dans les sources" in body["avertissement"]
    assert any(c["document_id"] == pub_id for c in body["citations"])

    # Question sur un document PRIVE -> refus pour un visiteur anonyme (aucune fuite)
    refused = api.client.post("/api/search/ask", json={"question": "quantum key distribution"})
    assert refused.status_code == 200
    rbody = refused.json()
    assert rbody["mode"] == "refus"
    assert rbody["citations"] == []
    assert priv_id not in [c["document_id"] for c in rbody["citations"]]


def test_alerts_crud_and_isolation(api):
    assert api.get("/api/alertes").status_code == 401

    created = api.send("POST", "/api/alertes", who="user", json={"requete": "gliome IRM", "mode": "hybrid"})
    assert created.status_code == 201
    alerte_id = created.json()["id"]

    listed = api.get("/api/alertes", "user")
    assert listed.status_code == 200
    assert any(a["id"] == alerte_id and a["requete"] == "gliome IRM" for a in listed.json())

    # Un autre utilisateur ne voit pas et ne peut pas supprimer cette alerte
    assert api.get("/api/alertes", "chercheur").json() == []
    assert api.send("DELETE", f"/api/alertes/{alerte_id}", who="chercheur").status_code == 404

    assert api.send("DELETE", f"/api/alertes/{alerte_id}", who="user").status_code == 204
    assert api.get("/api/alertes", "user").json() == []
