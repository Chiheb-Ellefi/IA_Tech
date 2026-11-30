"""Construit le jeu de requêtes jugées (RS-13) en interrogeant le service en marche.

Usage : python evaluation/juger.py evaluation/queries.json
Pour chaque requête saisie, notez chaque résultat : 0 non pertinent, 1 pertinent, 2 très pertinent.
Seuls les documents publics sont proposés. Le fichier est enregistré après chaque requête.
"""
import json
import sys
from pathlib import Path

import httpx

URL = "http://localhost:8086/api/search"


def note(titre):
    while True:
        value = input(f"   [0/1/2] {titre} : ").strip() or "0"
        if value in ("0", "1", "2"):
            return int(value)


def main():
    path = Path(sys.argv[1] if len(sys.argv) > 1 else "evaluation/queries.json")
    queries = json.loads(path.read_text(encoding="utf-8")) if path.exists() else []
    print(f"{len(queries)} requête(s) déjà jugée(s). Entrée vide pour terminer.")
    while requete := input("\nRequête : ").strip():
        difficulte = input("Difficulté (ex. termes exacts, français vers anglais) : ").strip()
        data = httpx.get(URL, params={"q": requete, "taille": 20}, trust_env=False, timeout=30).raise_for_status().json()
        attendus = {r["titre"]: n for r in data["resultats"] if (n := note(r["titre"]))}
        # Documents pertinents que le moteur n'a pas remontés : indispensable pour mesurer les oublis.
        while oubli := input("   Document pertinent absent de la liste (titre, vide si aucun) : ").strip():
            attendus[oubli] = 2
        if not attendus:
            print("   Aucun document pertinent : requête ignorée.")
            continue
        queries = [q for q in queries if q["requete"] != requete]
        queries.append({"requete": requete, "difficulte": difficulte, "attendus": attendus})
        path.write_text(json.dumps(queries, ensure_ascii=False, indent=2), encoding="utf-8")
        print(f"   Enregistré ({len(queries)} requêtes).")


if __name__ == "__main__":
    main()
