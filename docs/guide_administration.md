# Guide d'utilisation de l'administration — site du LIMTIC

Ce guide s'adresse aux personnes qui gèrent le contenu du site : super-administrateur, administrateurs,
modérateurs et chercheurs. Le module « Rapport d'activité » a son propre guide : `docs/B_guide_utilisation.md`.

## 1. Rôles et accès

| Rôle | Ce qu'il peut faire |
|---|---|
| Visiteur (sans compte) | Consulter le site public, rechercher, écrire via la page Contact |
| Utilisateur | Les mêmes droits, avec un compte (inscription libre) |
| Chercheur | Modifier sa propre fiche et proposer ses publications (« Mon espace chercheur ») |
| Modérateur | Gérer les actualités, les projets mis en avant et les événements ; voir les documents internes |
| Administrateur | Tout le contenu : membres, publications, axes, événements, documents, rapport d'activité, journal d'audit |
| Super-administrateur | Tout ce que fait l'administrateur, plus les comptes utilisateurs et les paramètres du site |

Au premier démarrage, le compte `admin` (e-mail défini par `ADMIN_EMAIL`) devient super-administrateur.
**Changez son mot de passe avant toute mise en ligne.**

Après un changement de rôle, la personne doit **se déconnecter puis se reconnecter** pour obtenir ses nouveaux droits.

## 2. Connexion et mot de passe

- **Connexion :** bouton « Connexion » en haut à droite, avec l'e-mail et le mot de passe.
- **Sécurité :** après 5 échecs en 15 minutes, le compte est bloqué 15 minutes. Les appels d'authentification sont aussi limités par adresse IP.
- **Mot de passe oublié :** lien sous le formulaire de connexion. Un e-mail contient un lien valable 30 minutes et utilisable une seule fois. Il faut qu'un serveur d'e-mail soit configuré (§11).
- **Session :** elle expire au bout de 10 heures. Il faut alors se reconnecter.

## 3. Menu « Administration »

Le menu apparaît en haut à droite pour les administrateurs :

- **Tableau de bord :** statistiques, publications en attente de validation, dernières publications.
- **Contenu du site :**
  - Membres ;
  - Comptes utilisateurs et Paramètres du site (super-administrateur seulement) ;
  - Journal d'audit ;
  - ajout d'un chercheur, d'une publication ou d'un événement ;
  - Projets ;
  - Importer des données.
- **Outils :** Documents (PDF), Rapport d'activité.

Les boutons « Modifier » et « Supprimer » apparaissent aussi directement sur les pages publiques quand on est connecté en administrateur.

## 4. Membres

### Chercheurs
Administration > « Ajouter un chercheur », ou « Modifier » sur la page d'un chercheur.

- **Champs :** identité, grade, catégorie, statut, établissement, bureau, téléphone, e-mail, axes, biographie, liens (ORCID, Google Scholar, ResearchGate, LinkedIn).
- **Directeur du laboratoire :** une case désigne le directeur. Son « Mot du directeur » se saisit avec l'éditeur riche (gras, italique, listes, titres).
- **N° de CIN :** il est chiffré en base et n'est jamais affiché sur le site public.
- **E-mail :** c'est lui qui relie la fiche au compte d'un chercheur (§5).

### Doctorants et mastériens
Pages Doctorants et Mastères : bouton d'ajout, puis « Modifier » et « Supprimer » sur chaque ligne.
Les publications d'un doctorant sont retrouvées automatiquement d'après son nom dans la liste d'auteurs des publications.

### Vue d'ensemble, export et import
- **Administration > Membres :** tous les membres, avec export CSV.
- **Administration > Importer des données :** chargement des fichiers CSV extraits du rapport 2025 (membres, publications, thèses, mastères, événements). Réimporter un fichier met à jour les données sans créer de doublons.
- **Établissements :** référentiel des établissements d'affectation.

## 5. Comptes utilisateurs (super-administrateur)

Administration > « Comptes utilisateurs » :

