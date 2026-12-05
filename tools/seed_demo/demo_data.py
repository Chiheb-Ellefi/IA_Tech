# -*- coding: utf-8 -*-
"""
Données de démonstration FICTIVES du LIMTIC.

Tous les noms, CIN, DOI, e-mails, numéros et publications ci-dessous sont inventés.
Ils servent uniquement à remplir le site pour tester et présenter l'interface.
Pour les vraies données du laboratoire, utiliser tools/import_rapport (rapport d'activité 2025).
"""

# Clés d'axes : début de l'intitulé officiel (voir DataInitializer.seedOfficialAxes)
AXES = {
    "MOD": ("Modélisation et optimisation des problèmes informatiques",
            "Modélisation, optimisation et résolution de problèmes informatiques complexes."),
    "IMG": ("Reconnaissance de la parole, imagerie et extraction des connaissances",
            "Reconnaissance de la parole, analyse d'images (vision par ordinateur, imagerie médicale et satellitaire) "
            "et extraction de connaissances."),
    "IDX": ("Indexation d'information multi-source",
            "Structuration, description et recherche d'information visuelle et textuelle (images, vidéos, documents)."),
    "IA": ("Intelligence artificielle",
           "Apprentissage automatique et profond, représentation des connaissances, aide à la décision."),
}

ETABLISSEMENTS = [
    ("Institut Supérieur d'Informatique", "Université de Tunis El Manar", "Ariana"),
    ("Faculté des Sciences de Tunis", "Université de Tunis El Manar", "Tunis"),
    ("École Nationale d'Ingénieurs de Tunis", "Université de Tunis El Manar", "Tunis"),
    ("Institut Supérieur des Technologies Médicales de Tunis", "Université de Tunis El Manar", "Tunis"),
]

# (nom, prénom, grade, catégorie, statut, spécialité, axes, bureau, entrée, directeur, établissement, biographie)
CHERCHEURS = [
    ("TRABELSI", "Mounir", "Professeur d'Enseignement Supérieur", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Vision par ordinateur et imagerie 3D", ["IMG", "IA"], "A1-02", 2004, True, 0,
     "Professeur en informatique, il dirige le laboratoire LIMTIC. Ses travaux portent sur la reconstruction 3D, "
     "l'analyse du mouvement et leurs applications à l'imagerie médicale."),
    ("BEN SALAH", "Leila", "Professeur d'Enseignement Supérieur", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Apprentissage profond", ["IA"], "A1-05", 2007, False, 0,
     "Spécialiste de l'apprentissage profond et de l'apprentissage par transfert, elle encadre plusieurs thèses "
     "sur les réseaux de neurones appliqués à la santé."),
    ("JEBALI", "Karim", "Professeur d'Enseignement Supérieur", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Indexation et recherche d'images et de vidéos", ["IDX"], "A1-07", 2005, False, 0,
     "Ses recherches concernent la description compacte des contenus visuels, la recherche par similarité et le "
     "retour de pertinence."),
    ("MEZGHANI", "Samira", "Professeur d'Enseignement Supérieur", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Optimisation combinatoire", ["MOD"], "A2-01", 2009, False, 1,
     "Elle travaille sur les métaheuristiques, l'optimisation multi-objectif et l'allocation de ressources."),
    ("HAMMAMI", "Walid", "Maître de Conférences", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Ontologies et représentation des connaissances", ["IA", "IDX"], "B1-03", 2012, False, 0,
     "Il développe des ontologies et des graphes conceptuels pour l'annotation sémantique de documents et de vidéos."),
    ("GHARBI", "Rim", "Maître de Conférences", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Imagerie médicale", ["IMG"], "B1-06", 2013, False, 3,
     "Ses travaux visent la segmentation et le recalage d'images IRM et l'aide au diagnostic assisté par ordinateur."),
    ("KHELIFI", "Anis", "Maître de Conférences", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Traitement automatique de la parole", ["IMG"], "B1-08", 2014, False, 0,
     "Il étudie la reconnaissance automatique de la parole en dialecte tunisien et les modèles acoustiques légers."),
    ("BOUAZIZI", "Hela", "Maître Assistant", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Télédétection et agriculture de précision", ["IMG"], "B2-02", 2016, False, 0,
     "Elle exploite l'imagerie satellitaire et par drone pour le suivi des cultures et la détection de stress hydrique."),
    ("CHAABANE", "Oussama", "Maître Assistant", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Fouille de données multimédia", ["IDX", "IA"], "B2-04", 2016, False, 0,
     "Il s'intéresse à l'extraction de connaissances à partir de collections multimédias et aux systèmes de recherche "
     "d'information."),
    ("DRIDI", "Meriem", "Maître Assistant", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Modélisation et simulation", ["MOD"], "B2-05", 2017, False, 1,
     "Ses recherches portent sur la modélisation de systèmes complexes et la simulation à événements discrets."),
    ("SASSI", "Mehdi", "Maître Assistant", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Sécurité des images et tatouage", ["IMG", "IDX"], "B2-07", 2018, False, 2,
     "Il conçoit des schémas de tatouage et de chiffrement léger pour la protection d'images et de vidéos."),
    ("AYARI", "Nesrine", "Maître Assistant", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Systèmes de recommandation", ["IA"], "B2-09", 2018, False, 0,
     "Elle travaille sur les réseaux de neurones sur graphes pour la recommandation, notamment en santé."),
    ("LAHMAR", "Fares", "Technologue", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Ingénierie logicielle et qualité", ["MOD"], "C1-01", 2019, False, 0,
     "Il étudie les méthodes de test automatique et la qualité des logiciels d'apprentissage automatique."),
    ("MRAD", "Yosra", "Maître Technologue", "ENSEIGNANT_CHERCHEUR", "ACTIF",
     "Réseaux de neurones pour la santé", ["IA"], "C1-03", 2015, False, 3,
     "Elle développe des modèles de classification de signaux physiologiques (ECG, EEG) pour la surveillance médicale."),
    ("SLIMANI", "Amine", "Assistant contractuel", "CADRE_ASSISTANT", "ACTIF",
     "Apprentissage automatique", ["IA"], "C2-01", 2023, False, 0, None),
    ("BEN YOUSSEF", "Ines", "Post-doctorante", "CADRE_ASSISTANT", "ACTIF",
     "Segmentation d'images médicales", ["IMG"], "C2-02", 2024, False, 1, None),
    ("REKIK", "Sarra", "Assistante contractuelle", "CADRE_ASSISTANT", "ACTIF",
     "Recherche d'information", ["IDX"], "C2-03", 2024, False, 0, None),
    ("ZOUARI", "Hatem", "Professeur d'Enseignement Supérieur", "ENSEIGNANT_CHERCHEUR", "RETRAITE",
     "Systèmes d'information", ["MOD"], None, 1998, False, 1,
     "Professeur émérite, ancien responsable de l'axe de modélisation, il continue de participer aux jurys de thèse."),
]

