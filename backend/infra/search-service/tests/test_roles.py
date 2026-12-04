from conftest import make_pdf


def test_super_admin_is_admin_and_researcher_sees_internal(api):
    assert api.get("/api/admin/documents", "super").status_code == 200
    assert api.get("/api/admin/documents", "chercheur").status_code == 403
    doc_id = api.publish(make_pdf("Internal note on video coding", "Internal text about video coding. " * 30), "INTERNE")
    assert doc_id in api.ids(who="chercheur")
    assert doc_id not in api.ids(who="user")


def test_researcher_can_deposit_edit_track_and_see_own_private_doc(api):
    pdf = make_pdf("Private draft on graph learning", "Graph neural networks and drug discovery. " * 30)
    # Simple user cannot upload
    res_user = api.send("POST", "/api/documents", who="user",
                        files=[("files", ("u.pdf", pdf, "application/pdf"))], data={"type": "ARTICLE"})
    assert res_user.status_code == 403

    # Chercheur uploads
    res = api.send("POST", "/api/documents", who="chercheur",
                   files=[("files", ("draft.pdf", pdf, "application/pdf"))], data={"type": "ARTICLE"})
    assert res.status_code == 201, res.text
    doc_id = res.json()["resultats"][0]["id"]

    # Chercheur tracks own uploads
    mine = api.get("/api/mes-documents", "chercheur")
    assert mine.status_code == 200
    assert any(d["id"] == doc_id for d in mine.json())
    assert api.get(f"/api/mes-documents/{doc_id}", "chercheur").status_code == 200

    # Processing -> A_VERIFIER
    api.process(doc_id)
    assert api.send("PATCH", f"/api/documents/{doc_id}", who="chercheur",
                    json={"titre": "Updated Graph Learning Title"}).status_code == 200
    # Chercheur cannot publish
    assert api.send("POST", f"/api/documents/{doc_id}/publish", who="chercheur").status_code == 403

    # Admin publishes as PRIVE
    assert api.send("POST", f"/api/documents/{doc_id}/publish", who="admin").status_code == 200
    # Chercheur cannot modify once published
    assert api.send("PATCH", f"/api/documents/{doc_id}", who="chercheur",
                    json={"titre": "Should fail"}).status_code == 403

    # Owner researcher sees own PRIVE document in search & detail, others (user/mod) do not
    assert doc_id in api.ids(q="graph", who="chercheur")
    assert api.get(f"/api/documents/{doc_id}", "chercheur").status_code == 200
    assert doc_id not in api.ids(q="graph", who="user")
    assert api.get(f"/api/documents/{doc_id}", "user").status_code == 404
    assert doc_id not in api.ids(q="graph", who="mod")

    # Researcher cannot edit admin's document
    admin_doc = api.upload(make_pdf("Admin only paper", "Admin text " * 30), "adm.pdf")["id"]
    api.process(admin_doc)
    assert api.send("PATCH", f"/api/documents/{admin_doc}", who="chercheur",
                    json={"titre": "Hijack"}).status_code == 403
    assert api.get(f"/api/mes-documents/{admin_doc}", "chercheur").status_code == 403


def test_engine_settings_reserved_to_super_admin(api):
    assert api.get("/api/admin/engine/settings", "admin").status_code == 403
    assert api.get("/api/admin/engine/settings", "chercheur").status_code == 403
    res = api.get("/api/admin/engine/settings", "super")
    assert res.status_code == 200
    body = res.json()
    assert len(body["weights"]) == 6

    payload = {
        "weights": [4.0, 2.5, 2.0, 2.0, 1.0, 0.2],
        "semantic_threshold": 0.75,
        "rrf_k": 45,
        "semantic_model": body["semantic_model"],
    }
    assert api.send("PUT", "/api/admin/engine/settings", who="admin", json=payload).status_code == 403
    updated = api.send("PUT", "/api/admin/engine/settings", who="super", json=payload)
    assert updated.status_code == 200
    assert updated.json()["rrf_k"] == 45
    assert updated.json()["weights"][0] == 4.0
