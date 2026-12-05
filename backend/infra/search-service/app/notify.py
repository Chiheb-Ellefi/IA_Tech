"""E-mails : fin de traitement et alertes periodiques. Sans SMTP_HOST, rien n'est envoye."""
from datetime import datetime, timedelta, timezone
import logging
import smtplib
from email.message import EmailMessage

from . import db, search

log = logging.getLogger("search.notify")


def _send_email(settings, to_email: str, subject: str, body: str) -> bool:
    if not settings.smtp_host or "@" not in (to_email or ""):
        return False
    mail = EmailMessage()
    mail["From"], mail["To"] = settings.smtp_from, to_email
    mail["Subject"] = subject
    mail.set_content(body)
    try:
        with smtplib.SMTP(settings.smtp_host, settings.smtp_port, timeout=20) as server:
            if settings.smtp_user:
                server.starttls()
                server.login(settings.smtp_user, settings.smtp_password)
            server.send_message(mail)
        return True
    except (OSError, smtplib.SMTPException):
        log.warning("E-mail non envoyé vers %s", to_email, exc_info=True)
        return False


def processing_finished(database, settings, doc_id):
    if not settings.smtp_host:
        return
    with database.connect() as con:
        doc = con.execute("SELECT titre, statut, message, cree_par FROM documents WHERE id=?", (doc_id,)).fetchone()
    # TELEVERSE = nouvelle tentative prevue : on attend le resultat definitif.
    if not doc or doc["statut"] not in ("A_VERIFIER", "ECHEC") or "@" not in (doc["cree_par"] or ""):
        return
    ok = doc["statut"] == "A_VERIFIER"
    subject = "Document prêt à vérifier" if ok else "Échec du traitement d'un document"
    detail = "" if ok else f"\nCause : {doc['message']}"
    _send_email(
        settings,
        doc["cree_par"],
        subject,
        f"Document n° {doc_id} : {' '.join(doc['titre'].split())}{detail}\n",
    )


def send_alert_digest(settings, to_email: str, requete: str, docs: list[dict]) -> bool:
    lines = [f"Nouveaux documents correspondant à votre alerte « {requete} » :\n"]
    for d in docs[:10]:
        year = f" ({d['annee']})" if d.get("annee") else ""
        lines.append(f"- [{d.get('type', 'DOC')}]{year} {d['titre']} -> /documents/{d['id']}")
    subject = f"Alerte LIMTIC — {len(docs)} nouveau(x) document(s) pour « {requete} »"
    return _send_email(settings, to_email, subject, "\n".join(lines) + "\n")


def run_alerts(database, settings, force: bool = False) -> dict:
    """Execute les alertes dues (RS-29) et envoie les digests par e-mail."""
    now_dt = datetime.now(timezone.utc)
    now_iso = db.now()
    checked = sent = 0
    with database.connect() as con:
        rows = [dict(r) for r in con.execute("SELECT * FROM alertes ORDER BY id")]
        for a in rows:
            last_str = a.get("derniere_execution")
            if not force and last_str:
                try:
                    last_dt = datetime.fromisoformat(last_str)
                    if last_dt.tzinfo is None:
                        last_dt = last_dt.replace(tzinfo=timezone.utc)
                    period = timedelta(days=1 if (a.get("frequence") or "").upper() == "QUOTIDIEN" else 7)
                    if (now_dt - last_dt) < period:
                        continue
                except ValueError:
                    pass
            checked += 1
            since = last_str or a["cree_le"]
            fake_user = {"email": a["utilisateur"], "role": a.get("role") or "UTILISATEUR"}
            res = search.search(
                con, fake_user, settings, a["requete"],
                mode=a.get("mode"), size=20, snippets=False, correction=False,
            )
            doc_ids = [d["id"] for d in res["resultats"]]
            pub_dates = {}
            if doc_ids:
                marks = ",".join("?" * len(doc_ids))
                pub_dates = dict(con.execute(f"SELECT id, publie_le FROM documents WHERE id IN ({marks})", doc_ids))
            hits = [d for d in res["resultats"] if (pub_dates.get(d["id"]) or "") > since]
            if hits:
                if send_alert_digest(settings, a["utilisateur"], a["requete"], hits):
                    sent += 1
                    con.execute("UPDATE alertes SET derniere_execution=? WHERE id=?", (now_iso, a["id"]))
            elif force or last_str:
                con.execute("UPDATE alertes SET derniere_execution=? WHERE id=?", (now_iso, a["id"]))
    return {"checked": checked, "sent": sent}