# (nom, prénom, année d'inscription, sujet, directeurs (index CHERCHEURS), axe, statut, soutenance (année, mois, jour), mention, étab.)
DOCTORANTS = [
    ("MAALEJ", "Aymen", 2022, "Segmentation multi-étiquettes de gliomes à partir d'IRM multimodales", [5, 0], "IMG", "EN_COURS", None, None, 0),
    ("HAJJI", "Rahma", 2021, "Chiffrement léger d'images pour l'Internet des objets", [10, 2], "IMG", "EN_COURS", None, None, 0),
    ("BELHADJ", "Marwa", 2023, "Recommandation de médicaments par réseaux de neurones sur graphes", [11, 1], "IA", "EN_COURS", None, None, 0),
    ("CHOUCHANE", "Sami", 2022, "Tatouage vidéo robuste par transformeurs hybrides", [10, 0], "IMG", "EN_COURS", None, None, 0),
    ("DAMMAK", "Wafa", 2024, "Diagnostic explicable du cancer du sein à partir de mammographies", [1, 5], "IA", "EN_COURS", None, None, 0),
    ("FERCHICHI", "Bilel", 2021, "Allocation dynamique de ressources dans le cloud par agents mobiles", [3], "MOD", "EN_COURS", None, None, 0),
    ("GUESMI", "Cyrine", 2023, "Recherche d'objets dans de grandes collections vidéo", [2, 8], "IDX", "EN_COURS", None, None, 1),
    ("KAMMOUN", "Slim", 2024, "Reconnaissance de la parole en dialecte tunisien avec peu de données", [6], "IMG", "EN_COURS", None, None, 0),
    ("LABIDI", "Emna", 2022, "Détection du stress hydrique des cultures par imagerie satellitaire", [7, 0], "IMG", "EN_COURS", None, None, 1),
    ("NASRI", "Haythem", 2025, "Optimisation multi-objectif pour la planification de tournées urbaines", [3, 9], "MOD", "EN_COURS", None, None, 0),
    ("OUESLATI", "Khawla", 2025, "Annotation sémantique de vidéos par ontologies et graphes conceptuels", [4], "IDX", "EN_COURS", None, None, 0),
    ("SAIDI", "Firas", 2019, "Sélection d'embryons humains par segmentation d'images interprétable", [5, 1], "IMG", "SOUTENU", (2024, 7, 12), "Très honorable", 0),
    ("TLILI", "Nour", 2020, "Optimisation des algorithmes de reconstruction 3D à ressources limitées", [0], "IMG", "SOUTENU", (2025, 3, 20), "Très honorable avec félicitations", 0),
    ("YAHIA", "Mouna", 2020, "Résumé automatique de textes arabes par modèles génératifs", [11, 8], "IA", "SOUTENU", (2025, 11, 6), "Honorable", 1),
]

