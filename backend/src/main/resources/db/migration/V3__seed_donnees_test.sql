-- Données de test pour les catégories
INSERT INTO categorie (id, nom, description) VALUES
    (1, 'Informatique', 'Livres sur le développement logiciel, réseaux et bases de données'),
    (2, 'Littérature', 'Romans classiques et contemporains'),
    (3, 'Sciences', 'Ouvrages de physique, mathématiques et biologie');

-- Données de test pour les utilisateurs
INSERT INTO utilisateur (id, nom, prenom, email, tel, mot_de_passe, role) VALUES
    (1, 'Benali', 'Amine', 'admin@bibliotheque.com', '20112233', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E0S5Z8l2k7eX6U9sL1mN4pQ2rS6u', 'ADMIN'),
    (2, 'Trabelsi', 'Sonia', 'sonia.trabelsi@bibliotheque.com', '22334455', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E0S5Z8l2k7eX6U9sL1mN4pQ2rS6u', 'LECTEUR'),
    (3, 'Gharbi', 'Youssef', 'youssef.gharbi@email.com', '55667788', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E0S5Z8l2k7eX6U9sL1mN4pQ2rS6u', 'LECTEUR'),
    (4, 'Mansouri', 'Lina', 'lina.mansouri@email.com', '99887766', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E0S5Z8l2k7eX6U9sL1mN4pQ2rS6u', 'LECTEUR');

-- Données de test pour les livres
INSERT INTO livre (id, titre, auteur, isbn, quantite_disponible, categorie_id) VALUES
    (1, 'Clean Code', 'Robert C. Martin', '978-0132350884', 4, 1),
    (2, 'Spring in Action', 'Craig Walls', '978-1617297571', 3, 1),
    (3, 'L''Étranger', 'Albert Camus', '978-2070360024', 5, 2),
    (4, 'Une brève histoire du temps', 'Stephen Hawking', '978-2081404342', 2, 3);

-- Données de test pour les emprunts
INSERT INTO emprunt (id, date_emprunt, date_retour_prevue, date_retour_effective, statut, utilisateur_id, livre_id) VALUES
    (1, '2026-11-15', '2026-11-29', NULL, 'EN_COURS', 3, 1),
    (2, '2026-11-01', '2026-11-15', '2026-11-14', 'RETOURNE', 4, 3),
    (3, '2026-10-20', '2026-11-03', NULL, 'EN_RETARD', 3, 4);
