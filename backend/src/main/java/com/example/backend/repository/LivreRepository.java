package com.example.backend.repository;

import com.example.backend.model.Livre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LivreRepository extends JpaRepository<Livre, Long> {

    @Query("SELECT l FROM Livre l WHERE " +
           "(:motCle IS NULL OR LOWER(l.titre) LIKE LOWER(CONCAT('%', :motCle, '%')) " +
           "                 OR LOWER(l.auteur) LIKE LOWER(CONCAT('%', :motCle, '%'))) " +
           "AND (:auteur IS NULL OR LOWER(l.auteur) LIKE LOWER(CONCAT('%', :auteur, '%'))) " +
           "AND (:categorie IS NULL OR LOWER(l.categorie.nom) LIKE LOWER(CONCAT('%', :categorie, '%'))) " +
           "AND (:disponible IS NULL OR (:disponible = true AND l.quantiteDisponible > 0) " +
           "                         OR (:disponible = false AND l.quantiteDisponible = 0))")
    List<Livre> rechercher(@Param("motCle") String motCle,
                           @Param("auteur") String auteur,
                           @Param("categorie") String categorie,
                           @Param("disponible") Boolean disponible);

    // Vérifier si un ISBN existe déjà (création)
    boolean existsByIsbn(String isbn);

    // Vérifier si un AUTRE livre porte déjà cet ISBN (modification)
    boolean existsByIsbnAndIdNot(String isbn, Long id);
}