# (nom, prénom, promotion, sujet, encadrants, axe, statut, soutenance, mention, étab.)
MASTERIENS = [
    ("AMMAR", "Yassine", "2025-2026", "Détection de fraudes dans les paiements mobiles par apprentissage supervisé", [11], "IA", "EN_COURS", None, None, 0),
    ("BACCOUCHE", "Salma", "2025-2026", "Classification d'images de feuilles de vigne pour le diagnostic des maladies", [7], "IMG", "EN_COURS", None, None, 0),
    ("CHEBBI", "Omar", "2025-2026", "Moteur de recherche sémantique pour les mémoires de fin d'études", [8, 2], "IDX", "EN_COURS", None, None, 0),
    ("DALI", "Ghofrane", "2025-2026", "Prédiction de la consommation électrique par réseaux récurrents", [13], "IA", "EN_COURS", None, None, 1),
    ("ELLOUMI", "Skander", "2025-2026", "Plateforme de test automatique pour applications d'apprentissage automatique", [12], "MOD", "EN_COURS", None, None, 0),
    ("FEKI", "Amal", "2024-2025", "Segmentation de tumeurs cérébrales avec un U-Net allégé", [5], "IMG", "DIPLOME", (2025, 9, 18), "Bien", 0),
    ("GAMMOUDI", "Taha", "2024-2025", "Reconnaissance automatique de commandes vocales en arabe tunisien", [6], "IMG", "DIPLOME", (2025, 9, 25), "Très bien", 0),
    ("HAMDI", "Rania", "2024-2025", "Système de recommandation d'articles scientifiques", [11, 8], "IA", "DIPLOME", (2025, 10, 2), "Bien", 0),
    ("JLASSI", "Nizar", "2023-2024", "Extraction d'images clés pour la structuration de vidéos de cours", [2], "IDX", "DIPLOME", (2024, 9, 20), "Assez bien", 0),
    ("KRIDIS", "Lina", "2023-2024", "Simulation de flux de patients aux urgences", [9], "MOD", "DIPLOME", (2024, 10, 4), "Bien", 0),
]

