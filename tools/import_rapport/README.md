# Import du rapport d'activité 2025

Transforme les tableaux du rapport (`.docx`) en fichiers CSV importables dans le back-office
(**Admin → Importer**, ou `POST /api/admin/import/{type}`).

## 1. Extraire les CSV

```bash
pip install python-docx
python extract_rapport_2025.py "rapport_activite_2025_v01032026.docx" out/
```

Le script affiche un **contrôle** : nombre trouvé vs nombre attendu (totaux écrits dans le rapport et valeurs
de l'annexe E du cahier des charges). Résultat sur le rapport fourni :

| Élément | Trouvé | Attendu |
|---|---|---|
| Enseignants-chercheurs corps A / corps B | 12 / 30 | 12 / 30 |
| Cadres équivalent assistant | 15 | 15 |
| Doctorants / étudiants en mastère | 27 / 15 | 27 / 15 |
| Publications impactées | 47 | 47 (récapitulatif) |
| Chapitres d'ouvrage | 3 | 3 |
| Thèses / mastères soutenus | 7 / 14 | 7 / 14 |
| Événements / conventions / projets | 1 / 5 / 5 | 1 / 5 / 5 |

Fichiers produits dans `out/` : `membres.csv`, `publications.csv`, `theses.csv`, `masters_soutenus.csv`,
`evenements.csv`, plus `conventions.csv` et `projets.csv` (non importés par le back-office : ils relèvent
du module « rapport d'activité »).

## 2. Importer, dans cet ordre

1. `membres.csv` (crée aussi les établissements)
2. `publications.csv` (rattache les auteurs internes aux fiches membres)
3. `theses.csv`, 4. `masters_soutenus.csv` (rattachent les encadrants)
5. `evenements.csv`

Réimporter un fichier met à jour les lignes existantes (clé : CIN ou nom pour les membres ; titre + année
pour le reste) et ne crée pas de doublons. L'écran d'import affiche créations, mises à jour, **avertissements**
(noms à vérifier, auteur introuvable…) et erreurs.

## Limites connues (à vérifier à la main après import)

- **Séparation nom / prénom** : le rapport écrit « NOM PRÉNOM » dans une seule cellule. L'heuristique gère
  « BEN … », « EL … » mais pas tous les noms composés ; les cas douteux sont marqués `a_verifier` et remontés en avertissement.
- **Auteurs des publications** : écrits sans séparateur dans le rapport ; les auteurs internes sont reconnus par
  correspondance avec la liste des membres, les externes restent dans le champ « auteurs tels que saisis ».
- **Type de publication** : le rapport mélange revues et conférences ; le type est déduit du nom de la venue
  (conference / symposium / workshop / proceedings…). À corriger si besoin.
- **Dates** : seules les années sont connues (publications, événements). Les événements importés sont à compléter.
- Doctorants / mastériens importés : sujet, encadrant et statut ne sont pas dans les tableaux de membres.

## Confidentialité

`out/` contient des **CIN réels** : ne jamais le commiter (c'est dans `.gitignore`). Le dossier `sample/`
contient des données **fictives** (noms et CIN inventés) pour tester l'import sans données personnelles.
