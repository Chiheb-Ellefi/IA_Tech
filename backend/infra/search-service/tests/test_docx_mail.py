import io
import shutil
import smtplib
import zipfile

import pytest


def docx(*paragraphs):
    body = "".join(f"<w:p><w:r><w:t>{p}</w:t></w:r></w:p>" for p in paragraphs)
    files = {
        "[Content_Types].xml": '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
        '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
        '<Override PartName="/word/document.xml" ContentType='
        '"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>',
        "_rels/.rels": '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
        '<Relationship Id="r1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument"'
        ' Target="word/document.xml"/></Relationships>',
        "word/document.xml": '<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">'
        f"<w:body>{body}</w:body></w:document>",
    }
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w") as archive:
        for name, content in files.items():
            archive.writestr(name, content)
    return buffer.getvalue()


def test_invalid_docx_refused(api):
    assert "DOCX valide" in api.upload(b"not a zip", name="a.docx")["erreur"]
    assert not list(api.settings.files_dir.iterdir())


@pytest.mark.skipif(not shutil.which("soffice"), reason="LibreOffice absent")
def test_docx_is_converted_and_indexed(api):
    content = docx("Watermarking of video streams", *["We study robust watermarking of compressed video."] * 20)
    doc_id = api.upload(content, name="these.docx")["id"]
    assert api.process(doc_id)["statut"] == "A_VERIFIER"
    assert [p.suffix for p in api.settings.files_dir.iterdir()] == [".pdf"]
    assert "Doublon" in api.upload(content, name="copie.docx")["erreur"]


def test_mail_sent_once_processing_ends_and_failure_is_harmless(api, monkeypatch):
    from conftest import make_pdf
    sent = []

    class Server:
        def __init__(self, *args, **kwargs): pass
        def __enter__(self): return self
        def __exit__(self, *args): return False
        def send_message(self, mail): sent.append(mail)

    api.settings.smtp_host, api.settings.smtp_from = "smtp.test", "labo@example.org"
    monkeypatch.setattr(smtplib, "SMTP", Server)
    api.process(api.upload(make_pdf("First mail document", "Some text about vision. " * 30))["id"])
    assert [m["Subject"] for m in sent] == ["Document prêt à vérifier"]

    def broken(*args, **kwargs):
        raise OSError("down")

    monkeypatch.setattr(smtplib, "SMTP", broken)
    doc = api.process(api.upload(make_pdf("Second mail document", "Other text about networks. " * 30))["id"])
    assert doc["statut"] == "A_VERIFIER"