# (titre, résumé, type, venue, année, mois, indexation, impactée, classement, source, éditeur,
#  auteurs internes (index), auteurs externes, axe, mots-clés)
PUBLICATIONS = [
    ("Lightweight Attention U-Net for Brain Tumor Segmentation on Multimodal MRI",
     "We propose a compact U-Net with channel attention that segments tumor sub-regions from multimodal MRI. "
     "The model reaches competitive Dice scores with a quarter of the parameters of the reference architecture.",
     "ARTICLE", "Computers in Biology and Medicine", 2025, 3, "WOS", True, "Q1", "Scimago", "Elsevier",
     [5, 0, 15], "A. Maalej", "IMG", "segmentation, IRM, glioma, U-Net, attention"),
    ("A Chaotic-Map Image Cipher for Resource-Constrained IoT Nodes",
     "This paper presents a lightweight image encryption scheme based on a two-dimensional chaotic map. "
     "Security analysis and measurements on a microcontroller show low latency and strong resistance to differential attacks.",
     "ARTICLE", "Multimedia Tools and Applications", 2024, 11, "WOS", True, "Q2", "Scimago", "Springer",
     [10, 2], "R. Hajji", "IMG", "chiffrement d'images, IoT, chaos, sécurité"),
    ("Graph Neural Networks for Drug Recommendation from Electronic Health Records",
     "We model patients, diagnoses and prescriptions as a heterogeneous graph and learn drug embeddings with message passing. "
     "Experiments on a public clinical dataset improve the Jaccard score over three baselines.",
     "ARTICLE", "Artificial Intelligence in Medicine", 2025, 6, "WOS", True, "Q1", "Scimago", "Elsevier",
     [11, 1], "M. Belhadj", "IA", "recommandation, graphes, santé, apprentissage profond"),
    ("Robust Video Watermarking with a Hybrid Convolutional-Transformer Network",
     "A watermarking network combining convolutional encoders and window-based attention is trained against compression, "
     "cropping and frame-rate attacks, preserving visual quality while recovering the embedded bits.",
     "ARTICLE", "Signal Processing: Image Communication", 2025, 1, "WOS", True, "Q2", "Scimago", "Elsevier",
     [10, 0], "S. Chouchane", "IMG", "tatouage vidéo, transformeur, robustesse"),
    ("Explainable Breast Cancer Diagnosis from Mammography Using Lexicon-Guided Saliency",
     "We link saliency maps to radiological lexicon terms to produce explanations that radiologists can read. "
     "A user study with three clinicians reports higher trust than with raw heat maps.",
     "ARTICLE", "Expert Systems with Applications", 2026, 2, "WOS", True, "Q1", "Scimago", "Elsevier",
     [1, 5], "W. Dammak, T. Ghorbel", "IA", "cancer du sein, explicabilité, mammographie"),
    ("Dynamic Resource Allocation in Cloud Data Centers with Mobile Agents",
     "A mobile-agent architecture migrates workloads according to utilization forecasts. "
     "Simulations show reduced energy use and fewer service-level violations compared with threshold policies.",
     "ARTICLE", "Journal of Network and Computer Applications", 2024, 5, "WOS", True, "Q1", "Scimago", "Elsevier",
     [3, 9], "B. Ferchichi", "MOD", "cloud, allocation de ressources, agents mobiles, optimisation"),
    ("Object-Level Video Retrieval with Compact Region Descriptors",
     "We index video collections with compact descriptors computed on object proposals, enabling retrieval from a single "
     "object query on collections of several hundred hours with sub-second latency.",
     "ARTICLE", "Multimedia Systems", 2024, 8, "WOS", True, "Q2", "Scimago", "Springer",
     [2, 8], "C. Guesmi", "IDX", "recherche vidéo, descripteurs compacts, indexation"),
    ("Few-Shot Speech Recognition for Tunisian Arabic Dialect",
     "We adapt a self-supervised speech model to the Tunisian dialect with fewer than ten hours of labelled audio, "
     "reducing the word error rate by a third compared with fine-tuning from scratch.",
     "ARTICLE", "Speech Communication", 2026, 4, "WOS", True, "Q2", "Scimago", "Elsevier",
     [6], "S. Kammoun", "IMG", "reconnaissance de la parole, dialecte tunisien, apprentissage few-shot"),
    ("Multi-Temporal Satellite Imagery for Early Water-Stress Detection in Olive Orchards",
     "Time series of multispectral images are combined with a recurrent classifier to flag water stress several weeks before "
     "visible symptoms, validated on plots in northern Tunisia.",
     "ARTICLE", "Remote Sensing", 2025, 9, "WOS", True, "Q1", "Scimago", "MDPI",
     [7, 0], "E. Labidi", "IMG", "télédétection, agriculture de précision, séries temporelles"),
    ("Ontology-Driven Semantic Annotation of Educational Videos",
     "We propose an ontology and annotation pipeline that links lecture segments to curriculum concepts, "
     "improving the precision of concept-based search.",
     "ARTICLE", "Knowledge-Based Systems", 2023, 12, "WOS", True, "Q1", "Scimago", "Elsevier",
     [4, 2], "K. Oueslati", "IDX", "ontologies, annotation sémantique, vidéo éducative"),
    ("Hybrid Extractive-Abstractive Summarization for Arabic News",
     "An extractive stage selects salient sentences that a sequence-to-sequence model then rewrites. "
     "Automatic and human evaluations show gains in coverage and fluency on Arabic news corpora.",
     "ARTICLE", "Information Processing & Management", 2025, 12, "WOS", True, "Q1", "Scimago", "Elsevier",
     [11, 8], "M. Yahia", "IA", "résumé automatique, arabe, génération de texte"),
    ("Interpretable Segmentation of Early Human Embryo Stages",
     "A segmentation network with prototype-based explanations delineates embryo structures in time-lapse images, "
     "helping embryologists check the model's decisions.",
     "ARTICLE", "Medical Image Analysis", 2024, 7, "WOS", True, "Q1", "Scimago", "Elsevier",
     [5, 1], "F. Saidi", "IMG", "embryon, segmentation, interprétabilité"),
    ("Resource-Efficient 3D Gaussian Splatting for Embedded Devices",
     "We prune and quantize Gaussian primitives to render novel views on devices with limited memory, "
     "keeping most of the visual quality of the full model.",
     "CONFERENCE", "IEEE/CVF Winter Conference on Applications of Computer Vision (WACV)", 2026, 3, "SCOPUS", True, "CORE A", "CORE", "IEEE",
     [0], "N. Tlili", "IMG", "gaussian splatting, reconstruction 3D, systèmes embarqués"),
    ("Federated Learning for ECG-Based Stress Monitoring",
     "We train an ECG stress classifier across three simulated hospitals without sharing raw signals, "
     "with accuracy close to centralized training.",
     "CONFERENCE", "International Conference on Computational Science and Its Applications", 2025, 7, "SCOPUS", False, "CORE C", "CORE", "Springer",
     [13, 1], "H. Mejri", "IA", "ECG, apprentissage fédéré, santé connectée"),
    ("Relevance Feedback with Contrastive Embeddings for Image Retrieval",
     "User clicks are turned into positive and negative pairs to refine embeddings online, improving mean average precision "
     "after two feedback rounds.",
     "CONFERENCE", "International Conference on Image Processing Theory, Tools and Applications (IPTA)", 2024, 10, "SCOPUS", False, "CORE C", "CORE", "IEEE",
     [2, 14], "L. Chikhaoui", "IDX", "retour de pertinence, apprentissage contrastif, recherche d'images"),
    ("Evolutionary Multi-Objective Vehicle Routing under Time Windows",
     "A decomposition-based evolutionary algorithm balances distance, delay and energy objectives on benchmark instances "
     "with time windows.",
     "CONFERENCE", "Genetic and Evolutionary Computation Conference (GECCO)", 2024, 7, "SCOPUS", True, "CORE A", "CORE", "ACM",
     [3, 9], "H. Nasri", "MOD", "optimisation multi-objectif, algorithmes évolutionnaires, tournées de véhicules"),
    ("Property-Based Testing of Machine Learning Pipelines",
     "We derive properties for data preprocessing and model training steps and generate tests automatically, "
     "uncovering silent errors in open-source pipelines.",
     "CONFERENCE", "International Conference on Software Engineering Advances (ICSEA)", 2025, 10, "AUTRES", False, "CORE C", "CORE", "IARIA",
     [12], "E. Skander", "MOD", "test logiciel, apprentissage automatique, qualité"),
    ("Semantic Search over University Theses with Multilingual Sentence Embeddings",
     "We build a bilingual French-English search engine for theses and compare lexical, semantic and hybrid ranking, "
     "showing that fusion improves recall on paraphrased queries.",
     "CONFERENCE", "International Conference on Knowledge Engineering and Ontology Development (KEOD)", 2025, 11, "SCOPUS", False, "CORE B", "CORE", "SCITEPRESS",
     [8, 15, 17], "O. Chebbi", "IDX", "recherche sémantique, plongements multilingues, thèses"),
    ("Segmentation d'images IRM cérébrales par réseau convolutif léger",
     "Nous présentons une architecture convolutive légère pour la segmentation des tumeurs cérébrales sur IRM, "
     "adaptée aux machines des services hospitaliers.",
     "CONFERENCE_NATIONALE", "Journées Nationales d'Informatique Médicale (Tunis)", 2025, 5, "AUCUNE", False, None, None, None,
     [5, 15], "A. Feki", "IMG", "segmentation, IRM, apprentissage profond"),
    ("Reconnaissance de commandes vocales en arabe tunisien avec peu de données",
     "Cet article décrit un système de reconnaissance de commandes courtes en dialecte tunisien entraîné avec des données limitées.",
     "CONFERENCE_NATIONALE", "Colloque National sur le Traitement Automatique des Langues (Sousse)", 2025, 6, "AUCUNE", False, None, None, None,
     [6], "T. Gammoudi", "IMG", "reconnaissance de la parole, dialecte tunisien"),
    ("Un modèle de simulation des flux de patients aux urgences",
     "Nous proposons un modèle de simulation à événements discrets du parcours des patients aux urgences et évaluons "
     "trois politiques d'organisation du personnel.",
     "CONFERENCE_NATIONALE", "Conférence Nationale sur la Modélisation et la Simulation (Hammamet)", 2024, 11, "AUCUNE", False, None, None, None,
     [9], "L. Kridis", "MOD", "simulation, urgences, files d'attente"),
    ("Deep Learning Techniques for Medical Image Analysis: A Practical Overview",
     "This chapter reviews convolutional and transformer architectures for medical imaging and discusses datasets, evaluation "
     "metrics and deployment constraints.",
     "CHAPITRE", "Advances in Intelligent Healthcare Systems", 2025, 4, "AUCUNE", False, None, None, "Springer",
     [1, 5, 13], "", "IA", "imagerie médicale, apprentissage profond, synthèse"),
    ("Content-Based Video Indexing: From Handcrafted Features to Foundation Models",
     "A survey of video indexing methods, from color and motion descriptors to large pretrained models, "
     "with guidelines for building scalable retrieval systems.",
     "CHAPITRE", "Multimedia Information Retrieval: Trends and Challenges", 2024, 9, "AUCUNE", False, None, None, "Springer",
     [2, 8], "", "IDX", "indexation vidéo, recherche, état de l'art"),
    ("Chaos-Based Security Mechanisms for Images and Signals",
     "This chapter introduces chaotic systems for cryptography and watermarking and compares their strengths and limits "
     "for images and physiological signals.",
     "CHAPITRE", "Handbook of Multimedia Security", 2023, 10, "AUCUNE", False, None, None, "CRC Press",
     [10, 13], "", "IMG", "sécurité multimédia, chaos, tatouage"),
    ("Smart Precision Farming with Aerial Imagery and Edge AI",
     "We report a pilot deployment of drone imagery and on-device models to monitor irrigation in a small farm, "
     "with lessons learned on data collection and connectivity.",
     "CONFERENCE", "IEEE International Geoscience and Remote Sensing Symposium (IGARSS)", 2025, 8, "SCOPUS", True, "CORE B", "CORE", "IEEE",
     [7, 0], "E. Labidi", "IMG", "agriculture de précision, drone, IA embarquée"),
    ("Self-Supervised Pretraining for Low-Resource Arabic Text Classification",
     "We pretrain a small transformer on unlabeled Arabic web text and show that it matches larger multilingual models on "
     "three classification tasks with a fraction of the compute.",
     "ARTICLE", "Neural Computing and Applications", 2026, 1, "WOS", True, "Q1", "Scimago", "Springer",
     [11, 14], "M. Yahia", "IA", "arabe, pré-entraînement auto-supervisé, classification de textes"),
    ("Hyperspectral Image Registration with Learned Keypoints",
     "A learned keypoint detector aligns hyperspectral cubes acquired at different dates, reducing registration error "
     "compared with classical feature matching.",
     "ARTICLE", "ISPRS Journal of Photogrammetry and Remote Sensing", 2023, 6, "WOS", True, "Q1", "Scimago", "Elsevier",
     [7, 0], "H. Ben Ammar", "IMG", "imagerie hyperspectrale, recalage, points d'intérêt"),
]

