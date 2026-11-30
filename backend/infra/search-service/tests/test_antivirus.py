import sys

from conftest import make_pdf


def pdf(title):
    return make_pdf(title, "Harmless content about image processing. " * 30)


def test_antivirus_accepts_rejects_and_fails_closed(api, tmp_path):
    scanner = tmp_path / "scan.py"
    scanner.write_text("import sys\nsys.exit(1 if b'EVIL' in open(sys.argv[1], 'rb').read() else 0)\n")
    api.settings.antivirus_cmd = f"{sys.executable} {scanner}"
    assert api.upload(pdf("A perfectly clean document"))["id"]
    assert "antivirus" in api.upload(pdf("Another document title") + b"\n%EVIL")["erreur"]
    scanner.write_text("import sys\nsys.exit(2)\n")
    assert "indisponible" in api.upload(pdf("Fourth document title"))["erreur"]
    api.settings.antivirus_cmd = "/commande/inexistante"
    assert "indisponible" in api.upload(pdf("Third document title"))["erreur"]


def test_author_filter_works_without_query(api):
    """Utilisé par l'onglet « Documents » du profil chercheur."""
    doc_id = api.publish(pdf("Segmentation of medical images"), auteurs=[{"nom": "Amine Ben Salah", "role": "auteur"}])
    assert api.ids(auteur="Amine Ben Salah", taille=50, tri="annee") == [doc_id]
    assert api.ids(auteur="Personne Inconnue") == []
