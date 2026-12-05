# Données de démonstration (fictives)

Remplit le site avec un jeu de données réaliste mais **entièrement inventé** : noms, CIN, adresses e-mail, DOI,
publications. À utiliser pour tester l'interface et préparer la démonstration, **pas** pour présenter de vraies données.
Pour les vraies données du laboratoire, utiliser `tools/import_rapport` (rapport d'activité 2025).
Ne pas mélanger les deux sur la même base.

## Utilisation

```bash
./reset-db.sh                          # base vide (efface tout), une seule fois
SEED_SAMPLE_DATA=false ./start.sh      # démarre sans les 3 chercheurs d'exemple intégrés
# dans un autre terminal, une fois tout démarré :
python3 tools/seed_demo/seed_demo.py   # demande le mot de passe admin
```

Options : `--base URL` (défaut http://localhost:8082), `--email`, `--password` (ou variable `ADMIN_PASSWORD`),
`--annee 2026` (année du rapport d'activité), `--email-domain`, `--no-photos`, `--dry-run` (lit sans écrire),
`--ai-base URL` (service de recherche, pour la resynchronisation).
Aucune dépendance obligatoire ; `pip install pillow` ajoute des portraits et des photos d'événements générés.

Le script peut être relancé sans créer de doublons (mêmes noms ou mêmes titres ignorés).

## Ce qui est créé

| Élément | Quantité |
|---|---|
| Établissements, 4 axes de recherche officiels | 4 + 4 |
| Chercheurs (dont 1 directeur avec mot du directeur, 1 retraité, 3 cadres assistants ; corps A et B) | 18 |
| Doctorants (11 en cours, 3 soutenus) avec sujet, directeurs, axe | 14 |
| Étudiants en mastère (5 en cours, 5 diplômés) | 10 |
| Publications (articles, conférences, chapitres) liées aux chercheurs et aux axes | 27 |
| Événements passés (avec photos) et à venir | 8 |
| Actualités (dont 2 épinglées), projets mis en avant | 6 + 5 |
| Thèses et mastères soutenus (import CSV) | 7 + 8 |
| Rapport d'activité : conventions, projets, brevets, habilitations, budget, texte F2, identité | oui |

Les événements « à venir » sont calculés à partir de la date du jour.

## Points d'attention

- Les CIN commencent par 99 (numéros manifestement inventés). Les DOI utilisent le préfixe de test `10.9999`.
- Les revues et conférences citées sont réelles mais les articles sont inventés.
- Le directeur est un nom fictif : le remplacer depuis l'administration avant toute présentation officielle.
- Les documents PDF du moteur de recherche ne sont pas créés ici : en déposer quelques-uns dans
  Administration > Documents (PDF) pour la démonstration.
- Le script n'a pas été exécuté contre le vrai backend au moment de sa rédaction : il a été testé contre un faux serveur
  qui vérifie que les champs envoyés correspondent aux classes Java. Au premier lancement, lire les lignes commençant par « ! ».
