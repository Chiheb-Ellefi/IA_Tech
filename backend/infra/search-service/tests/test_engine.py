from datetime import date, timedelta

import pymupdf

from app import semantic
from conftest import make_pdf

BODY = ("This work studies convolutional neural networks for the segmentation of medical images. "
        "Our networks learn robust features from annotated scans and improve accuracy on public datasets. ") * 6
ABSTRACT = ("We present a segmentation method for brain glioma images based on convolutional neural networks. "
            "Experiments on public datasets show that the method improves accuracy and robustness.")


def article(title="Brain Glioma Segmentation with Convolutional Networks", **kw):
    kw.setdefault("abstract", ABSTRACT)
    kw.setdefault("keywords", "glioma, segmentation, deep learning")
    return make_pdf(title, kw.pop("body", BODY), **kw)


def secret(title="Confidential Quokka Report"):
    return make_pdf(title, "The quokka protocol is secret and never published anywhere. " * 20,
                    abstract="A private abstract about the quokka protocol, which must stay confidential for now.",
                    keywords="quokka, marsupialia", authors="Karim Trabelsi")


def test_extraction(api):
    doc = api.process(api.upload(article(resume="Nous présentons une méthode de segmentation des gliomes dans les "
                                 "images du cerveau avec des réseaux de neurones et des données publiques."))["id"])
    assert doc["statut"] == "A_VERIFIER" and doc["visibilite"] == "PRIVE"
    assert doc["titre"] == "Brain Glioma Segmentation with Convolutional Networks"
    assert doc["annee"] == 2025 and doc["doi"] == "10.1234/limtic.test" and doc["nb_pages"] == 2
    assert doc["resume_en"].startswith("We present") and doc["resume_fr"].startswith("Nous présentons")
    assert doc["mots_cles"] == ["glioma", "segmentation", "deep learning"]
    assert [a["chercheur_id"] for a in doc["auteurs"]] == [1, 2]
    assert doc["mots_cles_auto"] and doc["resume_auto"]
    assert doc["axes"][0]["nom"] == "Intelligence artificielle" and not doc["axes"][0]["valide"]
    with api.app.state.database.connect() as con:
        text = " ".join(r[0] for r in con.execute("SELECT texte FROM passages"))
    assert "Journal of Fictive Research" not in text          # en-tete repete supprime


def test_upload_controls_and_errors(api):
    assert "pas un PDF" in api.upload(b"MZ not a pdf")["erreur"]
    content = article()
    assert api.upload(content)["id"]
    assert "Doublon" in api.upload(content)["erreur"]
    locked = api.process(api.upload(article("Locked file title here", password="x"))["id"])
    assert locked["statut"] == "ECHEC" and "mot de passe" in locked["message"]
    broken = api.upload(b"%PDF-1.7 garbage")["id"]
    for _ in range(3):
        doc = api.process(broken)
    assert doc["statut"] == "ECHEC"
    assert api.send("POST", "/api/documents", who="user", files=[("files", ("a.pdf", content))]).status_code == 403
    assert api.send("POST", "/api/documents", who=None, files=[("files", ("a.pdf", content))]).status_code == 401


def test_search_language_features(api):
    glioma = api.publish(article())
    water = api.publish(article("Video Watermarking with Swin Transformers", keywords="watermarking, video",
                                abstract="A robust watermarking scheme protects video content against common attacks "
                                         "while keeping a high visual quality for viewers."), name="b.pdf")
    assert api.ids("glioma")[0] == glioma                      # le titre pese plus que le corps
    assert api.ids("tatouage vidéo") == [water]                # francais -> anglais par le lexique
    assert glioma in api.ids("CNN")                            # sigle -> forme longue
    assert api.ids("watermarking SAUF glioma") == [water]
    assert set(api.ids("glioma OU watermarking")) == {glioma, water}
    assert api.ids('"video content against"') == [water]
    assert api.ids("waterm*") == [water]
    assert api.ids("auteur:Trabelsi annee:2025") and not api.ids("annee:1999")
    for hostile in ['"', "AND OR NOT", "a* OR (", "titre:^ NEAR(", "-", "***"]:
        assert api.get("/api/search", q=hostile).status_code == 200, hostile
    typo = api.get("/api/search", q="watermraking").json()
    assert typo["corrigee"] == "watermarking" and typo["total"] == 1
    hit = api.get("/api/search", q="zebrafish").json()["resultats"][0]
    assert hit["extrait"]["page"] == 1 or hit["extrait"]["page"] == 2
    assert any(s["m"] and s["t"] == "zebrafish" for s in hit["extrait"]["segments"])
    facets = api.get("/api/search", q="").json()["facettes"]
    assert {"valeur": "ARTICLE", "nombre": 2} in facets["type"]
    assert api.get("/api/search/suggest", q="water").json()["suggestions"]
    assert "@article" in api.get("/api/search/export", q="glioma", format="bibtex").text
    assert "Glioma" in api.get("/api/search/export", q="glioma", format="csv").text


