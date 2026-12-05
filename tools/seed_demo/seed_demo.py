#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Remplit le site LIMTIC avec des données de démonstration FICTIVES, via l'API (aucune dépendance à installer).

    python3 tools/seed_demo/seed_demo.py                 # backend sur http://localhost:8082
    python3 tools/seed_demo/seed_demo.py --no-photos     # sans images générées
    python3 tools/seed_demo/seed_demo.py --dry-run       # se connecte et lit, mais n'écrit rien

Le script peut être relancé : ce qui existe déjà (même nom, même titre) est ignoré.
Les images (portraits, photos d'événements) sont générées avec Pillow s'il est installé
(pip install pillow), sinon elles sont simplement omises.
"""
import argparse
import datetime as dt
import getpass
import io
import json
import os
import sys
import urllib.error
import urllib.request
import uuid

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import demo_data as D  # noqa: E402


# ───────────────────────────── client HTTP minimal ─────────────────────────────
class Api:
    def __init__(self, base, dry=False):
        self.base = base.rstrip("/")
        self.token = None
        self.dry = dry
        self.fake_id = 0

    def _call(self, method, path, body=None, data=None, headers=None):
        h = dict(headers or {})
        if self.token:
            h["Authorization"] = "Bearer " + self.token
        if body is not None:
            data = json.dumps(body).encode("utf-8")
            h["Content-Type"] = "application/json"
        req = urllib.request.Request(self.base + path, data=data, method=method, headers=h)
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                raw = r.read()
                return json.loads(raw) if raw else None
        except urllib.error.HTTPError as e:
            detail = e.read().decode("utf-8", "replace")[:300]
            raise RuntimeError("%s %s -> %s %s" % (method, path, e.code, detail))

    def get(self, path):
        return self._call("GET", path)

    def send(self, method, path, body):
        if self.dry:
            self.fake_id += 1
            return {"id": self.fake_id}
        return self._call(method, path, body=body)

    def post(self, path, body):
        return self.send("POST", path, body)

    def put(self, path, body):
        return self.send("PUT", path, body)

    def multipart(self, path, filename, content, mime):
        if self.dry:
            return {"fileDownloadUri": "http://dry-run/" + filename, "fileName": filename, "id": 0}
        boundary = "----seed" + uuid.uuid4().hex
        head = ('--%s\r\nContent-Disposition: form-data; name="file"; filename="%s"\r\n'
                "Content-Type: %s\r\n\r\n" % (boundary, filename, mime)).encode("utf-8")
        payload = head + content + ("\r\n--%s--\r\n" % boundary).encode("utf-8")
        return self._call("POST", path, data=payload,
                          headers={"Content-Type": "multipart/form-data; boundary=" + boundary})

    def login(self, email, password):
        res = self._call("POST", "/api/v1/auth/login", body={"email": email, "password": password})
        self.token = res["token"]


# ───────────────────────────── utilitaires ─────────────────────────────
STATS = {}


def count(label, ok=True):
    k = STATS.setdefault(label, [0, 0, 0])  # créés, ignorés, erreurs
    k[0 if ok is True else (1 if ok == "skip" else 2)] += 1


def safe(label, fn):
    try:
        r = fn()
        count(label, True if r is not None else "skip")
        return r
    except Exception as e:  # on continue : une erreur isolée ne doit pas bloquer le reste
        count(label, False)
        print("  ! %s : %s" % (label, e))
        return None


def fold(s):
    import unicodedata
    return "".join(c for c in unicodedata.normalize("NFD", (s or "").lower()) if unicodedata.category(c) != "Mn").strip()


def date_of(t):
    return dt.date(t[0], t[1], t[2]).isoformat()


def fake_cin(n):
    return "99%06d" % (100000 + n * 7919 % 899999)  # préfixe 99 : numéro manifestement inventé


def fake_phone(n):
    return "+216 71 %03d %03d" % (200 + n * 13 % 700, 100 + n * 37 % 800)


try:
    from PIL import Image, ImageDraw, ImageFont
    HAVE_PIL = True
except ImportError:
    HAVE_PIL = False


def _font(size):
    for name in ("DejaVuSans-Bold.ttf", "Arial Bold.ttf", "arialbd.ttf", "LiberationSans-Bold.ttf"):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            continue
    return ImageFont.load_default()


PALETTE = [(46, 125, 50), (23, 95, 130), (16, 53, 122), (30, 146, 109), (24, 138, 138), (78, 167, 46)]


def avatar_png(initials, i):
    img = Image.new("RGB", (400, 400), PALETTE[i % len(PALETTE)])
    d = ImageDraw.Draw(img)
    f = _font(150)
    w = d.textlength(initials, font=f)
    d.text(((400 - w) / 2, 110), initials, fill="white", font=f)
    out = io.BytesIO()
    img.save(out, "PNG")
    return out.getvalue()


def photo_png(title, i, n):
    img = Image.new("RGB", (1200, 700), PALETTE[(i + n) % len(PALETTE)])
    d = ImageDraw.Draw(img)
    for k in range(8):  # motif discret
        d.ellipse((100 + k * 130, 60 + (k % 3) * 40, 260 + k * 130, 220 + (k % 3) * 40), outline=(255, 255, 255), width=3)
    f = _font(48)
    words, line, lines = title.split(), "", []
    for w in words:
        if d.textlength(line + " " + w, font=f) > 1000:
            lines.append(line)
            line = w
        else:
            line = (line + " " + w).strip()
    lines.append(line)
    y = 330
    for ln in lines[:3]:
        d.text((100, y), ln, fill="white", font=f)
        y += 62
    out = io.BytesIO()
    img.save(out, "PNG")
    return out.getvalue()


# ───────────────────────────── étapes ─────────────────────────────
def seed_axes(api):
    existing = {fold(a["nom"]): a for a in api.get("/api/public/domaines")}
    ids = {}
    for key, (nom, desc) in D.AXES.items():
        hit = existing.get(fold(nom))
        if hit:
            ids[key] = hit["id"]
            continue
        r = safe("axes", lambda: api.post("/api/admin/domaines", {"nom": nom, "description": desc}))
        if r:
            ids[key] = r["id"]
    return ids


def seed_etablissements(api):
    existing = {fold(e["nom"]): e for e in api.get("/api/public/etablissements")}
    ids = []
    for nom, univ, ville in D.ETABLISSEMENTS:
        hit = existing.get(fold(nom))
        if hit:
            ids.append(hit["id"])
            continue
        r = safe("établissements", lambda: api.post("/api/admin/etablissements",
                                                    {"nom": nom, "universite": univ, "ville": ville}))
        ids.append(r["id"] if r else None)
    return ids


def seed_chercheurs(api, axes, etabs, photos, email_domain):
    existing = {(fold(c["nom"]), fold(c["prenom"])): c for c in api.get("/api/public/chercheurs")}
    ids = []
    for i, (nom, prenom, grade, cat, statut, spec, ax, bureau, entree, directeur, et, bio) in enumerate(D.CHERCHEURS):
        hit = existing.get((fold(nom), fold(prenom)))
        if hit:
            ids.append(hit["id"])
            count("chercheurs", "skip")
            continue
        slug = fold(prenom).replace(" ", "-") + "." + fold(nom).replace(" ", "-")
        q = (prenom + " " + nom).replace(" ", "+")
        body = {
            "nom": nom, "prenom": prenom, "email": "%s@%s" % (slug, email_domain), "telephone": fake_phone(i),
            "specialite": spec, "biographie": bio, "grade": grade, "categorie": cat, "statut": statut,
            "bureau": bureau, "dateEntree": "%d-09-01" % entree, "directeur": directeur,
            "domaineIds": [axes[a] for a in ax if a in axes], "etablissementId": etabs[et],
            "cin": fake_cin(i), "orcid": "0000-0000-%04d-%04d" % (1000 + i, 2000 + i * 3),
            "googleScholarUrl": "https://scholar.google.com/scholar?q=" + q,
            "researchGateUrl": "https://www.researchgate.net/search?q=" + q,
        }
        if statut == "RETRAITE":
            body["dateSortie"] = "2023-09-01"
        if directeur:
            body["motDirecteur"] = D.MOT_DIRECTEUR
        if photos:
            ini = (prenom[0] + nom.split()[-1][0]).upper()
            up = safe("photos", lambda: api.multipart("/api/files/upload", "avatar_%d.png" % i, avatar_png(ini, i), "image/png"))
            if up:
                body["photo"] = up["fileDownloadUri"]
        r = safe("chercheurs", lambda: api.post("/api/admin/chercheurs", body))
        ids.append(r["id"] if r else None)
    return ids


def student_body(api, t, kind, i, axes, etabs, ch, photos):
    if kind == "doctorant":
        nom, prenom, annee, sujet, dirs, ax, statut, sout, mention, et = t
        extra = {}
    else:
        nom, prenom, promo, sujet, dirs, ax, statut, sout, mention, et = t
        annee = int(promo[:4])
        extra = {"promotion": promo}
    body = {"nom": nom, "prenom": prenom, "anneePremiereInscription": annee, "sujet": sujet, "statut": statut,
            "axeId": axes.get(ax), "etablissementId": etabs[et],
            "encadrantIds": [ch[d] for d in dirs if ch[d]], "cin": fake_cin(100 + i + (50 if kind != "doctorant" else 0)),
            "email": "%s.%s@etudiant.demo.limtic.tn" % (fold(prenom), fold(nom).replace(" ", "-"))}
    body.update(extra)
    if sout:
        body["dateSoutenance"] = date_of(sout)
        body["mention"] = mention
    if photos:
        ini = (prenom[0] + nom[0]).upper()
        up = safe("photos", lambda: api.multipart("/api/files/upload", "stu_%s_%d.png" % (kind, i), avatar_png(ini, i + 2), "image/png"))
        if up:
            body["photo"] = up["fileDownloadUri"]
    return body


def seed_students(api, axes, etabs, ch, photos):
    for kind, data, listing, post in (("doctorant", D.DOCTORANTS, "/api/public/doctorants", "/api/admin/doctorants"),
                                      ("masterien", D.MASTERIENS, "/api/public/masteriens", "/api/admin/masteriens")):
        existing = {(fold(s["nom"]), fold(s["prenom"])) for s in api.get(listing)}
        for i, t in enumerate(data):
            if (fold(t[0]), fold(t[1])) in existing:
                count(kind + "s", "skip")
                continue
            body = student_body(api, t, kind, i, axes, etabs, ch, photos)
            safe(kind + "s", lambda: api.post(post, body))


def seed_publications(api, axes, ch):
    page = api.get("/api/public/publications")
    existing = {fold(p["titre"]) for p in (page if isinstance(page, list) else page.get("content", []))}
    for i, (titre, resume, typ, venue, annee, mois, index, impact, classement, source, editeur,
            internes, externes, ax, mots) in enumerate(D.PUBLICATIONS):
        if fold(titre) in existing:
            count("publications", "skip")
            continue
        noms = ["%s %s" % (D.CHERCHEURS[k][1], D.CHERCHEURS[k][0].title()) for k in internes]
        body = {
            "titre": titre, "resume": resume, "type": typ, "venue": venue, "annee": annee,
            "datePublication": dt.date(annee, mois, 15).isoformat(), "indexation": index, "estImpactee": impact,
            "classement": classement, "sourceClassement": source, "editeur": editeur,
            "auteursTexte": ", ".join(noms + ([externes] if externes else [])),
            "domaineId": axes.get(ax), "chercheurIds": [ch[k] for k in internes if ch[k]],
            "motsCles": mots, "citations": (annee % 7) * 3 + i % 5 * 2 + (0 if annee > 2025 else 4),
            "statut": "PUBLIE",
        }
        if typ in ("ARTICLE", "CONFERENCE"):
            body["doi"] = "10.9999/limtic.%d.%03d" % (annee, i + 1)  # préfixe de test : n'existe pas réellement
        safe("publications", lambda: api.post("/api/admin/publications", body))


def seed_evenements(api, photos):
    existing = {fold(e["titre"]) for e in api.get("/api/public/evenements")}
    today = dt.date.today()
    for i, (titre, typ, delta, duree, lieu, desc, prog, interv, avec_photos) in enumerate(D.EVENEMENTS):
        if fold(titre) in existing:
            count("événements", "skip")
            continue
        debut = today + dt.timedelta(days=delta)
        body = {"titre": titre, "type": typ, "dateDebut": debut.isoformat(),
                "dateFin": (debut + dt.timedelta(days=duree)).isoformat(), "annee": debut.year, "lieu": lieu,
                "description": desc, "programme": prog, "intervenants": interv, "organiseParLabo": i != 7,
                "organisateurs": "Laboratoire LIMTIC"}
        if photos and avec_photos and delta < 0:
            gallery = []
            for n in range(3):
                up = safe("photos", lambda: api.multipart("/api/files/upload", "evt_%d_%d.png" % (i, n),
                                                              photo_png(titre, i, n), "image/png"))
                if up:
                    gallery.append({"url": up["fileDownloadUri"],
                                    "legende": ["Ouverture de la journée", "Moment d'échange entre participants", "Session de présentations"][n]})
            body["photos"] = gallery
        safe("événements", lambda: api.post("/api/admin/evenements", body))


def seed_actualites_projets(api, axes):
    existing = {fold(a["titre"]) for a in api.get("/api/public/actualites")}
    for titre, cat, epingle, contenu in D.ACTUALITES:
        if fold(titre) in existing:
            count("actualités", "skip")
            continue
        safe("actualités", lambda: api.post("/api/moderateur/actualites",
                                            {"titre": titre, "contenu": contenu, "categorie": cat, "estEpingle": epingle}))
    existing = {fold(p["titre"]) for p in api.get("/api/public/projets-mis-en-avant")}
    for i, (titre, desc, ax) in enumerate(D.PROJETS_AVANT):
        if fold(titre) in existing:
            count("projets mis en avant", "skip")
            continue
        safe("projets mis en avant", lambda: api.post("/api/moderateur/projets-mis-en-avant",
                                                      {"titre": titre, "description": desc, "domaineId": axes.get(ax),
                                                       "ordre": i + 1, "actif": True}))


def seed_rapport(api, ch, annee, year_ref):
    def listing(path):
        try:
            return api.get(path) or []
        except Exception:
            return []

    have = {fold(c.get("reference")) for c in listing("/api/admin/report/conventions") if c.get("annee") == annee}
    for ref, typ, partenaire, objet in D.CONVENTIONS:
        if fold("%s-%d" % (ref, annee)) in have:
            continue
        safe("conventions", lambda: api.post("/api/admin/report/conventions",
                                             {"annee": annee, "reference": "%s-%d" % (ref, annee), "type": typ,
                                              "partenaire": partenaire, "objet": objet}))
    have = {fold(p.get("intitule")) for p in listing("/api/admin/report/projets")}
    for intitule, coord_idx, partenaire in D.PROJETS_RAPPORT:
        if fold(intitule) in have:
            continue
        c = D.CHERCHEURS[coord_idx]
        safe("projets (rapport)", lambda: api.post("/api/admin/report/projets",
                                                   {"intitule": intitule, "coordinateur": "%s %s" % (c[0], c[1]),
                                                    "annee": annee, "partenaire": partenaire}))
    have = {fold(b.get("description")) for b in listing("/api/admin/report/brevets")}
    for n, (typ, desc) in enumerate(D.BREVETS):
        if fold(desc) in have:
            continue
        safe("brevets", lambda: api.post("/api/admin/report/brevets",
                                         {"type": typ, "annee": annee, "reference": "TN%d%04d" % (annee, 117 + n),
                                          "description": desc}))
    have = {fold(h.get("titre")) for h in listing("/api/admin/report/habilitations")}
    for titre, tit, enc, univ in D.HABILITATIONS:
        if fold(titre) in have or not (ch[tit] and ch[enc]):
            continue
        safe("habilitations", lambda: api.post("/api/admin/report/habilitations",
                                               {"titre": titre, "titulaireId": ch[tit], "encadreurId": ch[enc],
                                                "annee": annee, "universite": univ}))
    # identité de la structure (F1)
    safe("identité (F1)", lambda: api.put("/api/admin/report/identite", {
        "fonctionAdministrative": "Directeur du laboratoire", "tel": "+216 71 000 000",
        "email": "contact@demo.limtic.tn"}))
    # campagne de l'année : budget (F18) et texte (F2)
    camp = None
    try:
        camp = api.get("/api/admin/report/campagnes/annee/%d" % annee)
    except Exception:
        camp = safe("campagnes", lambda: api.post("/api/admin/report/campagnes", {"annee": annee, "statut": "SAISIE_OUVERTE"}))
    if camp and camp.get("id"):
        cid = camp["id"]
        for rubrique, (dispo, engage) in D.BUDGET.items():
            safe("lignes de budget", lambda: api.put("/api/admin/report/campagnes/%d/budget" % cid,
                                                     {"rubrique": rubrique, "creditsDisponibles": dispo, "creditsEngages": engage}))
        safe("texte du rapport (F2)", lambda: api.put("/api/admin/report/campagnes/%d/texte" % cid, D.TEXTE_RAPPORT))


def csv_bytes(header, rows):
    def cell(v):
        v = "" if v is None else str(v)
        return '"%s"' % v.replace('"', '""') if (";" in v or '"' in v) else v
    lines = [";".join(header)] + [";".join(cell(v) for v in r) for r in rows]
    return ("\ufeff" + "\r\n".join(lines) + "\r\n").encode("utf-8")


def seed_soutenances(api):
    theses = csv_bytes(["titre", "annee_soutenance", "annee_premiere_inscription", "sujet", "encadrants"],
                       [(t, a, i, s, ";".join(e)) for t, a, i, s, e in D.THESES])
    masters = csv_bytes(["annee_soutenance", "annee_premiere_inscription", "sujet", "encadrants"],
                        [(a, i, t, ";".join(e)) for t, a, i, e in D.MASTERS])
    for typ, content in (("theses", theses), ("masters", masters)):
        r = safe("import " + typ, lambda: api.multipart("/api/admin/import/" + typ, typ + ".csv", content, "text/csv"))
        if r and not api.dry:
            print("    import %-7s : %s créés, %s mis à jour, %s erreurs" % (
                typ, r.get("crees"), r.get("misAJour"), len(r.get("erreurs") or [])))


# ───────────────────────────── main ─────────────────────────────
def main():
    ap = argparse.ArgumentParser(description="Données de démonstration fictives pour le site LIMTIC")
    ap.add_argument("--base", default=os.environ.get("API_BASE", "http://localhost:8082"), help="URL du core-service")
    ap.add_argument("--email", default=os.environ.get("ADMIN_EMAIL", "admin@iatech.com"))
    ap.add_argument("--password", default=os.environ.get("ADMIN_PASSWORD"))
    ap.add_argument("--annee", type=int, default=dt.date.today().year, help="année du rapport d'activité à remplir")
    ap.add_argument("--email-domain", default="demo.limtic.tn", help="domaine des adresses e-mail inventées")
    ap.add_argument("--ai-base", default=os.environ.get("AI_BASE", "http://localhost:8085"),
                    help="URL du service IA/recherche (resynchronisation des publications)")
    ap.add_argument("--no-photos", action="store_true")
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args()

    photos = HAVE_PIL and not a.no_photos
    if not a.no_photos and not HAVE_PIL:
        print("Pillow absent : pas d'images générées (pip install pillow pour en avoir).")
    api = Api(a.base, a.dry_run)
    pwd = a.password or (os.environ.get("ADMIN_PASSWORD") or getpass.getpass("Mot de passe admin (%s) : " % a.email))
    print("Connexion à %s ..." % a.base)
    try:
        api.login(a.email, pwd)
    except Exception as e:
        sys.exit("Connexion impossible : %s" % e)

    print("DONNÉES FICTIVES : ne pas les présenter comme les vraies données du laboratoire.\n")
    print("→ axes et établissements")
    axes = seed_axes(api)
    etabs = seed_etablissements(api)
    print("→ chercheurs (%d)" % len(D.CHERCHEURS))
    ch = seed_chercheurs(api, axes, etabs, photos, a.email_domain)
    print("→ doctorants et étudiants en mastère")
    seed_students(api, axes, etabs, ch, photos)
    print("→ publications (%d)" % len(D.PUBLICATIONS))
    seed_publications(api, axes, ch)
    print("→ événements")
    seed_evenements(api, photos)
    print("→ actualités et projets mis en avant")
    seed_actualites_projets(api, axes)
    print("→ thèses et mastères soutenus")
    seed_soutenances(api)
    print("→ rapport d'activité %d" % a.annee)
    seed_rapport(api, ch, a.annee, a.annee)

    if not a.dry_run:
        print("→ resynchronisation du moteur de recherche")
        try:
            req = urllib.request.Request(a.ai_base.rstrip("/") + "/ai/sync", data=b"", method="POST",
                                         headers={"Authorization": "Bearer " + api.token})
            urllib.request.urlopen(req, timeout=120).read()
            print("    ok")
        except Exception as e:
            print("    non effectué (%s). Relancer le service IA ou refaire la synchronisation depuis l'administration." % e)

    print("\nRésumé (créés / déjà présents / erreurs) :")
    for k, (c, s, e) in STATS.items():
        print("  %-24s %3d  %3d  %3d" % (k, c, s, e))
    if any(e for _, _, e in STATS.values()):
        print("\nDes erreurs sont listées plus haut (lignes commençant par « ! »). Le reste a bien été créé.")
    print("\nÀ vérifier ensuite : http://localhost:4200 (accueil, chercheurs, publications, événements, directeur).")


if __name__ == "__main__":
    main()
