# Binôme D : interface publique, charte graphique, intégration et démonstration — ce qui a changé

Périmètre : interface publique, charte graphique, intégration des trois lots, préparation de la démonstration.

> **Statut de vérification.** Le projet a été démarré avec `./start.sh` ; `./smoke-test.sh` (21 contrôles) et
> `python3 tools/verifier_site.py` (0 échec) sont passés. L'interface a été vérifiée dans le navigateur (page d'un chercheur
> avec les données de démonstration). Le script de données a été testé contre un faux serveur qui contrôle les champs
> envoyés par rapport aux classes Java, puis lancé sur le vrai backend (compléter ici le résultat et les éventuelles erreurs).
> Firefox, Edge et Safari : non testés.

## 1. Données de démonstration

Nouveau dossier `tools/seed_demo/` (`seed_demo.py`, `demo_data.py`, `README.md`) : remplit le site via l'API avec des
données **fictives** (CIN en 99xxxxxx, DOI de préfixe de test `10.9999`). Relançable sans doublons.
Voir `tools/seed_demo/README.md` pour la procédure et les options.

## 2. Barre de navigation

Fichier `ia-technology-frontend/src/app/components/navbar/navbar.component.scss` :

- Barre sur toute la largeur, marges latérales de 32 px.
- Séparateur vertical entre le logo ISI et le menu, espacement des logos.
- Espace entre les éléments du menu et entre le groupe de droite (langue, connexion, administration) et le reste.

## 3. Charte graphique

La présentation PowerPoint utilise un vert vif (#4EA72E) qui s'estompe vers le sarcelle et le bleu (#188A8A, #186287), des
titres bleu marine et les logos LIMTIC, ISI et UTM. Le site reprend ce dégradé (hero de l'accueil), le bleu marine des titres
et un accent vert-jaune. Le vert principal du site (#2E7D32) est volontairement plus sombre que celui des diapositives pour
garder un contraste suffisant (WCAG AA).

## 4. Procédure de démarrage et dépannage

Ajout au `README.md` : section « Données de démonstration » et deux cas de dépannage (venv créé dans un autre dossier,
service de recherche non démarré).

## 5. Reste à faire / limites connues

- Vérifier les pages publiques sur mobile, tablette et poste de bureau ; tester Firefox et Edge.
- Mesurer les temps de chargement (absent du rapport de tests).
- Déposer quelques PDF dans Administration > Documents pour la démonstration du moteur de recherche (le script de données
  n'en crée pas).
- Remplacer le directeur fictif de la démonstration par le vrai avant toute présentation officielle.