# (titre, type, jours depuis aujourd'hui (début), durée en jours, lieu, description, programme, intervenants, avec photos)
EVENEMENTS = [
    ("Journée doctorale du LIMTIC", "JOURNEE_RECHERCHE", -170, 1, "ISI, Ariana — Amphi A",
     "Présentation des avancées des doctorants du laboratoire devant les encadrants et des invités extérieurs.",
     "09h00 Accueil\n09h30 Mot du directeur\n10h00 Présentations orales (axes IA et imagerie)\n12h00 Déjeuner\n"
     "14h00 Session posters\n16h00 Remise du prix du meilleur poster",
     "Doctorants du LIMTIC ; invités de l'Université de Tunis El Manar", True),
    ("Séminaire : IA frugale et modèles légers", "SEMINAIRE", -75, 0, "ISI, Ariana — Salle des conférences",
     "Séminaire sur la conception de modèles d'apprentissage compacts pour les environnements à ressources limitées.",
     "14h00 Exposé invité\n15h15 Discussion", "Pr. Leila Ben Salah", True),
    ("Atelier : prise en main de PyTorch pour la recherche", "ATELIER", -30, 1, "ISI, Ariana — Salle informatique 3",
     "Atelier pratique destiné aux doctorants et aux étudiants en mastère.",
     "09h00 Les tenseurs et l'autograd\n11h00 Entraîner un réseau convolutif\n14h00 Bonnes pratiques de reproductibilité",
     "Dr. Amine Slimani", True),
    ("Conférence invitée : imagerie médicale et intelligence artificielle", "CONFERENCE", 12, 0, "ISI, Ariana — Amphi B",
     "Conférence ouverte à tous sur l'apport de l'intelligence artificielle à l'analyse d'images médicales.",
     "15h00 Conférence\n16h15 Questions et échanges", "Invité à confirmer", False),
    ("Séminaire : recherche d'information dans les corpus scientifiques", "SEMINAIRE", 33, 0, "ISI, Ariana — Salle des conférences",
     "Présentation du moteur de recherche documentaire du laboratoire et des méthodes de recherche sémantique.",
     "14h00 Présentation\n15h00 Démonstration", "Dr. Oussama Chaabane", False),
    ("Journée de recherche LIMTIC 2027", "JOURNEE_RECHERCHE", 70, 1, "ISI, Ariana — Amphi A et hall",
     "Journée annuelle du laboratoire : présentations des quatre axes, posters et rencontre avec les partenaires.",
     "09h00 Ouverture\n09h30 Axes de recherche\n13h30 Posters\n16h00 Clôture", "Membres du LIMTIC et partenaires", False),
    ("Atelier : écrire et publier un article scientifique", "ATELIER", 95, 1, "ISI, Ariana — Salle informatique 1",
     "Atelier pour les doctorants : structure d'un article, choix de la revue, réponse aux relecteurs.",
     "09h00 Structurer son article\n11h00 Choisir une revue\n14h00 Répondre aux relecteurs", "Pr. Karim Jebali", False),
    ("Conférence internationale sur le traitement de l'information multimédia (édition 2025)", "CONFERENCE", -380, 2,
     "Hammamet", "Le laboratoire a participé à l'organisation de cette conférence réunissant des chercheurs de plusieurs pays.",
     None, "Comité d'organisation : membres du LIMTIC", True),
]

