from conftest import make_pdf


def test_super_admin_is_admin_and_researcher_sees_internal(api):
    assert api.get("/api/admin/documents", "super").status_code == 200
    assert api.get("/api/admin/documents", "chercheur").status_code == 403
    doc_id = api.publish(make_pdf("Internal note on video coding", "Internal text about video coding. " * 30), "INTERNE")
    assert doc_id in api.ids(who="chercheur")
    assert doc_id not in api.ids(who="user")
