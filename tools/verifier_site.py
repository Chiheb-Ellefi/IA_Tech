#!/usr/bin/env python3
"""Vérifie le site démarré avec ./start.sh. Lecture seule, sauf avec --ecriture.

Usage : python3 tools/verifier_site.py [--ecriture]
L'e-mail et le mot de passe administrateur sont demandés au clavier (Entrée pour ignorer).
"""
import datetime
import getpass
import json
import sys
import urllib.error
import urllib.request

CORE, SEARCH, WEB = "http://localhost:8082/api", "http://localhost:8086", "http://localhost:4200"
opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
echecs = []


def appel(url, token=None, data=None, method=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    corps = json.dumps(data).encode() if data is not None else None
    try:
        with opener.open(urllib.request.Request(url, corps, headers, method=method), timeout=30) as r:
            return r.status, r.read()
    except urllib.error.HTTPError as e:
        return e.code, e.read()
    except Exception as e:  # serveur arrêté, délai dépassé…
        return 0, str(e).encode()


def verifier(nom, url, attendu=(200,), **options):
    code, corps = appel(url, **options)
    ok = code in attendu
    print(f"{'OK    ' if ok else 'ECHEC '} {code:>3}  {nom}")
    if not ok:
        echecs.append(f"{nom} -> {code} {corps[:200].decode(errors='replace')}")
    return corps if ok else None


print("— Services")
verifier("interface web", WEB)
verifier("moteur de recherche", SEARCH + "/health")

print("— Pages publiques")
for chemin in ("stats", "chercheurs", "domaines", "publications", "doctorants", "masteriens", "evenements",
               "evenements/a-venir", "actualites", "projets-mis-en-avant", "etablissements", "theses", "masters-soutenus"):
    verifier(chemin, f"{CORE}/public/{chemin}")
verifier("directeur (204 = non défini)", CORE + "/public/directeur", (200, 204))
verifier("recherche publique", SEARCH + "/api/search?q=image")
verifier("thématiques", SEARCH + "/api/themes")

print("— Sécurité : sans connexion, l'administration doit refuser")
for url in (CORE + "/admin/users", CORE + "/admin/membres", CORE + "/admin/report/campagnes", SEARCH + "/api/admin/documents"):
    verifier(url.split("/api/")[1], url, (401, 403))

email = input("\nE-mail administrateur (Entrée pour ignorer) : ").strip()
if email:
    corps = verifier("connexion", CORE + "/v1/auth/login",
                     data={"email": email, "password": getpass.getpass("Mot de passe : ")})
    token = json.loads(corps)["token"] if corps else None
    if token:
        print("— Administration")
        for chemin in ("admin/users", "admin/membres", "admin/membres/export", "moderateur/actualites",
                       "moderateur/projets-mis-en-avant", "user/profile"):
            verifier(chemin, f"{CORE}/{chemin}", token=token)
        for chemin in ("admin/documents", "admin/lexique", "admin/index/status", "admin/search/stats"):
            verifier("moteur : " + chemin, f"{SEARCH}/api/{chemin}", token=token)

        print("— Rapport d'activité")
        for chemin in ("identite", "campagnes", "regles", "projets", "conventions", "brevets",
                       "habilitations", "obtentions-vegetales"):
            verifier("rapport : " + chemin, f"{CORE}/admin/report/{chemin}", token=token)
        campagnes = appel(CORE + "/admin/report/campagnes", token)
        liste = json.loads(campagnes[1]) if campagnes[0] == 200 else []
        annee = liste[0].get("annee") if liste else datetime.date.today().year
        for chemin in ("summary", "checks", "preview", "versions"):
            verifier(f"rapport {annee} : {chemin}", f"{CORE}/admin/report/{annee}/{chemin}", token=token)

        if "--ecriture" in sys.argv:
            print("— Écriture : un axe de test est créé puis supprimé")
            cree = verifier("créer un axe", CORE + "/admin/domaines", (200, 201), token=token,
                            data={"nom": "ZZ test automatique", "description": "à supprimer"})
            if cree:
                verifier("supprimer l'axe", f"{CORE}/admin/domaines/{json.loads(cree)['id']}", (200, 204),
                         token=token, method="DELETE")

print(f"\n{len(echecs)} échec(s)")
for e in echecs:
    print("  -", e)
sys.exit(1 if echecs else 0)
