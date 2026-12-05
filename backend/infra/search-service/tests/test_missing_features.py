import smtplib

from conftest import make_pdf

from app import semantic


def test_annexes_upload_download_delete_and_confidentiality(api):
    res = api.send(
        "POST",
        "/api/documents",
        who="chercheur",
        files=[("files", ("article.pdf", make_pdf("Dataset paper", "Biomedical dataset description. " * 20), "application/pdf"))],
        data={"visibilite": "PUBLIC_RESUME", "attestation": "false"},
    )
    assert res.status_code == 201
    doc_id = res.json()["resultats"][0]["id"]
    api.process(doc_id)

    up = api.send(
        "POST",
        f"/api/documents/{doc_id}/annexes",
        who="chercheur",
        files={"file": ("dataset.csv", b"col1,col2\n1,2\n", "text/csv")},
    )
    assert up.status_code == 201, up.text
    annexe_id = up.json()["id"]

    assert api.send(
        "PATCH",
        f"/api/documents/{doc_id}",
        who="chercheur",
        json={"visibilite": "PUBLIC_RESUME", "attestation": False},
    ).status_code == 200
    mine = api.get(f"/api/mes-documents/{doc_id}", "chercheur").json()
    assert [a["nom_origine"] for a in mine["annexes"]] == ["dataset.csv"]

    assert api.send("POST", f"/api/documents/{doc_id}/publish", who="admin").status_code == 200

    # PUBLIC_RESUME : le visiteur anonyme ne doit ni voir ni télécharger l'annexe
    pub_resp = api.get(f"/api/documents/{doc_id}")
    assert pub_resp.status_code == 200, pub_resp.text
    pub_detail = pub_resp.json()
    assert pub_detail["annexes"] == []
    assert api.get(f"/api/documents/{doc_id}/annexes/{annexe_id}").status_code == 403

    # Passage en PUBLIC avec attestation -> annexe visible et téléchargeable
    assert api.send(
        "PATCH",
        f"/api/documents/{doc_id}",
        who="admin",
        json={"visibilite": "PUBLIC", "attestation": True},
    ).status_code == 200
    pub_detail = api.get(f"/api/documents/{doc_id}").json()
    assert len(pub_detail["annexes"]) == 1
    dl = api.get(f"/api/documents/{doc_id}/annexes/{annexe_id}")
    assert dl.status_code == 200
    assert dl.content == b"col1,col2\n1,2\n"

    # Suppression par l'auteur autorisée (et refusée à un tiers non-admin)
    assert api.send("DELETE", f"/api/documents/{doc_id}/annexes/{annexe_id}", who="user").status_code == 403
    assert api.send("DELETE", f"/api/documents/{doc_id}/annexes/{annexe_id}", who="chercheur").status_code == 204
    assert api.get(f"/api/documents/{doc_id}").json()["annexes"] == []


def test_thematic_map_clusters_and_no_private_leak(api):
    pub_id = api.publish(
        make_pdf("Neural ECG Classifier", "Deep learning neural networks for arrhythmia detection. " * 20),
        "PUBLIC",
        annee=2025,
        axes=[{"nom": "Intelligence artificielle", "score": 0.9, "valide": True}],
    )
    api.publish(
        make_pdf("Secret Quantum Vault", "Confidential lattice cryptography protocol. " * 20),
        "PRIVE",
        annee=2024,
        axes=[{"nom": "Quantique Confidentiel", "score": 0.95, "valide": True}],
    )

    anon = api.get("/api/themes/carte")
    assert anon.status_code == 200
    clusters = {c["nom"]: c for c in anon.json()["clusters"]}
    assert "Intelligence artificielle" in clusters
    assert clusters["Intelligence artificielle"]["nombre"] == 1
    assert {"annee": 2025, "nombre": 1} in clusters["Intelligence artificielle"]["evolution"]
    assert clusters["Intelligence artificielle"]["exemples"][0]["id"] == pub_id
    assert "Quantique Confidentiel" not in clusters

    adm = api.get("/api/themes/carte", "admin").json()
    assert "Quantique Confidentiel" in {c["nom"]: c for c in adm["clusters"]}