ACTUALITES = [
    ("Soutenance de thèse de Nour Tlili", "ACTUALITE", True,
     "Nour Tlili a soutenu sa thèse sur l'optimisation des algorithmes de reconstruction 3D à ressources limitées, "
     "avec la mention Très honorable avec félicitations. Félicitations à la docteure et à son directeur."),
    ("Nouvel article accepté dans Expert Systems with Applications", "ACTUALITE", False,
     "Un article de l'équipe sur le diagnostic explicable du cancer du sein à partir de mammographies vient d'être publié."),
    ("Appel à candidatures : contrats doctoraux 2027", "ANNONCE", True,
     "Le laboratoire ouvre des sujets de thèse dans ses quatre axes. Les candidats peuvent envoyer leur CV et "
     "leurs relevés de notes via la page de contact."),
    ("Lancement du moteur de recherche documentaire", "PROJET_RECENT", False,
     "Les thèses, mémoires et articles du laboratoire peuvent désormais être consultés par recherche plein texte, "
     "y compris avec des requêtes en français pour des documents en anglais."),
    ("Journée de recherche 2027 : réservez la date", "ANNONCE", False,
     "La prochaine journée de recherche du LIMTIC aura lieu à l'ISI. Le programme détaillé sera publié sur la page Événements."),
    ("Un doctorant du LIMTIC récompensé au concours du meilleur poster", "ACTUALITE", False,
     "Lors de la journée doctorale, le prix du meilleur poster a été remis à Aymen Maalej pour ses travaux sur la segmentation de gliomes."),
]