- **Rôle :** changez-le avec la liste déroulante de chaque ligne.
- **Activer / Désactiver :** un compte désactivé ne peut plus se connecter, et sa session en cours est coupée.
- **Supprimer :** retire définitivement le compte.
- **Votre propre compte :** il ne peut être ni modifié, ni désactivé, ni supprimé.

**Créer un compte chercheur**
1. Vérifiez que la fiche chercheur porte son adresse e-mail.
2. La personne crée son compte avec **la même adresse** (bouton « Créer un compte »).
3. Donnez-lui le rôle « Chercheur ».

## 6. Publications

### Saisie
Administration > « Ajouter une publication », ou « Modifier » dans la liste des publications.

- **Obligatoires :** titre, type, date, au moins un auteur interne.
- **Venue et classement :** titre du journal ou de la conférence, et classement (liste Scimago Q1–Q4 ou CORE A*–C, ou saisie libre).
- **Pour le rapport d'activité :** indexation (WoS, Scopus…) et case « publication impactée ».
- **Citations :** nombre relevé à la main, par exemple sur Google Scholar. La page du chercheur affiche le total et l'indice h.
- **Auteurs :** tous les auteurs dans l'ordre, internes et externes, dans « Auteurs (texte) », et les auteurs internes cochés dans la liste.
- **PDF :** il est téléversé avec un aperçu dans le formulaire.

### Workflow de modération
**Brouillon → Soumis → Publié**, avec le champ « Statut » du formulaire ou les boutons « Soumettre » et « Publier » de la liste d'administration.

- Seules les publications **publiées** sont visibles du public, comptées dans les statistiques et reprises dans le rapport d'activité.
- Le tableau de bord signale les publications en attente de validation.

### Résumé généré par IA (option)
Le bouton « Générer via PDF » propose un résumé rédigé par une IA :

- **par défaut, une IA locale** (Ollama, modèle `qwen3.5:2b`) : le PDF ne quitte pas le serveur. Elle est donc utilisable pour tout document. Comptez 1 à 2 minutes ;
- **si le serveur est configuré pour Groq** (service en ligne), le bouton n'est actif que si le super-administrateur a autorisé l'IA externe (Paramètres du site) **et** si la publication a le statut « Publié ». Un document non public n'est jamais envoyé à l'extérieur.

**Le résumé doit être relu** : cochez « J'ai relu et validé ce résumé » pour pouvoir enregistrer.
Sur le site, il est affiché avec la mention « Résumé automatique (génératif) ».
Si vous le réécrivez entièrement, cliquez sur « Ce n'est plus un résumé généré ».

## 7. Axes de recherche, projets et actualités

- **Axes :** page Axes de recherche, puis « Ajouter un domaine » ou le crayon. On choisit le nom, la description et le ou les **responsables** (Ctrl + clic pour en sélectionner plusieurs).
- **Projets mis en avant** (modérateurs et administrateurs) : titre, description, image, ordre d'affichage, actif ou non, et **axe de recherche**. Ils s'affichent sur l'accueil et sur la page de leur axe.
- **Actualités** (espace Modération) : création, épinglage, visibilité.

## 8. Événements

Administration > « Ajouter un événement » :

- **Informations :** titre, type, dates, lieu, organisateurs, intervenants, programme (texte ou PDF).
- **Description :** éditeur riche. Les scripts ou le code collés sont neutralisés automatiquement.
- **Galerie :** envoi de plusieurs photos à la fois, légende par photo, ordre modifiable par **glisser-déposer** (ou avec les flèches).
- **Statut :** « à venir », « en cours » ou « terminé », calculé automatiquement d'après les dates.

## 9. Documents et moteur de recherche

### Déposer
Administration > Documents (PDF) :

- jusqu'à 20 fichiers par envoi, en **PDF ou DOCX** (le DOCX est converti en PDF) ;
- rattachement possible à une fiche Publication, Thèse ou Mastère.

À la réception, le serveur contrôle le type, la taille et les doublons, puis passe un antivirus (ClamAV) s'il est installé.

### Suivre le traitement
Statuts : **Téléversé → En traitement → À vérifier**, ou **Échec de traitement** avec la cause affichée.
Si un serveur d'e-mail est configuré, le déposant reçoit un e-mail quand le traitement est fini.

