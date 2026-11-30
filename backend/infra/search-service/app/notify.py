"""E-mail au deposant a la fin du traitement. Sans SMTP_HOST, rien n'est envoye."""
import logging
import smtplib
from email.message import EmailMessage

log = logging.getLogger("search.notify")


def processing_finished(database, settings, doc_id):
    if not settings.smtp_host:
        return
    with database.connect() as con:
        doc = con.execute("SELECT titre, statut, message, cree_par FROM documents WHERE id=?", (doc_id,)).fetchone()
    # TELEVERSE = nouvelle tentative prevue : on attend le resultat definitif.
    if not doc or doc["statut"] not in ("A_VERIFIER", "ECHEC") or "@" not in (doc["cree_par"] or ""):
        return
    ok = doc["statut"] == "A_VERIFIER"
    mail = EmailMessage()
    mail["From"], mail["To"] = settings.smtp_from, doc["cree_par"]
    mail["Subject"] = "Document prêt à vérifier" if ok else "Échec du traitement d'un document"
    detail = "" if ok else f"\nCause : {doc['message']}"
    mail.set_content(f"Document n° {doc_id} : {' '.join(doc['titre'].split())}{detail}\n")
    try:
        with smtplib.SMTP(settings.smtp_host, settings.smtp_port, timeout=20) as server:
            if settings.smtp_user:
                server.starttls()
                server.login(settings.smtp_user, settings.smtp_password)
            server.send_message(mail)
    except (OSError, smtplib.SMTPException):
        log.warning("E-mail non envoyé pour le document %s", doc_id, exc_info=True)   # le traitement reste valide