# (titre, description, axe, ordre)
PROJETS_AVANT = [
    ("Plateforme intelligente d'agriculture de précision",
     "Surveillance des cultures par imagerie aérienne et satellitaire, avec des modèles d'IA embarqués pour décider de l'irrigation.", "IMG"),
    ("Aide au diagnostic en imagerie médicale",
     "Segmentation et classification d'images IRM et de mammographies, avec des explications lisibles par les médecins.", "IA"),
    ("Moteur de recherche documentaire du LIMTIC",
     "Recherche plein texte et sémantique dans les thèses, mémoires et articles du laboratoire.", "IDX"),
    ("Protection des contenus multimédias",
     "Tatouage et chiffrement léger pour sécuriser les images et les vidéos échangées par des objets connectés.", "IMG"),
    ("Optimisation des ressources du cloud",
     "Allocation dynamique des machines virtuelles par agents mobiles pour réduire la consommation d'énergie.", "MOD"),
]

# Rapport d'activité
CONVENTIONS = [
    ("COOP-INT-01", "COOPERATION_INTERNATIONALE", "Université partenaire (Corée du Sud)",
     "Projet bilatéral d'agriculture de précision fondée sur l'intelligence artificielle"),
    ("COOP-INT-02", "COOPERATION_INTERNATIONALE", "Consortium méditerranéen de recherche",
     "Projet de recherche sur les emballages antimicrobiens intelligents"),
    ("COOP-INT-03", "COOPERATION_INTERNATIONALE", "Université partenaire (France)",
     "Cotutelle de thèse en imagerie médicale"),
    ("SOC-ECO-01", "SOCIO_ECONOMIQUE", "Clinique privée de Tunis",
     "Convention d'aide au diagnostic par analyse d'images médicales"),
    ("SOC-ECO-02", "SOCIO_ECONOMIQUE", "Entreprise agricole du Cap Bon",
     "Suivi de l'irrigation par imagerie par drone"),
]
PROJETS_RAPPORT = [
    ("Smart Integrated Platform for Precision Farming based on Artificial Intelligence", 7, "Université partenaire (Corée du Sud)"),
    ("Sustainable Antimicrobial Packaging based on a Healthy Intelligent Renewable Approach", 7, "Consortium méditerranéen"),
    ("Plateforme d'aide au diagnostic en imagerie cérébrale", 1, "Clinique privée de Tunis"),
    ("Moteur de recherche documentaire du laboratoire", 8, "ISI"),
    ("Chiffrement léger pour l'Internet des objets", 2, "Entreprise du secteur électronique"),
]
BREVETS = [
    ("Brevet national", "Procédé de tatouage de vidéos résistant à la compression"),
    ("Dépôt de logiciel", "Logiciel de segmentation de tumeurs cérébrales sur IRM"),
]
# (titre, indice titulaire, indice encadrant, université)
HABILITATIONS = [
    ("Apprentissage profond pour l'analyse d'images médicales et applications", 7, 1, "Université de Tunis El Manar"),
    ("Contributions à la recherche d'information visuelle par le contenu", 8, 2, "Université de Tunis El Manar"),
]
# rubrique -> (crédits disponibles, crédits engagés)
BUDGET = {
    "EQUIPEMENTS": (30000, 24500),
    "SOUS_TRAITANCE": (4000, 1200),
    "CONSOMMABLES_PETITS_MATERIELS": (6000, 5100),
    "MISSIONS": (12000, 9800),
    "STAGES": (3000, 3000),
    "DEPLACEMENT_HEBERGEMENT": (9000, 7600),
    "MANIFESTATIONS_SCIENTIFIQUES": (8000, 6900),
    "VACATIONS": (2500, 1800),
    "DOCUMENTATION_RESEAUX": (5000, 4800),
    "MAINTENANCE_DIVERS": (3500, 2100),
}

