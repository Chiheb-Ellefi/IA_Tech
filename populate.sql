-- Insertion de domaines
INSERT INTO domaines (nom, description) VALUES 
('Intelligence Artificielle', 'Étude et conception de systèmes intelligents.'),
('Machine Learning', 'Apprentissage automatique à partir de données.'),
('Computer Vision', 'Analyse et compréhension d''images numériques.'),
('Natural Language Processing', 'Traitement et compréhension du langage naturel par les machines.'),
('Cybersécurité', 'Protection des systèmes et données par l''IA.');

-- Insertion de chercheurs
INSERT INTO chercheurs (nom, prenom, email, specialite, biographie) VALUES 
('Dupont', 'Jean', 'jean.dupont@example.com', 'Deep Learning', 'Expert en réseaux de neurones profonds.'),
('Martin', 'Sophie', 'sophie.martin@example.com', 'Computer Vision', 'Chercheuse spécialisée en analyse d''images médicales.'),
('Lefebvre', 'Luc', 'luc.lefebvre@example.com', 'NLP', 'Spécialiste en génération de texte et traduction automatique.');

-- Association Chercheurs - Domaines
-- (Suppose IDs: Domaines 1 à 5, Chercheurs 1 à 3)
INSERT INTO chercheur_domaine (chercheur_id, domaine_id) VALUES 
(1, 1), (1, 2),
(2, 1), (2, 3),
(3, 1), (3, 4);

-- Insertion de publications
INSERT INTO publications (titre, resume, date_publication, type, domaine_id) VALUES 
('Avancées en Deep Learning', 'Une étude sur les nouvelles architectures de réseaux de neurones.', '2025-01-15', 'ARTICLE', 2),
('Reconnaissance faciale éthique', 'Comment l''IA peut analyser les visages en respectant la vie privée.', '2025-02-10', 'CONFERENCE', 3),
('Traduction automatique temps réel', 'Modèle performant pour la traduction multilingue instantanée.', '2025-03-05', 'LIVRE', 4);

-- Association Chercheurs - Publications
INSERT INTO chercheur_publication (chercheur_id, publication_id) VALUES 
(1, 1),
(2, 2),
(3, 3);

-- Insertion d'actualités
INSERT INTO actualites (titre, contenu, date_publication, auteur, est_epinglee, categorie, visible) VALUES 
('Lancement de la plateforme', 'Bienvenue sur la nouvelle plateforme de recherche en IA.', '2025-05-01', 'admin', true, 'ANNONCE', true),
('Conférence annuelle sur l''IA', 'Rejoignez-nous pour discuter des dernières avancées.', '2025-05-20', 'moderateur', false, 'EVENEMENT', true),
('Nouvelle publication majeure', 'Une découverte importante en NLP a été publiée.', '2025-05-25', 'admin', false, 'ACTUALITE', true);

-- Insertion de projets mis en avant
INSERT INTO projets_mis_en_avant (titre, description, ordre, actif, ajoute_par) VALUES 
('Projet Alpha', 'Système de détection d''anomalies industrielles.', 1, true, 'admin'),
('Projet Beta', 'Analyse prédictive pour le secteur médical.', 2, true, 'moderateur');