def test_recency_bonus_and_cross_encoder_reranking(api):
    old_id = api.publish(
        make_pdf(
            "Biometric template protection",
            ("biometric template " * 4) + "classic protection method overview. " * 10,
            abstract="Biometric template protection scheme using classical cryptographic transforms.",
            keywords="biometric template, security",
        ),
        "PUBLIC",
        annee=2018,
    )
    new_id = api.publish(
        make_pdf(
            "Neural system security overview",
            "Architecture for neural signal processing and biometric template matching in edge devices. " * 10,
        ),
        "PUBLIC",
        annee=2025,
    )

    base = api.ids("biometric template")
    assert base == [old_id, new_id]

    # Bonus de récence activé par SUPER_ADMIN -> propulse 2025 en tête
    upd = api.send(
        "PUT",
        "/api/admin/engine/settings",
        who="super",
        json={
            "weights": [3.0, 2.5, 2.0, 1.5, 1.5, 1.0],
            "semantic_threshold": 0.35,
            "rrf_k": 60,
            "semantic_model": "",
            "recency_bonus": 9.0,
            "cross_encoder_model": "",
        },
    )
    assert upd.status_code == 200
    boosted = api.get("/api/search", "user", q="biometric template").json()
    assert [r["id"] for r in boosted["resultats"]] == [new_id, old_id]
    assert "recence" in boosted["resultats"][0]["pourquoi"]["scores"]

    # Cross-encoder reranking (RS-30) : on remet recency_bonus à 0 et on teste un reranker factice
    api.send(
        "PUT",
        "/api/admin/engine/settings",
        who="super",
        json={
            "weights": [3.0, 2.5, 2.0, 1.5, 1.5, 1.0],
            "semantic_threshold": 0.35,
            "rrf_k": 60,
            "semantic_model": "",
            "recency_bonus": 0.0,
            "cross_encoder_model": "fake-cross-encoder",
        },
    )
    try:
        semantic.set_reranker(
            lambda _q, texts: [0.1 if "Neural system" in t else 0.95 for t in texts]
        )
        reranked = api.get("/api/search", "user", q="biometric template").json()
        assert [r["id"] for r in reranked["resultats"]] == [old_id, new_id]
        assert "reclassement" in reranked["resultats"][0]["pourquoi"]["scores"]
    finally:
        semantic.set_reranker(None)


def test_run_alerts_sends_email_digest_for_new_matching_docs(api, monkeypatch):
    sent_messages = []

    class FakeSMTP:
        def __init__(self, host, port, timeout=20):
            self.host, self.port = host, port

        def __enter__(self):
            return self

        def __exit__(self, *args):
            return False

        def starttls(self):
            pass

        def login(self, user, pwd):
            pass

        def send_message(self, msg):
            sent_messages.append(msg)

    monkeypatch.setattr(smtplib, "SMTP", FakeSMTP)

    res = api.send("POST", "/api/alertes", who="user", json={"requete": "federated learning", "frequence": "HEBDO"})
    assert res.status_code == 201
    alerte_id = res.json()["id"]
    with api.app.state.database.connect() as con:
        con.execute("UPDATE alertes SET cree_le='2020-01-01T00:00:00+00:00' WHERE id=?", (alerte_id,))

    api.publish(
        make_pdf("Federated Learning Healthcare", "Privacy-preserving federated learning across hospitals. " * 20),
        "PUBLIC",
    )
    api.publish(
        make_pdf("Private Federated Draft", "Secret federated learning notes not for users. " * 20),
        "PRIVE",
    )

    api.settings.smtp_host = "smtp.local"
    run1 = api.send("POST", "/api/admin/alertes/run", who="admin")
    assert run1.status_code == 200
    assert run1.json() == {"checked": 1, "sent": 1}
    assert len(sent_messages) == 1
    body = sent_messages[0].get_content()
    assert sent_messages[0]["To"] == "u@x.tn"
    assert "Federated Learning Healthcare" in body
    assert "Private Federated Draft" not in body

    # Seconde exécution sans nouveaux documents : aucun nouvel e-mail envoyé
    run2 = api.send("POST", "/api/admin/alertes/run", who="admin")
    assert run2.status_code == 200
    assert run2.json() == {"checked": 1, "sent": 0}
    assert len(sent_messages) == 1