TEXTE_RAPPORT = {
    "historique": "Le laboratoire LIMTIC regroupe des enseignants-chercheurs, des doctorants et des étudiants en mastère de "
                  "l'Institut Supérieur d'Informatique autour de quatre axes de recherche.",
    "thematiques": "Vision par ordinateur et imagerie 3D ; représentation des connaissances et apprentissage ; "
                   "indexation d'images et de vidéos ; imagerie médicale et télédétection.",
    "bilanGlobal": "Année marquée par plusieurs publications dans des revues de rang A, des soutenances de thèse et "
                   "la mise en ligne du moteur de recherche documentaire.",
}

# Thèses et mastères soutenus importés par CSV (encadrants au format « NOM Prénom »)
THESES = [
    ("Optimisation des algorithmes de reconstruction 3D à ressources limitées", 2025, 2020,
     "Réduction du coût des algorithmes de reconstruction 3D pour les systèmes embarqués.", ["TRABELSI Mounir"]),
    ("Sélection d'embryons humains par segmentation d'images interprétable", 2024, 2019,
     "Segmentation interprétable d'images d'embryons pour l'aide à la décision en procréation assistée.", ["GHARBI Rim", "BEN SALAH Leila"]),
    ("Résumé automatique de textes arabes par modèles génératifs", 2025, 2020,
     "Modèles de résumé hybrides extractifs et génératifs pour l'arabe.", ["AYARI Nesrine", "CHAABANE Oussama"]),
    ("Recherche d'information visuelle par retour de pertinence", 2023, 2018,
     "Amélioration de la recherche d'images grâce aux retours des utilisateurs.", ["JEBALI Karim"]),
    ("Ordonnancement de tâches dans les grilles de calcul", 2023, 2018,
     "Métaheuristiques pour l'ordonnancement de tâches dans les grilles.", ["MEZGHANI Samira"]),
    ("Classification de signaux ECG par réseaux profonds", 2024, 2019,
     "Détection d'arythmies et de stress à partir de signaux ECG.", ["MRAD Yosra", "BEN SALAH Leila"]),
    ("Annotation sémantique de documents multimédias", 2022, 2017,
     "Ontologies pour l'annotation de documents multimédias.", ["HAMMAMI Walid"]),
]
MASTERS = [
    ("Segmentation de tumeurs cérébrales avec un U-Net allégé", 2025, 2023, ["GHARBI Rim"]),
    ("Reconnaissance automatique de commandes vocales en arabe tunisien", 2025, 2023, ["KHELIFI Anis"]),
    ("Système de recommandation d'articles scientifiques", 2025, 2023, ["AYARI Nesrine", "CHAABANE Oussama"]),
    ("Extraction d'images clés pour la structuration de vidéos de cours", 2024, 2022, ["JEBALI Karim"]),
    ("Simulation de flux de patients aux urgences", 2024, 2022, ["DRIDI Meriem"]),
    ("Détection d'anomalies dans les journaux de serveurs", 2024, 2022, ["LAHMAR Fares"]),
    ("Prédiction de la demande de transport par apprentissage profond", 2023, 2021, ["MEZGHANI Samira"]),
    ("Tatouage d'images médicales pour la télémédecine", 2023, 2021, ["SASSI Mehdi"]),
]

MOT_DIRECTEUR = (
    "<p>Bienvenue sur le site du laboratoire LIMTIC.</p>"
    "<p>Notre laboratoire réunit des chercheurs, des doctorants et des étudiants en mastère qui travaillent sur la vision par "
    "ordinateur, l'apprentissage automatique, l'indexation de contenus multimédias et leurs applications à la santé et à l'agriculture.</p>"
    "<p>Ce site présente nos équipes, nos publications, nos projets et nos événements. Nous espérons qu'il facilitera les échanges "
    "avec nos partenaires académiques et industriels, et nous restons à votre écoute pour toute collaboration.</p>"
)