### Vérifier et publier
Ouvrez le document : le PDF s'affiche à gauche, les données extraites à droite. Corrigez au besoin :

- titre, auteurs, année, langue, DOI, résumés, mots-clés ;
- axes proposés par le moteur, à valider.

Choisissez ensuite la **diffusion** :

| Visibilité | Effet |
|---|---|
| Public | Fiche et PDF accessibles à tous |
| Public – résumé seul | Fiche visible, PDF non téléchargeable |
| Interne | Réservé aux membres connectés (chercheurs, modérateurs, administrateurs) |
| Privé / embargo | Invisible, éventuellement jusqu'à une date de fin d'embargo |

Pour une diffusion publique, cochez « J'ai le droit de diffuser ce fichier ».
Cliquez ensuite sur « Publier » : le document entre dans l'index.

Autres actions :
- **Retirer :** sort immédiatement le document de l'index.
- **Nouvelle version :** remplace le PDF (le document repasse « À vérifier »).
- **Relancer le traitement :** refait l'extraction, sans écraser vos corrections.

### Réglages du moteur
Page Moteur de recherche :
- état de l'index et bouton « Réindexer tout » ;
- statistiques des recherches (requêtes fréquentes, sans résultat, documents consultés) ;
- **lexique thématique** (termes et synonymes, import CSV, amorçage depuis les mots-clés des publications).

## 10. Rapport d'activité

Voir `docs/B_guide_utilisation.md`.

- **Téléchargement :** depuis la page « Rapports », chaque téléchargement passe par un lien signé valable 2 minutes et il est journalisé.
- **Relances automatiques :** chaque jour à 8 h, un e-mail part aux chercheurs actifs 14, 7 et 1 jours avant l'échéance d'une campagne au statut « Saisie ouverte ».
- **Vérification immédiate :** bouton « Vérifier les relances du rapport » dans le Journal d'audit.

## 11. Paramètres du site (super-administrateur)

Administration > « Paramètres du site » :

- **Identité et thème :** nom du laboratoire, présentation courte (pied de page), adresse du logo, couleur principale.
- **Référencement :** titre du site, description, mots-clés. Chaque page a en plus son propre titre.
- **Coordonnées :** e-mail du laboratoire, qui **reçoit les messages de la page Contact**, téléphone, adresse, réseaux sociaux (une ligne « Nom|https://… » par réseau).
- **Intelligence artificielle externe :** autorise ou non Groq pour les résumés. Désactivée par défaut.
- **Serveur d'e-mail (SMTP) :** serveur, port, chiffrement STARTTLS, utilisateur, mot de passe (chiffré en base, jamais réaffiché) et adresse d'expédition. Le bouton « Envoyer un e-mail de test » écrit à votre propre adresse.

## 12. Espace chercheur

Menu du compte (rond avec les initiales) > « Mon espace chercheur » :

- **Ma fiche :** téléphone, bureau, spécialité, biographie, ORCID et liens. Le grade, le statut et le CIN restent gérés par l'administration.
- **Mes publications :** liste et statut de chacune.
  - « Proposer une publication » : brouillon ou soumission à validation.
  - Une publication déjà publiée ne se modifie que par l'administration.

## 13. Journal d'audit

Administration > « Journal d'audit » : il liste toutes les actions importantes, de la plus récente à la plus ancienne :

- ajouts, modifications et suppressions ;
- changements de statut ;
- activations et désactivations de comptes ;
- téléchargements du rapport ;
- relances.

Chaque ligne indique la date, l'action, l'élément visé (ex. `Publication#12`), le détail et l'utilisateur.

## 14. Bonnes pratiques

- Ne diffusez publiquement un PDF que si vous en avez le droit (éditeur, co-auteurs).
- Relisez toujours ce qui est produit automatiquement (résumés, mots-clés, axes proposés) avant de publier.
- Désactivez un compte plutôt que de le supprimer quand une personne quitte le laboratoire : l'historique est conservé.
- Gardez le mot de passe SMTP et la clé Groq hors des fichiers partagés et du dépôt Git.
