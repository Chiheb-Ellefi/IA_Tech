"""Mesure nDCG@10, precision@10 et temps de reponse sur le service en marche (cahier 31).

Usage : python evaluation/evaluate.py evaluation/queries.json [--mode lexical|semantic|hybrid]
Les « attendus » sont des fragments de titre avec leur pertinence (1 pertinent, 2 tres pertinent).
Seuls les documents publics sont evalues (appel sans jeton).
"""
import argparse
import json
import math
from datetime import date

import httpx


def dcg(gains):
    return sum((2 ** g - 1) / math.log2(i + 2) for i, g in enumerate(gains))


def score(titles, expected):
    remaining, gains = dict(expected), []
    for title in titles[:10]:
        hit = next((k for k in remaining if k.lower() in title.lower()), None)
        gains.append(remaining.pop(hit) if hit else 0)
    ideal = dcg(sorted(expected.values(), reverse=True)[:10])
    return (dcg(gains) / ideal if ideal else 0.0), sum(1 for g in gains if g) / 10, sum(1 for g in gains if g)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("queries")
    parser.add_argument("--url", default="http://localhost:8086")
    parser.add_argument("--mode", default="lexical")
    parser.add_argument("--rapport", help="écrit aussi un rapport Markdown dans ce fichier")
    args = parser.parse_args()
    with open(args.queries, encoding="utf-8") as handle:
        queries = json.load(handle)
    rows = []
    for q in queries:
        data = httpx.get(f"{args.url}/api/search", params={"q": q["requete"], "mode": args.mode, "taille": 10},
                         trust_env=False, timeout=30).raise_for_status().json()
        ndcg, precision, found = score([r["titre"] for r in data["resultats"]], q["attendus"])
        rows.append((ndcg, precision, data["duree_ms"], q, found))
        print(f"{ndcg:5.2f}  P@10={precision:4.2f}  trouvés={found}  {data['duree_ms']:4d} ms  {q['requete']}")
    if rows:
        times = sorted(r[2] for r in rows)
        print(f"\nMode {args.mode} — {len(rows)} requêtes")
        print(f"nDCG@10 moyen : {sum(r[0] for r in rows) / len(rows):.3f}  (seuil proposé 0,60)")
        print(f"P@10 moyenne  : {sum(r[1] for r in rows) / len(rows):.3f}")
        p95 = times[min(len(times) - 1, math.ceil(0.95 * len(times)) - 1)]
        print(f"Temps p95     : {p95} ms")
        if args.rapport:
            write_report(args.rapport, args.mode, rows, p95)
            print("Rapport écrit :", args.rapport)


def write_report(path, mode, rows, p95):
    n = len(rows)
    lines = [f"# Évaluation du moteur de recherche — mode {mode}", "",
             f"Date : {date.today().isoformat()} — {n} requêtes.", "",
             "| Mesure | Résultat | Seuil proposé (cahier §31.3) |", "|---|---|---|",
             f"| nDCG@10 moyen | {sum(r[0] for r in rows) / n:.3f} | 0,60 |",
             f"| Précision@10 moyenne | {sum(r[1] for r in rows) / n:.3f} | 0,60 |",
             f"| Temps de réponse p95 | {p95} ms | voir §30.1 |", "",
             "## Détail par requête", "", "| Requête | Difficulté | nDCG@10 | P@10 | Trouvés / attendus |", "|---|---|---|---|---|"]
    for ndcg, precision, _, q, found in rows:
        lines.append(f"| {q['requete']} | {q.get('difficulte', '')} | {ndcg:.2f} | {precision:.2f} | {found} / {len(q['attendus'])} |")
    weak = [r for r in rows if r[0] < 0.6]
    lines += ["", "## Requêtes à analyser (nDCG@10 < 0,60)", ""]
    lines += [f"- {r[3]['requete']} : cause à expliquer." for r in weak] or ["Aucune."]
    lines += ["", "## Limites", "",
              "- La précision@10 est bornée quand une requête a moins de 10 documents pertinents.",
              "- Si les jugements viennent de juger.py, seuls les documents remontés par le moteur ont été jugés : "
              "les oublis sont sous-estimés.", ""]
    with open(path, "w", encoding="utf-8") as handle:
        handle.write("\n".join(lines))


if __name__ == "__main__":
    main()