def test_confidentiality_no_leak(api):
    """Test bloquant du cahier (31.3) : zero fuite de document non autorise."""
    public = api.publish(article())
    private = api.publish(secret(), "PRIVE", "s.pdf")
    internal = api.publish(secret("Internal Wombat Notes"), "INTERNE", "i.pdf")
    draft = api.upload(secret("Draft Numbat Memo"), "d.pdf")["id"]
    api.process(draft)
    for who in (None, "user"):
        for q in ("", "quokka", "Confidential", "wombat", "numbat", "quokkka"):
            payload = api.get("/api/search", who, q=q).json()
            assert {r["id"] for r in payload["resultats"]} <= {public}
            text = str(payload["resultats"]) + str(payload["facettes"]) + str(payload["vouliez_vous_dire"]) + str(payload["corrigee"])
            assert "quokka" not in text.lower().replace("quokkka", "") and "wombat Notes" not in text
        sugg = api.get("/api/search/suggest", who, q="quok").json()
        assert sugg["suggestions"] == [] and sugg["vouliez_vous_dire"] is None
        for hidden in (private, internal, draft):
            for url in ("", "/similar", "/file", "/file-link"):
                assert api.get(f"/api/documents/{hidden}{url}", who).status_code == 404
        assert all(s["id"] == public for s in api.get(f"/api/documents/{public}/similar", who).json())
        assert "quokka" not in str(api.get("/api/themes", who).json()).lower()
        assert "quokka" not in api.get("/api/search/export", who).text.lower()
    assert api.ids("quokka", "mod") == [internal]
    assert set(api.ids("quokka", "admin")) == {private, internal}


def test_resume_only_and_rights(api):
    doc_id = api.upload(article())["id"]
    api.process(doc_id)
    res = api.send("PATCH", f"/api/documents/{doc_id}", json={"visibilite": "PUBLIC"})
    assert res.status_code == 400                              # attestation obligatoire
    api.send("PATCH", f"/api/documents/{doc_id}", json={"visibilite": "PUBLIC_RESUME"})
    api.send("POST", f"/api/documents/{doc_id}/publish")
    hit = api.get("/api/search", q="zebrafish").json()["resultats"][0]
    assert hit["extrait"]["source"] == "resume" and "zebrafish" not in str(hit["extrait"])
    assert not hit["telechargeable"]
    assert api.get(f"/api/documents/{doc_id}/file").status_code == 403


def test_embargo_download_withdraw_rebuild(api):
    past, future = (date.today() - timedelta(1)).isoformat(), (date.today() + timedelta(30)).isoformat()
    doc_id = api.publish(article(), "PRIVE", embargo_fin=future, visibilite_apres="PUBLIC")
    assert api.ids("glioma") == []
    api.send("PATCH", f"/api/documents/{doc_id}", json={"embargo_fin": past})
    assert api.ids("glioma") == [doc_id]
    url = api.get(f"/api/documents/{doc_id}/file-link").json()["url"]
    assert api.client.get(url).content.startswith(b"%PDF")
    api.send("PATCH", f"/api/documents/{doc_id}", json={"visibilite_apres": "PRIVE"})
    assert api.client.get(url.replace("sig=", "sig=0")).status_code == 404
    api.send("PATCH", f"/api/documents/{doc_id}", json={"visibilite_apres": "PUBLIC"})
    assert api.send("POST", "/api/admin/index/rebuild").json()["documents_indexes"] == 1
    api.send("DELETE", f"/api/documents/{doc_id}")
    assert api.ids("glioma") == [] and api.get(f"/api/documents/{doc_id}").status_code == 404
    api.send("POST", f"/api/documents/{doc_id}/publish")
    assert api.ids("glioma") == [doc_id]


