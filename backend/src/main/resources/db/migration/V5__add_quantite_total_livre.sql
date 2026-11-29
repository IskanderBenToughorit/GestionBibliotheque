ALTER TABLE livre ADD COLUMN quantite_total INT NOT NULL DEFAULT 0;

UPDATE livre
SET quantite_total = quantite_disponible + (
    SELECT COUNT(*)
    FROM emprunt e
    WHERE e.livre_id = livre.id
      AND e.statut IN ('EN_COURS', 'EN_RETARD')
);
