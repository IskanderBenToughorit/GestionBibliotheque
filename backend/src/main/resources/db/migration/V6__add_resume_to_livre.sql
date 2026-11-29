-- Ajout de la colonne resume à la table livre
ALTER TABLE livre ADD COLUMN resume TEXT;

-- Données de test : résumés pour les livres existants
UPDATE livre SET resume = 'Un aviateur, tombé en panne dans le désert du Sahara, rencontre un petit garçon venu d''une autre planète.' WHERE isbn = '978-2-07-061275-8';
UPDATE livre SET resume = 'Dans un futur dystopique, Winston Smith lutte contre un régime totalitaire omniprésent dirigé par Big Brother.' WHERE isbn = '978-2-07-036822-8';
UPDATE livre SET resume = 'Alice suit un lapin blanc dans son terrier et découvre un monde fantastique peuplé de créatures extraordinaires.' WHERE isbn = '978-2-07-041239-7';
UPDATE livre SET resume = 'L''histoire tragique de Jean Valjean, ancien forçat en quête de rédemption dans la France du XIXe siècle.' WHERE isbn = '978-2-07-040850-5';
UPDATE livre SET resume = 'Un récit autobiographique sur l''enfance de l''auteur dans le Maroc colonial, entre tradition et modernité.' WHERE isbn = '978-2-02-023816-6';