def test_fiche_link_manual_edits_and_versions(api):
    doc_id = api.upload(article(), fiche_type="publication", fiche_id="7")["id"]
    doc = api.process(doc_id)
    assert doc["titre"] == "Titre officiel de la fiche" and doc["annee"] == 2024
    assert doc["ecarts"]["titre"]["extrait"].startswith("Brain Glioma")
    api.send("PATCH", f"/api/documents/{doc_id}", json={"titre": "Titre corrigé à la main"})
    api.send("POST", f"/api/documents/{doc_id}/reprocess")
    assert api.process(doc_id)["titre"] == "Titre corrigé à la main"
    res = api.send("POST", f"/api/documents/{doc_id}/versions", files={"file": ("v2.pdf", article("Second version"))})
    assert res.json()["version"] == 2
    doc = api.process(doc_id)
    assert [v["courant"] for v in doc["versions"]] == [1, 0] and doc["visibilite"] == "PRIVE"


def test_fiche_keeps_external_authors(api):
    from app.pipeline import fiche_values
    api.app.state.core.data = {"publications": [{"id": 1, "titre": "T", "auteursTexte": "K. Trabelsi, John Doe",
                                                 "chercheurs": [{"id": 2, "nom": "Trabelsi", "prenom": "Karim"}]}]}
    authors = fiche_values(api.app.state.core, "publication", 1)["auteurs"]
    assert [(a["nom"], a["chercheur_id"]) for a in authors] == [("K. Trabelsi", 2), ("John Doe", None)]


def test_lexicon_stats_themes(api):
    doc_id = api.publish(article(), axes=[{"nom": "Intelligence artificielle", "valide": True}])
    assert api.send("POST", "/api/admin/lexique", json={"terme": "tumeur", "variantes": ["glioma"]}).status_code == 201
    assert api.ids("tumeur") == [doc_id]
    assert api.send("POST", "/api/admin/lexique/depuis-publications").json()["crees"] == 2
    result = api.get("/api/search", q="glioma").json()
    api.client.post("/api/search/click", json={"requete_id": result["requete_id"], "document_id": doc_id})
    api.get("/api/search", q="introuvablexyz")
    stats = api.get("/api/admin/search/stats", "admin").json()
    assert stats["sans_resultat"][0]["texte"] == "introuvablexyz" and stats["taux_clic"] > 0
    axis = api.get("/api/themes").json()["axes"][0]
    assert axis["nombre"] == 1
    assert api.ids(axe="Intelligence artificielle") == [doc_id]
    assert api.get("/api/admin/search/stats", "mod").status_code == 403


def test_semantic_fusion_with_fake_encoder(api):
    """Verifie la fusion RRF et le filtrage ; ne mesure pas la qualite d'un vrai modele."""
    semantic.set_encoder(lambda texts: [[1.0, 0.0] if any(w in t.lower() for w in ("tumour", "glioma")) else [0.0, 1.0]
                                        for t in texts])
    glioma = api.publish(article())
    private = api.publish(secret("Hidden glioma tumour file"), "PRIVE", "s.pdf")
    result = api.get("/api/search", q="tumour", mode="semantic").json()
    assert [r["id"] for r in result["resultats"]] == [glioma] and private != glioma
    assert api.get("/api/search", q="segmentation").json()["mode"] == "hybrid"


def test_two_columns_hyphenation_and_ocr(tmp_path):
    from app import extraction
    pdf = pymupdf.open()
    page = pdf.new_page()
    page.insert_textbox((40, 100, 280, 700), "alpha first column starts here and talks about seg-\nmentation of images " * 4, fontsize=10)
    page.insert_textbox((320, 100, 560, 700), "omega second column comes after the first one " * 4, fontsize=10)
    pdf.save(tmp_path / "cols.pdf")
    raw, *_ = extraction.read_pages(tmp_path / "cols.pdf")
    text = " ".join(extraction.clean_pages(raw)[0])
    assert "segmentation" in text and text.rindex("alpha") < text.index("omega")
    import shutil
    if shutil.which("tesseract"):
        source = pymupdf.open()
        p = source.new_page()
        p.insert_textbox((50, 80, 550, 500), "Reconnaissance optique des caractères pour un document numérisé. " * 3, fontsize=16)
        scan = pymupdf.open()
        scan.new_page().insert_image(p.rect, pixmap=p.get_pixmap(dpi=200))
        scan.save(tmp_path / "scan.pdf")
        result = extraction.extract(str(tmp_path / "scan.pdf"))
        assert result["ocr"] and "optique" in result["passages"][0]["texte"]
